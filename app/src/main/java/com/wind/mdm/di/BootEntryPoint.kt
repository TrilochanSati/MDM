package com.wind.mdm.di

import com.wind.mdm.data.PolicyRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BootEntryPoint {
    fun policyRepository(): PolicyRepository
}