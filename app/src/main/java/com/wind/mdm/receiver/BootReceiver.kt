package com.wind.mdm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import com.wind.mdm.data.PolicyRepository
import com.wind.mdm.di.BootEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {

            val entryPoint = EntryPointAccessors.fromApplication(
                context,
                BootEntryPoint::class.java
            )

            CoroutineScope(Dispatchers.IO).launch {
                entryPoint.policyRepository().reapplyPolicies()
            }
        }
    }
}