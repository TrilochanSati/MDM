package com.wind.mdm.data

import kotlinx.coroutines.flow.Flow


interface MdmRepository {

    suspend fun syncInstalledApps()


    suspend fun hideApp(packageName: String,hide: Boolean)


    suspend fun blockApp(packageName: String,blocked: Boolean)

    suspend fun deleteApp(blockedApp: BlockedApp)

    fun getForegroundApp(): String?



     fun getBlockedApps(): Flow<List<BlockedApp>>
}