package com.wind.mdm.ui.force_vpn

import android.R
import android.app.Activity
import com.wind.mdm.service.vpn.ProxyConfig

sealed class ForceVpnEvent {
    data class OnSetVpnEvent(val allow: Boolean,val activity: Activity?,val proxyConfig: ProxyConfig) : ForceVpnEvent()
}