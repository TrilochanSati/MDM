package com.wind.mdm.data.datastore


import android.content.Intent
import androidx.core.content.ContextCompat
import com.wind.mdm.service.vpn.MdmVpnService
import com.wind.mdm.service.vpn.ProxyConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VpnPolicyController @Inject constructor() {

    @Volatile
    private var whatsappMediaRestricted = false
    private var ipv6VpnEnabled = false
    private var forceProxy = false
    private var disableWebview = false


    fun setWhatsAppMediaRestricted(enabled: Boolean) {
        whatsappMediaRestricted = enabled
    }

    fun ipv6VpnEnabled(enabled: Boolean) {
        ipv6VpnEnabled = enabled
    }


    fun forceProxyEnabled(enabled: Boolean) {
        forceProxy = enabled
    }

    fun disableWebview(enabled: Boolean) {
        disableWebview = enabled
    }


    fun isWhatsAppMediaRestricted(): Boolean = whatsappMediaRestricted
}