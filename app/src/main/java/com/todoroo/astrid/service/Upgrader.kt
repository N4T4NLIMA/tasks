package com.todoroo.astrid.service

import org.tasks.R
import org.tasks.preferences.Preferences
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import javax.inject.Inject

class Upgrader @Inject constructor(
    private val preferences: Preferences,
) {
    fun upgrade(from: Int, to: Int) {
        if (preferences.deviceInstallVersion == 0) {
            preferences.deviceInstallVersion = from
        }
        if (from == 0) {
            preferences.installVersion = to
            preferences.installDate = currentTimeMillis()
            preferences.deviceInstallVersion = to
        } else if (isMajorOrMinorUpdate(from, to)) {
            preferences.setBoolean(R.string.p_just_updated, true)
        }
        preferences.setCurrentVersion(to)
    }

    companion object {
        fun isMajorOrMinorUpdate(from: Int, to: Int): Boolean = from / 100 != to / 100
    }
}
