package com.wind.mdm.di

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.wind.mdm.controller.MdmController
import com.wind.mdm.data.MdmDatabase
import com.wind.mdm.data.MdmRepository
import com.wind.mdm.data.MdmRepositoryImpl
import com.wind.mdm.receiver.DeviceOwnerReceiver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


private val Context.mdmDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mdm_prefs"
)

@Module
@InstallIn(SingletonComponent::class)

object AppModule {

    @Provides
    @Singleton
    fun provideMdmDatabase(app: Application): MdmDatabase{
        return Room.databaseBuilder(
            app,
            MdmDatabase::class.java,
            "mdm_db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideAdminComponent(
        @ApplicationContext context: Context
    ): ComponentName {
        return ComponentName(context, DeviceOwnerReceiver::class.java)
    }

    @Provides
    @Singleton
    fun provideMdmController(
        @ApplicationContext context: Context,
        adminComponent: ComponentName
    ): MdmController {
        return MdmController(context, adminComponent)
    }

    @Provides
    @Singleton
    fun provideMdmRepository(
        @ApplicationContext context: Context,
        db: MdmDatabase,
        mdmController: MdmController

    ): MdmRepository{
        return MdmRepositoryImpl(context=context,db.BlockedAppDao,mdmController)
    }

    @Provides
    @Singleton
    fun provideDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.mdmDataStore
}