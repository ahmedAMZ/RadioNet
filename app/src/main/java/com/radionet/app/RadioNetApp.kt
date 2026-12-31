package com.radionet.app

import android.app.Application
import com.radionet.app.data.local.AppDatabase
import com.radionet.app.data.settings.SettingsRepository
import com.radionet.app.playback.PlaybackRepository
import com.radionet.app.playback.RadioController

/**
 * Manual DI container for the skeleton — see PlaybackRepository's own note.
 * Swap for Hilt once the app grows past this stage.
 */
class RadioNetApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val playbackRepository: PlaybackRepository by lazy { PlaybackRepository.getInstance() }
    val radioController: RadioController by lazy { RadioController(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        com.radionet.app.i18n.AppLanguage.init(this)
    }
}
