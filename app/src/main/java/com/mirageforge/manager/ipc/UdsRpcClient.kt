package com.mirageforge.manager.ipc

import android.net.LocalSocket
import android.net.LocalSocketAddress
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicLong

/**
 * 4-byte little-endian length-prefixed JSON-RPC v1 client over Unix Domain Socket.
 * 100% compatible with official C++ MirageForge daemon (cli/src/ipc.rs & cli/src/daemon.rs):
 *   Request : {"v":1,"id":1,"op":"daemon.ping","params":{}}
 *   Response: {"v":1,"id":1,"ok":true,"data":{...},"err":null}
 */
class UdsRpcClient(
    private val socketPath: String = DEFAULT_SOCKET_PATH
) {
    private val reqSeq = AtomicLong(1L)

    companion object {
        const val DEFAULT_SOCKET_PATH = "/data/adb/mirage_forge/.ipc.sock"
        private const val MAX_FRAME_BYTES = 4 * 1024 * 1024
        private const val DEFAULT_TIMEOUT_MS = 6_000
    }

    fun isSocketReachable(): Boolean {
        return try {
            val resp = call("daemon.ping", "{}", timeoutMs = 1_200)
            resp.contains("\"ok\":true")
        } catch (_: Throwable) {
            false
        }
    }

    @Throws(IOException::class)
    fun call(op: String, paramsJson: String = "{}", timeoutMs: Int = DEFAULT_TIMEOUT_MS): String {
        val id = reqSeq.getAndIncrement()
        val safeParams = paramsJson.trim().ifEmpty { "{}" }
        val payload = """{"v":1,"id":$id,"op":"${escapeJson(op)}","params":$safeParams}"""

        LocalSocket(LocalSocket.SOCKET_STREAM).use { sock ->
            sock.connect(LocalSocketAddress(socketPath, LocalSocketAddress.Namespace.FILESYSTEM))
            sock.soTimeout = timeoutMs

            val out = BufferedOutputStream(sock.outputStream)
            writeFrame(out, payload.toByteArray(StandardCharsets.UTF_8))

            val input = DataInputStream(BufferedInputStream(sock.inputStream))
            val respBytes = readFrame(input)
            return String(respBytes, StandardCharsets.UTF_8)
        }
    }

    @Throws(IOException::class)
    private fun writeFrame(out: BufferedOutputStream, bytes: ByteArray) {
        if (bytes.size > MAX_FRAME_BYTES) {
            throw IOException("Frame exceeds 4 MiB limit: ${bytes.size}")
        }
        val header = ByteBuffer.allocate(4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(bytes.size)
            .array()
        out.write(header)
        out.write(bytes)
        out.flush()
    }

    @Throws(IOException::class)
    private fun readFrame(input: DataInputStream): ByteArray {
        val header = ByteArray(4)
        input.readFully(header)
        val len = ByteBuffer.wrap(header)
            .order(ByteOrder.LITTLE_ENDIAN)
            .int
        if (len <= 0 || len > MAX_FRAME_BYTES) {
            throw IOException("Invalid UDS frame length: $len")
        }
        val buf = ByteArray(len)
        input.readFully(buf)
        return buf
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
