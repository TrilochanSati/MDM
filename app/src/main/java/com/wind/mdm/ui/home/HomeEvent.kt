package com.wind.mdm.ui.home

import android.app.Activity

sealed class HomeEvent {

    data class onRestrictFactoryReset(val allow: Boolean): HomeEvent()
    data class onRestrictHotspot(val allow: Boolean): HomeEvent()
    data class onOsUpdateDisabled(val allow: Boolean): HomeEvent()
    data class OnWhatsAppMediaBlocked(val allow: Boolean,val activity: Activity?): HomeEvent()
    data class OnIpv4VpnEnabled(val allow: Boolean, val activity: Activity?): HomeEvent()
    data class OnRestrictPublicWifi(val allow: Boolean): HomeEvent()
    data class OnRestrictTaskManager(val allow: Boolean): HomeEvent()
    data class OnRestrictAdb(val allow: Boolean): HomeEvent()
    data class OnRestrictApkInstall(val allow: Boolean): HomeEvent()
    data class OnDisableWebview(val allow: Boolean, val activity: Activity?): HomeEvent()

}