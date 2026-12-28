package com.steffy.reclaim

import android.app.Application
import com.steffy.reclaim.data.coach.HealthCoachRepository
import com.steffy.reclaim.data.coach.PreferencesStore
import com.steffy.reclaim.data.coach.RoomHealthCoachRepository
import com.steffy.reclaim.data.profile.ProfileRepository
import com.steffy.reclaim.data.profile.RoomProfileRepository
import com.steffy.reclaim.data.profile.WeightRepository
import com.steffy.reclaim.data.reclaim.ReclaimRepository
import com.steffy.reclaim.data.reclaim.RoomReclaimRepository
import com.steffy.reclaim.database.ReclaimDatabase

class ReclaimApplication : Application() {
    lateinit var profileRepository: ProfileRepository
        private set
    lateinit var weightRepository: WeightRepository
        private set
    lateinit var reclaimRepository: ReclaimRepository
        private set
    lateinit var healthCoachRepository: HealthCoachRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = ReclaimDatabase.getInstance(this)
        val profileRepo = RoomProfileRepository(database)
        profileRepository = profileRepo
        weightRepository = profileRepo
        reclaimRepository = RoomReclaimRepository(database)
        healthCoachRepository = RoomHealthCoachRepository(database, PreferencesStore(this))
    }
}
