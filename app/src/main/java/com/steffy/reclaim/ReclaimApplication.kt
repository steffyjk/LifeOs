package com.steffy.reclaim

import android.app.Application
import com.steffy.reclaim.core.di.AppContainer
import com.steffy.reclaim.data.coach.HealthCoachRepository
import com.steffy.reclaim.data.profile.ProfileRepository
import com.steffy.reclaim.data.profile.RoomProfileRepository
import com.steffy.reclaim.data.profile.WeightRepository
import com.steffy.reclaim.data.reclaim.ReclaimRepository
import com.steffy.reclaim.data.reclaim.RoomReclaimRepository

class ReclaimApplication : Application() {
    lateinit var container: AppContainer
        private set
    val profileRepository: ProfileRepository get() = legacyProfileRepo
    val weightRepository: WeightRepository get() = legacyProfileRepo
    val reclaimRepository: ReclaimRepository get() = legacyReclaimRepo
    val healthCoachRepository: HealthCoachRepository get() = container.healthCoachRepository

    private lateinit var legacyProfileRepo: RoomProfileRepository
    private lateinit var legacyReclaimRepo: ReclaimRepository

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val database = container.database
        legacyProfileRepo = RoomProfileRepository(database)
        legacyReclaimRepo = RoomReclaimRepository(database)
    }
}
