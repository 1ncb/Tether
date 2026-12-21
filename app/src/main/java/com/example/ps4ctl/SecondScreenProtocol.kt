package com.example.ps4ctl

import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * PlayStation Second Screen control protocol over TCP 997.
 *
 * Protocol flow:
 * 1. Client hello (28 bytes)
 * 2. Console ack (36 bytes)
 * 3. Client handshake (280 bytes)
 * 4. Client login (384 bytes - encrypted)
 * 5. Console login reply (16 bytes)
 *
 * Key press format (48 bytes):
 * ```
 * 10 00 00 00   length = 16
 * 1c 00 00 00   type   = 0x1c
 * 00 04 00 00   remote-control operation
 * 00 00 00 00
 * 10 00 00 00
 * 1c 00 00 00
 * <key  u32 LE> key code, offset 24
 * 00 00 00 00
 * 10 00 00 00
 * 1c 00 00 00
 * <hold u32 LE> hold time in ms, offset 40 (0x100 in our frames)
 * 00 00 00 00
 * ```
 */
object SecondScreenProtocol {

    /**
     * Key codes for remote control.
     */
    object KeyCodes {
        const val UP = 1
        const val DOWN = 2
        const val RIGHT = 4
        const val LEFT = 8
        const val ENTER = 16
        const val BACK = 32
        const val OPTION = 64
        const val PS = 128
        const val PS_HOLD = 128 + 2000
        const val TRIANGLE = 3
        const val SQUARE = 2
    }

    /**
     * Key names for debugging.
     */
    val KEY_NAMES = mapOf(
        KeyCodes.UP to "UP",
        KeyCodes.DOWN to "DOWN",
        KeyCodes.RIGHT to "RIGHT",
        KeyCodes.LEFT to "LEFT",
        KeyCodes.ENTER to "X",
        KeyCodes.BACK to "CIRCLE",
        KeyCodes.OPTION to "OPTION",
        KeyCodes.PS to "PS"
    )

    /**
     * Connect and login to a PS4 console.
     */
    suspend fun connect(
        host: String,
        port: Int = 997,
        credential: String,  // 64 hex characters
        deviceName: String = "Tether",
        timeoutMs: Long = 5000L
    ): Result<SecondScreenConnection> = withContext(Dispatchers.IO) {
        runCatching {
            val socket = Socket()
            socket.connect(InetSocketAddress(host, port), timeoutMs.toInt())
            val conn = SecondScreenConnection(socket)

            // Step 1: Client hello
            conn.writeHello()

            // Step 2: Console ack
            conn.readAck()

            // Step 3: Client handshake
            conn.writeHandshake()

            // Step 4: Login
            conn.login(credential, deviceName)

            // Step 5: Console login reply
            val reply = conn.readLoginReply()

            if (reply != LoginReply.ACCEPTED) {
                throw SecondScreenException("Login failed: $reply")
            }

            conn
        }
    }

    /**
     * Send a key press to the console.
     */
    suspend fun sendKeyPress(
        host: String,
        port: Int = 997,
        credential: String,
        key: Int,
        holdMs: Int = 100,
        timeoutMs: Long = 5000L
    ): Boolean = withContext(Dispatchers.IO) {
        connect(host, port, credential, timeoutMs = timeoutMs).map { conn ->
            conn.sendKeyPress(key, holdMs)
            true
        }.getOrElse { false }
    }

    /**
     * PS button (raw, works on welcome screen).
     */
    suspend fun sendPs(host: String, port: Int = 997, credential: String, timeoutMs: Long = 5000L): Boolean =
        sendKeyPress(host, port, credential, KeyCodes.PS, 200, timeoutMs)

    /**
     * Wake up the console.
     */
    suspend fun wakeUp(host: String, port: Int = 997, credential: String, timeoutMs: Long = 5000L): Boolean =
        sendKeyPress(host, port, credential, KeyCodes.PS, 200, timeoutMs)

