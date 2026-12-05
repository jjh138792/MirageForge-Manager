package com.mirageforge.manager.ipc

import android.net.LocalSocket
import android.net.LocalSocketAddress
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * 4-byte little-endian length-prefixed JSON-RPC client over Unix Domain Socket.
 * Matches Rust daemon framing in cli/src/daemon.rs 1:1.
 */
class UdsRpcClient(
    private val socketPath: String = DEFAULT_SOCKET_PATH
) {
    private val reqSeq = AtomicLong(1L)

    companion object {
        const val DEFAULT_SOCKET_PATH = "/data/adb/mirage_forge/.ipc.sock"
        private const val MAX_FRAME_BYTES = 16 * 1024 * 1024 // 16 MiB
        private const val DEFAULT_TIMEOUT_MS = 8_000
    }

    fun isSocketReachable(): Boolean {
        return try {
            val resp = call("ping", "{}", timeoutMs = 1_500)
            resp.contains("\"ok\":true")
        } catch (_: Throwable) {
            false
        }
    }

    @Throws(IOException::class)
    fun call(method: String, paramsJson: String = "{}", timeoutMs: Int = DEFAULT_TIMEOUT_MS): String {
        val id = reqSeq.getAndIncrement()
        val safeParams = paramsJson.trim().ifEmpty { "{}" }
        val payload = """{"id":$id,"method":"${escapeJson(method)}","params":$safeParams}"""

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

    /**
     * Opens a persistent UDS connection and subscribes to `logs.subscribe`.
     * Blocks until [running] becomes false or the peer closes the socket.
     */
    @Throws(IOException::class)
    fun subscribeLogs(
        pkgFilter: String,
        includeNoise: Boolean,
        running: AtomicBoolean,
        onSocketOpened: (LocalSocket) -> Unit,
        onEventJson: (String) -> Unit
    ) {
        val id = reqSeq.getAndIncrement()
        val filterField = if (pkgFilter.isBlank()) "null" else "\"${escapeJson(pkgFilter)}\""
        val payload = """{"id":$id,"method":"logs.subscribe","params":{"pkg":$filterField,"includeNoise":$includeNoise}}"""

        LocalSocket(LocalSocket.SOCKET_STREAM).use { sock ->
            sock.connect(LocalSocketAddress(socketPath, LocalSocketAddress.Namespace.FILESYSTEM))
            sock.soTimeout = 0 // blocking stream
            onSocketOpened(sock)

            val out = BufferedOutputStream(sock.outputStream)
            writeFrame(out, payload.toByteArray(StandardCharsets.UTF_8))

            val input = DataInputStream(BufferedInputStream(sock.inputStream))
            // First frame is the RPC ack {"id":...,"ok":true,"result":{"subscribed":true}}
            val ack = String(readFrame(input), StandardCharsets.UTF_8)
            if (!ack.contains("\"ok\":true")) {
                throw IOException("logs.subscribe rejected: $ack")
            }

            while (running.get()) {
                val frame = try {
                    readFrame(input)
                } catch (_: EOFException) {
                    break
                }
                if (!running.get()) break
                val text = String(frame, StandardCharsets.UTF_8).trim()
                if (text.isNotEmpty()) {
                    onEventJson(text)
                }
            }
        }
    }

    @Throws(IOException::class)
    private fun writeFrame(out: BufferedOutputStream, bytes: ByteArray) {
        if (bytes.size > MAX_FRAME_BYTES) {
            throw IOException("Frame exceeds max size: ${bytes.size}")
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
