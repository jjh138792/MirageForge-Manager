package com.mirageforge.manager.ipc

import android.content.Intent
import android.os.IBinder
import android.os.Process
import android.os.RemoteCallbackList
import com.topjohnwu.superuser.ipc.RootService
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Privileged root process service managed by libsu RootService (KernelSU / APatch / Magisk).
 * Bridges IMirageBridge AIDL calls to official C++ MirageForge UDS RPC and mirageforge_cli.
 */
class MirageRootService : RootService() {

    private val udsClient = UdsRpcClient()
    private val callbacks = RemoteCallbackList<IFlightLogCallback>()
    private val streamRunning = AtomicBoolean(false)
    private val activeStreamProcess = AtomicReference<java.lang.Process?>(null)
    private val streamThread = AtomicReference<Thread?>(null)

    @Volatile
    private var lastTransport: String = "AIDL_INIT"

    companion object {
        private const val CLI_BIN = "/data/adb/modules/mirage_forge/bin/mirageforge_cli"
    }

    private val binder = object : IMirageBridge.Stub() {

        override fun pingDaemon(): String {
            return try {
                val res = udsClient.call("daemon.ping", "{}", timeoutMs = 1_500)
                lastTransport = "AIDL_UDS"
                res
            } catch (e: Throwable) {
                lastTransport = "AIDL_CLI"
                """{"v":1,"id":0,"ok":false,"err":"${escapeJson(e.message ?: "UDS unreachable")}"}"""
            }
        }

        override fun getDaemonStatus(): String {
            return runCliInternal(arrayOf("daemon", "status", "--json"), "")
        }

        override fun rpcCall(method: String?, paramsJson: String?): String {
            val safeOp = method?.trim().orEmpty()
            val safeParams = paramsJson?.trim().orEmpty().ifEmpty { "{}" }
            if (safeOp.isEmpty()) {
                return """{"v":1,"id":0,"ok":false,"err":"empty rpc op"}"""
            }
            return try {
                val res = udsClient.call(safeOp, safeParams)
                lastTransport = "AIDL_UDS"
                res
            } catch (e: Throwable) {
                lastTransport = "AIDL_CLI"
                """{"v":1,"id":0,"ok":false,"err":"UDS_FALLBACK:${escapeJson(e.message ?: "io error")}"}"""
            }
        }

        override fun execCli(args: Array<out String>?, stdinData: String?): String {
            val safeArgs = args?.mapNotNull { it }?.toTypedArray() ?: emptyArray()
            return runCliInternal(safeArgs, stdinData.orEmpty())
        }

        override fun registerLogCallback(callback: IFlightLogCallback?) {
            if (callback != null) callbacks.register(callback)
        }

        override fun unregisterLogCallback(callback: IFlightLogCallback?) {
            if (callback != null) callbacks.unregister(callback)
        }

        override fun setLogStreamActive(active: Boolean, pkgFilter: String?, includeNoise: Boolean) {
            if (active) startLogStream(pkgFilter.orEmpty()) else stopLogStream()
        }

        override fun getServicePid(): Int = Process.myPid()

        override fun getTransportMode(): String = lastTransport
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onUnbind(intent: Intent): Boolean {
        stopLogStream()
        return false
    }

    override fun onDestroy() {
        stopLogStream()
        callbacks.kill()
        super.onDestroy()
    }

    private fun resolveCliPath(): String = if (File(CLI_BIN).canExecute()) CLI_BIN else CLI_BIN

    private fun runCliInternal(args: Array<String>, stdinData: String): String {
        val bin = resolveCliPath()
        val cmd = ArrayList<String>(args.size + 1)
        cmd.add(bin)
        cmd.addAll(args)

        return try {
            val pb = ProcessBuilder(cmd)
            pb.redirectErrorStream(false)
            val proc = pb.start()

            if (stdinData.isNotEmpty()) {
                proc.outputStream.use { os ->
                    os.write(stdinData.toByteArray(StandardCharsets.UTF_8))
                    os.flush()
                }
            } else {
                proc.outputStream.close()
            }

            val stdout = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            val stderr = proc.errorStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            val finished = proc.waitFor(15, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return """{"ok":false,"error":"CLI timeout after 15s"}"""
            }
            if (proc.exitValue() == 0) {
                stdout.ifBlank { """{"ok":true}""" }
            } else {
                val msg = stderr.ifBlank { stdout }.ifBlank { "exit=${proc.exitValue()}" }
                """{"ok":false,"error":"${escapeJson(msg.trim())}"}"""
            }
        } catch (e: Throwable) {
            """{"ok":false,"error":"${escapeJson(e.message ?: "exec failed")}"}"""
        }
    }

    private fun startLogStream(pkgFilter: String) {
        stopLogStream()
        streamRunning.set(true)

        val worker = Thread({
            try {
                lastTransport = if (udsClient.isSocketReachable()) "AIDL_UDS" else "AIDL_CLI"
                broadcastState(true, "DAEMON_LOGS_FOLLOW")
                val cmd = mutableListOf(resolveCliPath(), "daemon", "logs", "--follow", "--json", "--limit", "40")
                if (pkgFilter.isNotBlank()) {
                    cmd.add("--pkg")
                    cmd.add(pkgFilter)
                }
                val proc = ProcessBuilder(cmd).redirectErrorStream(false).start()
                activeStreamProcess.set(proc)
                BufferedReader(InputStreamReader(proc.inputStream, StandardCharsets.UTF_8)).use { reader ->
                    while (streamRunning.get()) {
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                            broadcastEvent(trimmed)
                        }
                    }
                }
            } catch (e: Throwable) {
                broadcastState(false, e.message ?: "stream closed")
            } finally {
                activeStreamProcess.getAndSet(null)?.destroyForcibly()
            }
            streamRunning.set(false)
            broadcastState(false, "IDLE")
        }, "MirageFlightLogStream")

        worker.isDaemon = true
        streamThread.set(worker)
        worker.start()
    }

    private fun stopLogStream() {
        streamRunning.set(false)
        try { activeStreamProcess.getAndSet(null)?.destroyForcibly() } catch (_: Throwable) {}
        streamThread.getAndSet(null)?.interrupt()
    }

    private fun broadcastEvent(eventJson: String) {
        val count = callbacks.beginBroadcast()
        try {
            for (i in 0 until count) {
                try { callbacks.getBroadcastItem(i).onFlightEvent(eventJson) } catch (_: Throwable) {}
            }
        } finally {
            callbacks.finishBroadcast()
        }
    }

    private fun broadcastState(streaming: Boolean, detail: String) {
        val count = callbacks.beginBroadcast()
        try {
            for (i in 0 until count) {
                try { callbacks.getBroadcastItem(i).onStreamStateChanged(streaming, detail) } catch (_: Throwable) {}
            }
        } finally {
            callbacks.finishBroadcast()
        }
    }

    private fun escapeJson(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
