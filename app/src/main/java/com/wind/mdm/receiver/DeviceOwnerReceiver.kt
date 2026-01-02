package com.wind.mdm.receiver

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.ComponentActivity
import com.wind.mdm.MainActivity
import com.wind.mdm.R
import com.wind.mdm.ui.theme.DeviceOwnerReceiver

class DeviceOwnerReceiver : DeviceAdminReceiver() {

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE)
                as DevicePolicyManager

        val adminComponent = ComponentName(
            context.applicationContext,
            DeviceOwnerReceiver::class.java
        )

        // Set work profile name
        dpm.setProfileName(adminComponent, context.getString(R.string.profile_name))

        // Launch main app UI
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(launchIntent)
    }
}