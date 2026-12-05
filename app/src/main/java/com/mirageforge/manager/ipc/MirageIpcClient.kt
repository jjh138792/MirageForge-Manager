package com.mirageforge.manager.ipc

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.mirageforge.manager.domain.FlightEvent
import com.mirageforge.manager.domain.IpcStatus
import com.mirageforge.manager.domain.IpcTransport
import com.mirageforge.manager.domain.MirageJson
import com.mirageforge.manager.domain.RpcResponse
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ipc.RootService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

/**
 * UI-process IPC coordinator.
 * Binds to MirageRootService over AIDL, tracks binder death, receives oneway
 * Flight Recorder events, and transparently falls back to libsu Shell if RootService
 * is unavailable on the device.
 */
class MirageIpcClient(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var bridge: IMirageBridge? = null

    @Volatile
    private var bindDeferred: CompletableDeferred<IMirageBridge?>? = null

    private val _status = MutableStateFlow(IpcStatus())
    val status: StateFlow<IpcStatus> = _status.asStateFlow()

    private val _liveEvents = MutableSharedFlow<FlightEvent>(extraBufferCapacity = 256)
    val liveEvents: SharedFlow<FlightEvent> = _liveEvents.asSharedFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _streamChannel = MutableStateFlow("IDLE")
    val streamChannel: StateFlow<String> = _streamChannel.asStateFlow()

    companion object {
        private const val CLI_BIN = "/data/adb/modules/mirage_forge/bin/mirageforge_cli"
    }

    private val logCallback = object : IFlightLogCallback.Stub() {
        override fun onFlightEvent(eventJson: String?) {
            if (eventJson.isNullOrBlank()) return
            try {
                val event = MirageJson.codec.decodeFromString(FlightEvent.serializer(), eventJson)
                _liveEvents.tryEmit(event)
            } catch (_: Throwable) {
            }
        }

        override fun onStreamStateChanged(streaming: Boolean, detail: String?) {
            _isStreaming.value = streaming
            _streamChannel.value = detail.orEmpty().ifBlank { if (streaming) "ACTIVE" else "IDLE" }
        }
    }

    private val deathRecipient = IBinder.DeathRecipient {
        bridge = null
        _isStreaming.value = false
        _status.value = _status.value.copy(
            connected = false,
            transport = IpcTransport.DISCONNECTED,
            lastError = "AIDL RootService disconnected"
        )
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service == null) {
                bindDeferred?.complete(null)
                return
            }
            val stub = IMirageBridge.Stub.asInterface(service)
            bridge = stub
            try {
                service.linkToDeath(deathRecipient, 0)
            } catch (_: Throwable) {
            }
            try {
                stub.registerLogCallback(logCallback)
            } catch (_: Throwable) {
            }
            bindDeferred?.complete(stub)
            scope.launch { refreshStatus() }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bridge = null
            _isStreaming.value = false
            _status.value = _status.value.copy(
                connected = false,
                transport = IpcTransport.DISCONNECTED
            )
        }
    }

    suspend fun connect(): Boolean {
        if (bridge != null) {
            refreshStatus()
            return true
        }

        val deferred = CompletableDeferred<IMirageBridge?>()
        bindDeferred = deferred

        withContext(Dispatchers.Main) {
            try {
                val intent = Intent(appContext, MirageRootService::class.java)
                RootService.bind(intent, serviceConnection)
            } catch (e: Throwable) {
                deferred.complete(null)
                _status.value = _status.value.copy(
                    connected = false,
                    lastError = e.message ?: "RootService bind failed"
                )
            }
        }

        val bound = withTimeoutOrNull(6_000L) { deferred.await() }
        if (bound != null) {
            refreshStatus()
            return true
        }

        // Fallback probe via libsu Shell
        val hasShell = withContext(Dispatchers.IO) {
            try {
                Shell.getShell().isRoot
            } catch (_: Throwable) {
                false
            }
        }
        _status.value = IpcStatus(
            connected = hasShell,
            transport = if (hasShell) IpcTransport.SHELL_FALLBACK else IpcTransport.DISCONNECTED,
            lastError = if (hasShell) null else "需要 Root 权限（KernelSU / APatch / Magisk）"
        )
        return hasShell
    }

    fun disconnect() {
        try {
            bridge?.setLogStreamActive(false, "", false)
            bridge?.unregisterLogCallback(logCallback)
        } catch (_: Throwable) {
        }
        bridge = null
        try {
            RootService.unbind(serviceConnection)
        } catch (_: Throwable) {
        }
    }

    suspend fun refreshStatus(): IpcStatus = withContext(Dispatchers.IO) {
        val b = bridge
        if (b != null) {
            try {
                val servicePid = b.servicePid
                val pingRaw = b.pingDaemon()
                var daemonAlive = false
                var daemonPid = 0
                var daemonVersion = ""
                try {
                    val resp = MirageJson.codec.decodeFromString(RpcResponse.serializer(), pingRaw)
                    if (resp.ok && resp.data != null) {
                        val obj = resp.data.jsonObject
                        daemonAlive = true
                        daemonPid = obj["pid"]?.jsonPrimitive?.intOrNull ?: 0
                        daemonVersion = obj["version"]?.jsonPrimitive?.content.orEmpty()
                    }
                } catch (_: Throwable) {
                }
                val modeStr = try {
                    b.transportMode
                } catch (_: Throwable) {
                    "AIDL_CLI"
                }
                val transport = if (daemonAlive || modeStr == "AIDL_UDS") {
                    IpcTransport.AIDL_UDS
                } else {
                    IpcTransport.AIDL_CLI
                }
                val st = IpcStatus(
                    connected = true,
                    transport = transport,
                    rootServicePid = servicePid,
                    daemonAlive = daemonAlive,
                    daemonPid = daemonPid,
                    daemonVersion = daemonVersion,
                    lastError = null
                )
                _status.value = st
                return@withContext st
            } catch (e: Throwable) {
                bridge = null
                _status.value = _status.value.copy(
                    connected = false,
                    transport = IpcTransport.DISCONNECTED,
                    lastError = e.message
                )
            }
        }

        val isRoot = try {
            Shell.getShell().isRoot
        } catch (_: Throwable) {
            false
        }
        val fallbackStatus = IpcStatus(
            connected = isRoot,
            transport = if (isRoot) IpcTransport.SHELL_FALLBACK else IpcTransport.DISCONNECTED,
            daemonAlive = false,
            lastError = if (isRoot) null else "Root 访问未授权"
        )
        _status.value = fallbackStatus
        fallbackStatus
    }

    suspend fun rpc(method: String, paramsJson: String = "{}"): RpcResponse = withContext(Dispatchers.IO) {
        val b = bridge
        if (b != null) {
            try {
                val raw = b.rpcCall(method, paramsJson)
                return@withContext MirageJson.codec.decodeFromString(RpcResponse.serializer(), raw)
            } catch (e: Throwable) {
                return@withContext RpcResponse(ok = false, err = e.message ?: "AIDL rpc error")
            }
        }
        RpcResponse(ok = false, err = "AIDL_NOT_CONNECTED")
    }

    suspend fun execCli(args: List<String>, stdinData: String = ""): String = withContext(Dispatchers.IO) {
        val b = bridge
        if (b != null) {
            try {
                return@withContext b.execCli(args.toTypedArray(), stdinData)
            } catch (_: Throwable) {
                // fall through to Shell
            }
        }

        // Transparent Shell fallback
        val escapedArgs = args.joinToString(" ") { shellQuote(it) }
        val command = "$CLI_BIN $escapedArgs"
        val result = if (stdinData.isNotEmpty()) {
            val stream = ByteArrayInputStream(stdinData.toByteArray(StandardCharsets.UTF_8))
            Shell.cmd(command).add(stream).exec()
        } else {
            Shell.cmd(command).exec()
        }
        if (result.isSuccess) {
            result.out.joinToString("\n").ifBlank { """{"ok":true}""" }
        } else {
            val err = result.err.joinToString("\n").ifBlank { result.out.joinToString("\n") }
            """{"ok":false,"error":"${err.replace("\"", "'")}"}"""
        }
    }

    suspend fun setLogStreamActive(active: Boolean, pkgFilter: String = "", includeNoise: Boolean = false) {
        withContext(Dispatchers.IO) {
            val b = bridge
            if (b != null) {
                try {
                    b.setLogStreamActive(active, pkgFilter, includeNoise)
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun shellQuote(arg: String): String {
        return "'" + arg.replace("'", "'\"'\"'") + "'"
    }
}
