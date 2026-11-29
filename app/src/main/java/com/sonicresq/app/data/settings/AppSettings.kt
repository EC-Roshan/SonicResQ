package com.sonicresq.app.data.settings

import android.content.Context

/** User settings, saved on the phone. */
class AppSettings(context: Context) {

    private val prefs =
        context.getSharedPreferences("sonicresq_settings", Context.MODE_PRIVATE)

    /** Keep re-sending an SOS until someone acknowledges it. */
    var autoRepeat: Boolean
        get() = prefs.getBoolean("auto_repeat", true)
        set(value) = prefs.edit().putBoolean("auto_repeat", value).apply()

    /** How many times an SOS is sent when auto-repeat is on. */
    var maxAttempts: Int
        get() = prefs.getInt("max_attempts", 5)
        set(value) = prefs.edit().putInt("max_attempts", value).apply()

    /** Play a sound when an emergency is received. */
    var alarmSound: Boolean
        get() = prefs.getBoolean("alarm_sound", true)
        set(value) = prefs.edit().putBoolean("alarm_sound", value).apply()

    /** Vibrate when an emergency is received. */
    var vibrate: Boolean
        get() = prefs.getBoolean("vibrate", true)
        set(value) = prefs.edit().putBoolean("vibrate", value).apply()
}
