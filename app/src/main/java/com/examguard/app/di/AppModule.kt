package com.examguard.app.di

import com.examguard.app.data.ble.BleScanner
import com.examguard.app.data.ble.BleScannerImpl
import com.examguard.app.data.repository.DeviceRepositoryImpl
import com.examguard.app.domain.repository.DeviceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds @Singleton
    abstract fun bindBleScanner(impl: BleScannerImpl): BleScanner

    @Binds @Singleton
    abstract fun bindDeviceRepository(impl: DeviceRepositoryImpl): DeviceRepository
}
