package com.wind.mdm.controller

import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.app.admin.FreezePeriod
import android.app.admin.SystemUpdatePolicy
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.widget.Toast
import com.wind.mdm.receiver.DeviceOwnerReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.MonthDay
import java.util.Collections
import javax.inject.Inject


class MdmController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adminComponent: ComponentName
) {

    private val dpm =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun setAppBlocked(packageName: String, blocked: Boolean) {
        dpm.setPackagesSuspended(
            adminComponent,
            arrayOf(packageName),
            blocked
        )
    }

    fun setAppHidden(packageName: String, hidden: Boolean) {
        dpm.setApplicationHidden(
            adminComponent,
            packageName,
            hidden
        )
    }

    fun uninstallApp(context: Context, packageName: String) {
        val packageInstaller = context.getPackageManager().getPackageInstaller()


        // Create an intent sender to receive the result of the uninstallation
        val intent: Intent = Intent(context, DeviceOwnerReceiver::class.java)
        intent.setAction("com.example.ACTION_UNINSTALL_COMPLETE")
        val sender = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )


        // Request uninstallation
        packageInstaller.uninstall(packageName, sender.getIntentSender())
    }

    fun setFactoryResetDisabled(disabled: Boolean) {
        if (disabled) {
            dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_FACTORY_RESET)
        } else {
            dpm.clearUserRestriction(adminComponent, UserManager.DISALLOW_FACTORY_RESET)
        }
    }

    fun setHotspotDisabled(disabled: Boolean) {
        if (disabled) {
            dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_TETHERING)
        } else {
            dpm.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_TETHERING)
        }
    }


    fun setOsUpdatesAllowed( allowed: Boolean) {
        if (allowed) {
            // Allow OS updates (default Android behavior)
            dpm.setSystemUpdatePolicy(adminComponent, null)
        } else {
            // Block OS updates completely
            val policy = SystemUpdatePolicy.createPostponeInstallPolicy()
            dpm.setSystemUpdatePolicy(adminComponent, policy)
        }
    }

    fun enableAlwaysOnVpn(vpnPackage: String) {
        dpm.setAlwaysOnVpnPackage(
            adminComponent,
            vpnPackage,
            true,
            emptySet() // lockdown, no bypass
        )
    }

    fun disableAlwaysOnVpn() {
        dpm.setAlwaysOnVpnPackage(adminComponent, null, false)
    }


    fun blockPublicWifi(block: Boolean) {
        if (block) {
            dpm.addUserRestriction(
                adminComponent,
                android.os.UserManager.DISALLOW_CONFIG_WIFI
            )
        } else {
            dpm.clearUserRestriction(
                adminComponent,
                android.os.UserManager.DISALLOW_CONFIG_WIFI
            )
        }
    }


    /**
     * Allow this app to enter Lock Task (kiosk) mode
     */
/*
    fun enableLockTask(packageName: String) {
        dpm.setLockTaskPackages(adminComponent, arrayOf(packageName))
    }
*/


     fun enableLockTask(disable: Boolean) {
        if (dpm.isAdminActive(adminComponent)) {
            try {
                if(disable)
                {
                    // Block recent apps screen (task manager)
                    dpm.addUserRestriction(adminComponent, "no_recent_apps")

                    // Additional restrictions for complete task manager blocking
                    dpm.addUserRestriction(adminComponent, "no_debugging_features")

                }
    else{
                    dpm.clearUserRestriction(adminComponent, "no_recent_apps")
                    dpm.clearUserRestriction(adminComponent, "no_debugging_features")
                }

            } catch (e: SecurityException) {
            }
        } else {
        }
    }



    /**
     * Disable Lock Task mode completely
     */
    fun disableLockTask() {
        dpm.setLockTaskPackages(adminComponent, emptyArray())
    }

    fun setAdbDisabled(disable: Boolean) {
        if (disable) {
            dpm.addUserRestriction(
                adminComponent,
                UserManager.DISALLOW_DEBUGGING_FEATURES
            )
        } else {
            dpm.clearUserRestriction(
                adminComponent,
                UserManager.DISALLOW_DEBUGGING_FEATURES
            )
        }
    }

    fun setApkInstallBlocked(block: Boolean) {
        if (block) {
            // 🔒 Strongest restriction
            dpm.addUserRestriction(
                adminComponent,
                UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY
            )
        } else {
            dpm.clearUserRestriction(
                adminComponent,
                UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY
            )
        }
    }


    fun getForegroundApp(context: Context): String? {
        val usm =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val endTime = System.currentTimeMillis()
        val startTime = endTime - 10_000 // last 10 seconds

        val usageStats = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )

        return usageStats
            ?.maxByOrNull { it.lastTimeUsed }
            ?.packageName
    }


}