package com.example.ps4ctl

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.charset.StandardCharsets

/**
 * PlayStation Device Discovery Protocol (DDP) over UDP 987.
 *
 * Search request format:
 * ```
 * SRCH * HTTP/1.1
 * device-discovery-protocol-version:00030010
 * client-type:vr
 * host-id:aa:bb:cc:dd:ee:ff
 * host-type:ps4
 * host-name:probe
 * host-request-port:1987
 *
 * ```
 *
 * Response format:
 * ```
 * HTTP/1.1 200 Ok
 * host-id:78C8814D1207
 * host-type:PS4
 * host-name:PIRATE-STATION-4
 * host-request-port:997
 * device-discovery-protocol-version:00020020
 * system-version:13520001
 * ```
 */
object DdpDiscovery {

    private const val DDP_PORT = 987
    private const val REQUEST_TIMEOUT_MS = 3000L
    private const val BUFFER_SIZE = 1024

    private const val REQUEST = """SRCH * HTTP/1.1
device-discovery-protocol-version:00030010
client-type:vr
host-id:aa:bb:cc:dd:ee:ff
host-type:ps4
host-name:probe
host-request-port:1987

"""

    /**
     * Send a DDP search and return discovered PS4 consoles.
     */
    suspend fun discover(timeoutMs: Long = REQUEST_TIMEOUT_MS): List<Console> = withContext(Dispatchers.IO) {
        val consoles = mutableListOf<Console>()
        val socket = try {
            DatagramSocket().apply {
                soTimeout = timeoutMs.toInt()
                broadcast = true
            }
        } catch (e: Exception) {
            return@withContext consoles
        }

        try {
            // Send search request
            val requestBytes = REQUEST.toByteArray(StandardCharsets.US_ASCII)
            socket.send(DatagramPacket(requestBytes, requestBytes.size, InetAddress.getByName("255.255.255.255"), DDP_PORT))

            // Wait for responses
            val buffer = ByteArray(BUFFER_SIZE)
            val startTime = System.currentTimeMillis()
            var responseCount = 0

            while (System.currentTimeMillis() - startTime < timeoutMs) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val response = String(buffer, 0, packet.length, StandardCharsets.US_ASCII).trim()

                    if (response.startsWith("HTTP/1.1 200 Ok")) {
                        val hostIp = packet.address.hostAddress ?: continue
                        val console = parseResponse(response, hostIp)
                        if (console != null) {
                            consoles += console
                            responseCount++
                        }
                    }
                } catch (e: java.net.SocketTimeoutException) {
                    // Timeout, continue waiting
                } catch (e: Exception) {
                    // Other error, log and continue
                }
            }

            if (responseCount > 0) {
                // Log discovered consoles (would need a logger in real app)
            }
        } catch (e: Exception) {
            // Socket error, return what we have
        } finally {
            socket.close()
        }

        consoles
    }

    /**
     * Parse DDP response to extract console information.
     */
    private fun parseResponse(response: String, hostIp: String): Console? {
        val lines = response.lines()

        var hostName = "Unknown PS4"
        var requestPort = 997
        var systemVersion = ""

        for (line in lines) {
            when {
                line.startsWith("host-name:") -> hostName = line.substringAfter("host-name:").trim()
                line.startsWith("host-request-port:") -> requestPort = line.substringAfter("host-request-port:").trim().toIntOrNull() ?: 997
                line.startsWith("system-version:") -> systemVersion = line.substringAfter("system-version:").trim()
            }
        }

        // Request port 997 is the TCP control channel
        return Console(
            name = hostName,
            ip = hostIp,
            payloadPort = 9090, // Default, can be adjusted based on firmware
            klogPort = 3232,    // Default klog port
            ftpPort = 2121      // Default FTP port
        )
    }
}
