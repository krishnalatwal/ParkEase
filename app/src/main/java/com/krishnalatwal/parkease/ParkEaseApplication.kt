package com.krishnalatwal.parkease

import android.app.Application
import com.krishnalatwal.parkease.data.ParkEaseDatabase
import com.krishnalatwal.parkease.data.ParkEaseRepository
import com.krishnalatwal.parkease.data.SeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration

/** Manual dependency container — deliberately no DI framework to keep the build simple. */
class ParkEaseApplication : Application() {

    lateinit var repository: ParkEaseRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // osmdroid requires a user agent; tiles are OpenStreetMap, free, no key.
        Configuration.getInstance().userAgentValue = packageName
        val db = ParkEaseDatabase.get(this)
        repository = ParkEaseRepository(db)
        appScope.launch { SeedData.seedIfEmpty(db) }
    }
}
