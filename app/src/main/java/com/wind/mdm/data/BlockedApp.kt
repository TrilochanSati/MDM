package com.wind.mdm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class BlockedApp(
    val appName:String,
    @PrimaryKey val packageName: String,
    val blocked: Boolean=false,
    val hidden: Boolean=false,

)