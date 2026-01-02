package com.wind.mdm.service.vpn



object InAppBrowserDetector {

    fun shouldBlock(packet: ByteArray, length: Int): Boolean {
        try {
            // Ensure we have enough data to parse
            if (length < 20) return false

            // Check IP version (first 4 bits)
            val version = (packet[0].toInt() shr 4) and 0x0F

            if (version == 4) {
                // IPv4 header length (in 32-bit words)
                val ipHeaderLength = (packet[0].toInt() and 0x0F) * 4

                // Check if it's TCP (protocol = 6)
                val protocol = packet[9].toInt() and 0xFF
                if (protocol != 6) return false

                // Ensure packet is large enough for TCP header
                if (length < ipHeaderLength + 20) return false

                // TCP data offset (in 32-bit words)
                val tcpDataOffset = ((packet[ipHeaderLength + 12].toInt() shr 4) and 0x0F) * 4
                val payloadOffset = ipHeaderLength + tcpDataOffset

                // Check if there's actual payload
                if (payloadOffset >= length) return false

                // Convert payload to string for inspection
                val payloadLength = length - payloadOffset
                val payload = String(packet, payloadOffset, payloadLength, Charsets.ISO_8859_1)

                // Check for HTTP/HTTPS WebView indicators
                return isWebViewRequest(payload)

            } else if (version == 6) {
                // IPv6 handling
                val ipHeaderLength = 40 // Fixed IPv6 header size

                // Next header field (protocol)
                val nextHeader = packet[6].toInt() and 0xFF
                if (nextHeader != 6) return false // Not TCP

                if (length < ipHeaderLength + 20) return false

                val tcpDataOffset = ((packet[ipHeaderLength + 12].toInt() shr 4) and 0x0F) * 4
                val payloadOffset = ipHeaderLength + tcpDataOffset

                if (payloadOffset >= length) return false

                val payloadLength = length - payloadOffset
                val payload = String(packet, payloadOffset, payloadLength, Charsets.ISO_8859_1)

                return isWebViewRequest(payload)
            }

            return false

        } catch (e: Exception) {
            // Log error if needed: Log.e("VPNService", "Error parsing packet", e)
            return false
        }
    }

    private fun isWebViewRequest(payload: String): Boolean {
        // Check if it's an HTTP request
        if (!payload.startsWith("GET") &&
            !payload.startsWith("POST") &&
            !payload.startsWith("PUT") &&
            !payload.startsWith("DELETE") &&
            !payload.startsWith("HEAD")) {
            return false
        }

        val lowerPayload = payload.lowercase()

        // CRITICAL: Only block if X-Requested-With header is present
        // This header is automatically added by WebView but NOT by regular browsers
        val hasXRequestedWith = lowerPayload.contains("x-requested-with:")

        // Additionally check for WebView-specific User-Agent pattern
        // WebView UA contains "; wv)" which regular Chrome does NOT have
        val hasWebViewUA = lowerPayload.contains("; wv)")

        // Block ONLY if:
        // 1. X-Requested-With header exists (most reliable WebView indicator), OR
        // 2. User-Agent explicitly contains "; wv)" (WebView marker)
        //
        // This will NOT block:
        // - Regular Chrome browser (no X-Requested-With, no "; wv)")
        // - Firefox, Edge, etc.
        // - Other browser apps
        return hasXRequestedWith || hasWebViewUA
    }

    // Optional: Helper function to extract package name from X-Requested-With header
    private fun getRequestingPackage(payload: String): String? {
        try {
            val lines = payload.lines()
            val xRequestedWithLine = lines.find {
                it.lowercase().startsWith("x-requested-with:")
            }
            return xRequestedWithLine?.substringAfter(":")?.trim()
        } catch (e: Exception) {
            return null
        }
    }
}

object PacketHeuristics {

    private const val UDP = 17
    private const val TCP = 6

    private const val MAX_CHAT_PACKET = 1200
    private const val MAX_UDP_KEEPALIVE = 300
    private const val MEDIA_PACKET_SIZE = 12_000
    private const val MEDIA_FLOW_BYTES = 300_000
    private const val MEDIA_FLOW_TIME = 3_000

    data class FlowKey(
        val srcIp: String,
        val dstIp: String,
        val protocol: Int
    )

    data class FlowState(
        var bytes: Long = 0,
        var startTime: Long = System.currentTimeMillis(),
        var lastSeen: Long = System.currentTimeMillis()
    )

    private val flows = mutableMapOf<FlowKey, FlowState>()

    fun shouldDrop(packet: ByteArray): Boolean {
        val proto = protocol(packet)
        val size = totalLength(packet)
        val flow = updateFlow(packet)
        val age = System.currentTimeMillis() - flow.startTime

        // 1️⃣ allow chat packets
        if (size <= MAX_CHAT_PACKET) return false

        // 2️⃣ allow UDP keepalive
        if (proto == UDP && size <= MAX_UDP_KEEPALIVE) return false

        // 3️⃣ drop large packets
        if (size >= MEDIA_PACKET_SIZE) return true

        // 4️⃣ drop sustained flows
        if (flow.bytes >= MEDIA_FLOW_BYTES && age <= MEDIA_FLOW_TIME) {
            return true
        }

        return false
    }

    private fun updateFlow(packet: ByteArray): FlowState {
        val key = FlowKey(srcIp(packet), dstIp(packet), protocol(packet))
        val now = System.currentTimeMillis()
        val state = flows.getOrPut(key) { FlowState() }
        state.bytes += totalLength(packet)
        state.lastSeen = now
        return state
    }

    private fun protocol(packet: ByteArray): Int =
        packet[9].toInt() and 0xFF

    private fun totalLength(packet: ByteArray): Int =
        ((packet[2].toInt() and 0xFF) shl 8) or
                (packet[3].toInt() and 0xFF)

    private fun srcIp(packet: ByteArray): String =
        "${packet[12].toInt() and 0xFF}." +
                "${packet[13].toInt() and 0xFF}." +
                "${packet[14].toInt() and 0xFF}." +
                "${packet[15].toInt() and 0xFF}"

    private fun dstIp(packet: ByteArray): String =
        "${packet[16].toInt() and 0xFF}." +
                "${packet[17].toInt() and 0xFF}." +
                "${packet[18].toInt() and 0xFF}." +
                "${packet[19].toInt() and 0xFF}"
}