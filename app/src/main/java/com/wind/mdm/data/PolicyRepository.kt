package com.wind.mdm.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.wind.mdm.controller.MdmController
import com.wind.mdm.data.datastore.MdmPreferences
import com.wind.mdm.data.datastore.VpnPolicyController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PolicyRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val mdmController: MdmController,
    private val vpnPolicy: VpnPolicyController,

    @ApplicationContext private val context: Context

) {

    val factoryResetDisabled: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.FACTORY_RESET_DISABLED] ?: false
        }

    val hotspotDisabled: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.HOTSPOT_DISABLED] ?: false
        }

    val osUpdateDisabled: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.OS_UPDATES_DISABLED] ?: false
        }

    val whatsappMediaBlocked: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.WHATSAPP_MEDIA_BLOCKED] ?: false
        }

    val ipv6VpnEnabled: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.IPV6_VPN_ENABLED] ?: false
        }


    val recentApps: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.RESTRICT_RECENT_APPS] ?: false
        }

    val restrictRecentApps: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.RESTRICT_RECENT_APPS] ?: false
        }


    val restrictPublicWifi: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.RESTRICT_PUBLIC_WIFI] ?: false
        }

    val restrictTaskManager: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.RESTRICT_TASK_MANAGER] ?: false
        }

    val restrictAdb: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.RESTRICT_ADB] ?: false
        }

    val restrictApkInstall: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.RESTRICT_APK_INSTALL] ?: false
        }

    val forceProxy: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.FORCE_PROXY] ?: false
        }

    val disableWebview: Flow<Boolean> =
        dataStore.data.map {
            it[MdmPreferences.DISABLE_WEBVIEW] ?: false
        }



    suspend fun setWebViewDisabled(blocked: Boolean) {
        vpnPolicy.disableWebview(blocked)

        if (blocked) {
            //      mdmController.enableAlwaysOnVpn(context.packageName)
        } else {
        //    mdmController.disableAlwaysOnVpn()
        }

        dataStore.edit {
            it[MdmPreferences.DISABLE_WEBVIEW] = blocked
        }
    }

    suspend fun setForceProxyVpnEnabled(blocked: Boolean) {
        vpnPolicy.forceProxyEnabled(blocked)

        if (blocked) {
            //      mdmController.enableAlwaysOnVpn(context.packageName)
        } else {
          //  mdmController.disableAlwaysOnVpn()
        }

        dataStore.edit {
            it[MdmPreferences.FORCE_PROXY] = blocked
        }
    }

    suspend fun setRestrictApkInstall(disabled: Boolean) {
        mdmController.setAdbDisabled(disabled)
        dataStore.edit {
            it[MdmPreferences.RESTRICT_APK_INSTALL] = disabled
        }
    }


    suspend fun setRestrictAdb(disabled: Boolean) {
        mdmController.setAdbDisabled(disabled)
        dataStore.edit {
            it[MdmPreferences.RESTRICT_ADB] = disabled
        }
    }

    suspend fun setTaskManagerRestricted(enable: Boolean) {
        if (enable) {
            mdmController.enableLockTask(enable)
            dataStore.edit {
                it[MdmPreferences.RESTRICT_TASK_MANAGER] = enable
            }
        } else {
            mdmController.disableLockTask()
            dataStore.edit {
                it[MdmPreferences.RESTRICT_TASK_MANAGER] = enable
            }
        }
    }

    suspend fun setRestrictPublicWifi(disabled: Boolean) {
        mdmController.blockPublicWifi(disabled)
        dataStore.edit {
            it[MdmPreferences.RESTRICT_PUBLIC_WIFI] = disabled
        }
    }

    suspend fun setOsUpdateDisabled(disabled: Boolean) {
        mdmController.setOsUpdatesAllowed(disabled)
        dataStore.edit {
            it[MdmPreferences.OS_UPDATES_DISABLED] = disabled
        }
    }

    suspend fun setFactoryResetDisabled(disabled: Boolean) {
        mdmController.setFactoryResetDisabled(disabled)
        dataStore.edit {
            it[MdmPreferences.FACTORY_RESET_DISABLED] = disabled
        }
    }

    suspend fun setHotspotDisabled(disabled: Boolean) {
        mdmController.setHotspotDisabled(disabled)
        dataStore.edit {
            it[MdmPreferences.HOTSPOT_DISABLED] = disabled
        }
    }


    suspend fun setWhatsAppMediaBlocked(blocked: Boolean) {
        vpnPolicy.setWhatsAppMediaRestricted(blocked)

        if (blocked) {
      //      mdmController.enableAlwaysOnVpn(context.packageName)
        } else {
        //    mdmController.disableAlwaysOnVpn()
        }

        dataStore.edit {
            it[MdmPreferences.WHATSAPP_MEDIA_BLOCKED] = blocked
        }
    }


    suspend fun setIpv4VpnEnabled(blocked: Boolean) {
        vpnPolicy.ipv6VpnEnabled(blocked)

        if (blocked) {
            //      mdmController.enableAlwaysOnVpn(context.packageName)
        } else {
      //      mdmController.disableAlwaysOnVpn()
        }

        dataStore.edit {
            it[MdmPreferences.IPV6_VPN_ENABLED] = blocked
        }
    }

    suspend fun reapplyPolicies() {
        dataStore.data.map { prefs ->
            setFactoryResetDisabled(
                prefs[MdmPreferences.FACTORY_RESET_DISABLED] ?: false
            )
            setHotspotDisabled(
                prefs[MdmPreferences.HOTSPOT_DISABLED] ?: false
            )
            setOsUpdateDisabled(
                prefs[MdmPreferences.OS_UPDATES_DISABLED] ?: false
            )
        }
    }
}