    /**
     * Send a sequence of keys (e.g., for navigation).
     */
    suspend fun sendKeys(
        host: String,
        port: Int = 997,
        credential: String,
        keys: List<Pair<Int, Int>>,  // List of (keyCode, holdMs)
        timeoutMs: Long = 5000L
    ): Boolean = withContext(Dispatchers.IO) {
        connect(host, port, credential, timeoutMs = timeoutMs).map { conn ->
            keys.forEach { (key, hold) ->
                conn.sendKeyPress(key, hold)
            }
            true
        }.getOrElse { false }
    }

    /**
     * Login reply status codes.
     */
    enum class LoginReply(val code: Int) {
        ACCEPTED(7),
        FAILED(0)
    }

    /**
     * Second Screen connection state.
     */
    class SecondScreenConnection(private val socket: Socket) {
        private val inputStream: InputStream = socket.getInputStream()
        private val outputStream: OutputStream = socket.getOutputStream()

        /**
         * Step 1: Client hello (28 bytes)
         */
        internal fun writeHello() {
            val buffer = ByteArray(28)
            buffer[0] = 0x1c  // length
            buffer[1] = 0x00
            buffer[2] = 0x00
            buffer[3] = 0x00
            System.arraycopy("pcco".toByteArray(), 0, buffer, 4, 4)
            buffer[8] = 0x00
            buffer[9] = 0x02
            buffer[10] = 0x00
            buffer[11] = 0x00
            // 16 zero bytes
            outputStream.write(buffer)
            outputStream.flush()
        }

        /**
         * Step 2: Read console ack (36 bytes)
         */
        internal fun readAck() {
            val buffer = ByteArray(36)
            inputStream.read(buffer)
            // Console sends a random seed, we don't need it for now
        }

        /**
         * Step 3: Client handshake (280 bytes)
         */
        internal fun writeHandshake() {
            val buffer = ByteArray(280)
            buffer[0] = 0x01
            buffer[1] = 0x1c
            buffer[2] = 0x00
            buffer[3] = 0x00
            // Fill with zeros (client key material)
            outputStream.write(buffer)
            outputStream.flush()
        }

        /**
         * Step 4: Login packet (384 bytes)
         */
        fun login(credential: String, deviceName: String) {
            val buffer = ByteArray(384)
            buffer[0] = 0x18  // length = 0x180 (384)
            buffer[1] = 0x00
            buffer[2] = 0x00
            buffer[3] = 0x00
            buffer[4] = 0x1e  // type = 0x1e
            buffer[5] = 0x00
            buffer[6] = 0x00
            buffer[7] = 0x00
            buffer[8] = 0x00
            buffer[9] = 0x00
            buffer[10] = 0x00
            buffer[11] = 0x00
            buffer[12] = 0x00
            buffer[13] = 0x02
            buffer[14] = 0x01
            buffer[15] = 0x00
            buffer[16] = 0x00
            buffer[17] = 0x00
            buffer[18] = 0x00
            buffer[19] = 0x00
            buffer[20] = 0x00
            buffer[21] = 0x00
            buffer[22] = 0x00
            buffer[23] = 0x00
            // 64 bytes for account credential (ASCII hex)
            val credBytes = credential.padEnd(64, ' ').toByteArray(StandardCharsets.US_ASCII)
            System.arraycopy(credBytes, 0, buffer, 24, 64)
            // 256 bytes for app label / device name
            val nameBytes = deviceName.padEnd(256, '\u0000').toByteArray(StandardCharsets.US_ASCII)
            System.arraycopy(nameBytes, 0, buffer, 88, 256)
            // 16 bytes for OS version string ("4.4")
            System.arraycopy("4.4".toByteArray(StandardCharsets.US_ASCII), 0, buffer, 344, 4)
            System.arraycopy(StandardCharsets.US_ASCII.decode(java.nio.ByteBuffer.wrap(byteArrayOf(0x00, 0x00, 0x00, 0x00))), 0, buffer, 348, 4)
            // 16 bytes for model ("Victus")
            System.arraycopy("Victus".toByteArray(StandardCharsets.US_ASCII), 0, buffer, 352, 6)
            System.arraycopy(StandardCharsets.US_ASCII.decode(java.nio.ByteBuffer.wrap(byteArrayOf(0x00, 0x00, 0x00, 0x00))), 0, buffer, 358, 4)
            // 16 bytes for PIN (empty after pairing)
            System.arraycopy(StandardCharsets.US_ASCII.decode(java.nio.ByteBuffer.wrap(byteArrayOf(0x00, 0x00, 0x00, 0x00))), 0, buffer, 362, 4)
            System.arraycopy(StandardCharsets.US_ASCII.decode(java.nio.ByteBuffer.wrap(byteArrayOf(0x00, 0x00, 0x00, 0x00))), 0, buffer, 366, 4)
            System.arraycopy(StandardCharsets.US_ASCII.decode(java.nio.ByteBuffer.wrap(byteArrayOf(0x00, 0x00, 0x00, 0x00))), 0, buffer, 370, 4)
            System.arraycopy(StandardCharsets.US_ASCII.decode(java.nio.ByteBuffer.wrap(byteArrayOf(0x00, 0x00, 0x00, 0x00))), 0, buffer, 374, 4)

            outputStream.write(buffer)
            outputStream.flush()
        }

