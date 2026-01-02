package com.wind.mdm

import android.app.Activity
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wind.mdm.service.vpn.MdmVpnService
import com.wind.mdm.service.vpn.VpnPermissionManager
import com.wind.mdm.ui.block_app.BlockAppScreen
import com.wind.mdm.ui.disable_activities.DisableActivityScreen
import com.wind.mdm.ui.force_vpn.ForceVpnScreen
import com.wind.mdm.ui.home.HomeScreen
import com.wind.mdm.ui.theme.MDMTheme
import com.wind.mdm.util.Routes
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private lateinit var dpm: DevicePolicyManager


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        // 🔑 ENTER kiosk / lock task mode
        if (dpm.isLockTaskPermitted(packageName)) {
            startLockTask()
        }

        if( !hasUsageAccess(this))

        {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        enableEdgeToEdge()
        setContent {
            MDMTheme {

                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME

                ) {

                    composable(Routes.BLOCK_APP) {
                        BlockAppScreen(
                            onNavigate = {
                                navController.navigate(it.route)
                            }
                        )


                    }

                    composable(Routes.HOME) {
                        HomeScreen(
                            onNavigate = {
                                navController.navigate(it.route)
                            }
                        )


                    }


                    composable(Routes.FORCE_PROXY) {
                        ForceVpnScreen(
                            onNavigate = {
                                navController.navigate(it.route)
                            }
                        )


                    }

                    composable(Routes.RESTRICT_ACTIVITY) {
                        DisableActivityScreen(
                            onNavigate = {
                                navController.navigate(it.route)
                            }
                        )
                    }


                }

            }
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == VpnPermissionManager.VPN_REQUEST_CODE &&
            resultCode == Activity.RESULT_OK
        ) {
            // ✅ THIS is the correct place
            ContextCompat.startForegroundService(
                this,
                Intent(this, MdmVpnService::class.java)
            )
        }
    }

    // 🔑 EXIT kiosk / lock task mode
    private fun exitKioskMode() {
        stopLockTask()
    }
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}