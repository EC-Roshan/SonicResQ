package com.sonicresq.app.app

import android.app.Application
import com.sonicresq.app.data.acoustic.AndroidAcousticEngine
import com.sonicresq.app.data.alert.AlertPlayer
import com.sonicresq.app.data.local.SonicResQDatabase
import com.sonicresq.app.data.repository.EmergencyRepository
import com.sonicresq.app.data.settings.AppSettings

class SonicResQApplication : Application() {

    val database: SonicResQDatabase by lazy {
        SonicResQDatabase.getInstance(this)
    }

    val emergencyRepository: EmergencyRepository by lazy {
        EmergencyRepository(
            database.emergencyDao()
        )
    }

    /** One speaker + microphone shared by the whole app. */
    val acousticEngine: AndroidAcousticEngine by lazy {
        AndroidAcousticEngine(this)
    }

    val settings: AppSettings by lazy {
        AppSettings(this)
    }

    val alertPlayer: AlertPlayer by lazy {
        AlertPlayer(this)
    }
}
