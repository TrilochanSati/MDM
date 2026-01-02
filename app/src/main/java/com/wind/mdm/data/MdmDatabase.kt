package com.wind.mdm.data

import androidx.room.Database
import androidx.room.RoomDatabase


@Database
 (
    entities = [BlockedApp::class],
    version=1
    )

abstract class MdmDatabase: RoomDatabase() {
    abstract val BlockedAppDao: BlockedAppDao
}