package com.wind.mdm.data.datastore
import androidx.datastore.preferences.core.booleanPreferencesKey


object MdmPreferences {
    val FACTORY_RESET_DISABLED =
        booleanPreferencesKey("factory_reset_disabled")

    val HOTSPOT_DISABLED =
        booleanPreferencesKey("hotspot_disabled")

    val OS_UPDATES_DISABLED =
        booleanPreferencesKey("os_update_disabled")

    val WHATSAPP_MEDIA_BLOCKED =
        booleanPreferencesKey("whatsapp_media_blocked")

    val IPV6_VPN_ENABLED =
        booleanPreferencesKey("ipv6_vpn_enabled")

    val RESTRICT_PUBLIC_WIFI =
        booleanPreferencesKey("restrict_public_wifi")

    val RESTRICT_RECENT_APPS     =
        booleanPreferencesKey("restrict_recent_apps")

    val RESTRICT_TASK_MANAGER     =
        booleanPreferencesKey("restrict_task_manager")

    val RESTRICT_ADB     =
        booleanPreferencesKey("restrict_adb")


    val RESTRICT_APK_INSTALL     =
        booleanPreferencesKey("restrict_apk_install")

    val FORCE_PROXY     =
        booleanPreferencesKey("force_proxy")

    val DISABLE_WEBVIEW     =
        booleanPreferencesKey("disable_webview")
}


