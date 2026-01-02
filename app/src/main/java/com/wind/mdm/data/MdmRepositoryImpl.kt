package com.wind.mdm.data

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import com.wind.mdm.controller.MdmController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow

class MdmRepositoryImpl(
    @ApplicationContext    private val context: Context,
    private val blockedAppDao: BlockedAppDao,
    private val mdmController: MdmController
): MdmRepository {


    override suspend fun hideApp(packageName: String,hide: Boolean) {
        mdmController.setAppHidden(packageName,hide)
        blockedAppDao.hideApp(packageName,hide)
    }

    override fun getForegroundApp(): String? {
        val usm =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val end = System.currentTimeMillis()
        val start = end - 10_000

        val stats = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            start,
            end
        )

        return stats.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    override suspend fun blockApp(packageName: String,blocked: Boolean) {
        mdmController.setAppBlocked(packageName,blocked)
        blockedAppDao.blockApp(packageName,blocked)
    }



    override fun getBlockedApps(): Flow<List<BlockedApp>> {
        return blockedAppDao.getBlockedApps()
    }

    override suspend fun deleteApp(blockedApp: BlockedApp) {
        mdmController.setAppHidden(blockedApp.packageName,true)

        blockedAppDao.deleteApp(blockedApp)
    }

  override  suspend fun syncInstalledApps() {
        val pm = context.packageManager

        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        val apps = packages
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .map {
                BlockedApp(
                    appName = pm.getApplicationLabel(it).toString(),
                    packageName = it.packageName,
                )
            }

        blockedAppDao.insertAll(apps)
    }
}