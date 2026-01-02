package com.wind.mdm.service.vpn

object WhatsAppFilter {
    // Whitelist: These are CRITICAL for text chats and calls to work
    private val ALLOWED_EXACT_MATCH = setOf(
        "g.whatsapp.net",       // Main Chat Signaling
        "v.whatsapp.net",       // Voice/Video Signaling
        "c.whatsapp.net",       // Connection
        "web.whatsapp.com",     // Web version
        "whatsapp.com",         // Website/Auth
        "www.whatsapp.com"
    )

    // Blocklist: Only target Content Delivery Networks (CDNs) used for media
    private val BLOCKED_KEYWORDS = listOf(
        "mms",          // Multimedia Messaging
        "mmg",          // Multimedia General
        "media",        // General Media (e.g., media-sjc3-1.cdn.whatsapp.net)
        "pps",          // Profile Pictures
        "fna",          // Facebook Network Appliance (mostly media cache)
        "fbcdn"         // Facebook CDN (often used for WhatsApp media)
    )

    fun shouldBlock(domain: String): Boolean {
        val lower = domain.lowercase()

        // 1. Safety Pass: If it's a critical chat domain, ALLOW it immediately
        if (ALLOWED_EXACT_MATCH.any { lower.endsWith(it) }) {
            return false
        }

        // 2. Block Logic: Only block if it contains known media keywords
        if (lower.contains("whatsapp") || lower.contains("fbcdn")) {
            return BLOCKED_KEYWORDS.any { lower.contains(it) }
        }

        return false
    }
}