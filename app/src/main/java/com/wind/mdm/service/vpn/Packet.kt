package com.wind.mdm.service.vpn



enum class Protocol { TCP, UDP }

data class Packet(
    val destinationIp: String,
    val protocol: Protocol,
    val payloadSize: Int,
    val sni: String?
)