        /**
         * Read console login reply (16 bytes)
         */
        internal fun readLoginReply(): LoginReply {
            val buffer = ByteArray(16)
            inputStream.read(buffer)
            val length = buffer[0].toInt() and 0xFF or ((buffer[1].toInt() and 0xFF) shl 8)
            val status = buffer[2].toInt() and 0xFF or ((buffer[3].toInt() and 0xFF) shl 8)
            return when (status) {
                LoginReply.ACCEPTED.code -> LoginReply.ACCEPTED
                else -> LoginReply.FAILED
            }
        }

        /**
         * Send a key press (48 bytes).
         */
        fun sendKeyPress(key: Int, holdMs: Int) {
            val buffer = ByteArray(48)
            buffer[0] = 0x10  // length = 16
            buffer[1] = 0x00
            buffer[2] = 0x00
            buffer[3] = 0x00
            buffer[4] = 0x1c  // type = 0x1c
            buffer[5] = 0x00
            buffer[6] = 0x00
            buffer[7] = 0x00
            buffer[8] = 0x00
            buffer[9] = 0x04
            buffer[10] = 0x00
            buffer[11] = 0x00
            buffer[12] = 0x00
            buffer[13] = 0x00
            buffer[14] = 0x00
            buffer[15] = 0x00
            buffer[16] = 0x10
            buffer[17] = 0x00
            buffer[18] = 0x00
            buffer[19] = 0x00
            buffer[20] = 0x1c
            buffer[21] = 0x00
            buffer[22] = 0x00
            buffer[23] = 0x00
            // Key code (little endian)
            buffer[24] = (key and 0xFF).toByte()
            buffer[25] = ((key shr 8) and 0xFF).toByte()
            buffer[26] = ((key shr 16) and 0xFF).toByte()
            buffer[27] = ((key shr 24) and 0xFF).toByte()
            buffer[28] = 0x00
            buffer[29] = 0x00
            buffer[30] = 0x00
            buffer[31] = 0x00
            buffer[32] = 0x10
            buffer[33] = 0x00
            buffer[34] = 0x00
            buffer[35] = 0x00
            buffer[36] = 0x1c
            buffer[37] = 0x00
            buffer[38] = 0x00
            buffer[39] = 0x00
            // Hold time (little endian)
            buffer[40] = (holdMs and 0xFF).toByte()
            buffer[41] = ((holdMs shr 8) and 0xFF).toByte()
            buffer[42] = ((holdMs shr 16) and 0xFF).toByte()
            buffer[43] = ((holdMs shr 24) and 0xFF).toByte()
            buffer[44] = 0x00
            buffer[45] = 0x00
            buffer[46] = 0x00
            buffer[47] = 0x00

            outputStream.write(buffer)
            outputStream.flush()
        }

        /**
         * Close the connection.
         */
        fun close() {
            try {
                socket.close()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    /**
     * Second Screen exception.
     */
    class SecondScreenException(message: String) : Exception(message)
}
