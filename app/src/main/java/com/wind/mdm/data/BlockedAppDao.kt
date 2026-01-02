package com.wind.mdm.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedAppDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(apps: List<BlockedApp>)

    @Query("UPDATE BlockedApp SET hidden = :hide WHERE packageName = :packageName")
    suspend fun hideApp(packageName: String,hide: Boolean)



    @Query("UPDATE BlockedApp SET blocked = :blocked WHERE packageName = :packageName")
    suspend fun blockApp(packageName: String,blocked: Boolean)

    @Delete
    suspend fun deleteApp(blockedApp: BlockedApp)



    @Query("SELECT * FROM blockedapp")
     fun getBlockedApps(): Flow<List<BlockedApp>>


}