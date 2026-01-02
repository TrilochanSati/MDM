package com.wind.mdm.service.vpn

object WhatsAppMediaPolicy {

    private val MEDIA_DOMAINS = listOf(
        "mmg.whatsapp.net",
        "media.whatsapp.net",
        "mms.whatsapp.net"
    )

    fun shouldBlockDns(domain: String): Boolean {
        return MEDIA_DOMAINS.any { domain.endsWith(it) }
    }

    fun shouldBlockUdp(): Boolean = true
}