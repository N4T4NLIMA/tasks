package org.tasks.preferences.fragments

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.tasks.R
import org.tasks.preferences.Preferences
import org.tasks.widget.WidgetPreferences

/** Compose state of one widget's settings, written through to [Preferences]. */
class WidgetSettingsState(
    private val context: Context,
    private val preferences: Preferences,
    private val widgetPreferences: WidgetPreferences,
    private val appWidgetId: Int,
) {
    private val switches = mutableStateMapOf<Int, Boolean>()
    private val choices = mutableStateMapOf<Int, String>()
    private val numbers = mutableStateMapOf<Int, Int>()

    var filterTitle by mutableStateOf<String?>(null)
    var themeIndex by mutableIntStateOf(widgetPreferences.themeIndex)
        private set
    var color by mutableIntStateOf(widgetPreferences.color)
        private set

    init {
        // header and footer follow the row opacity until they are changed on their own
        val row = number(R.string.p_widget_opacity, 100)
        listOf(R.string.p_widget_header_opacity, R.string.p_widget_footer_opacity).forEach {
            setNumber(it, number(it, row))
        }
    }

    fun updateTheme() {
        themeIndex = widgetPreferences.themeIndex
        color = widgetPreferences.color
    }

    fun switch(resId: Int, default: Boolean = true): Boolean =
        switches[resId] ?: preferences.getBoolean(key(resId), default)

    fun setSwitch(resId: Int, value: Boolean) {
        preferences.setBoolean(key(resId), value)
        switches[resId] = value
    }

    fun choice(resId: Int): String =
        choices[resId] ?: preferences.getStringValue(key(resId)) ?: "0"

    fun setChoice(resId: Int, value: String) {
        preferences.setString(key(resId), value)
        choices[resId] = value
    }

    fun number(resId: Int, default: Int): Int =
        numbers[resId] ?: preferences.getInt(key(resId), default)

    fun setNumber(resId: Int, value: Int) {
        preferences.setInt(key(resId), value)
        numbers[resId] = value
    }

    private fun key(resId: Int) = context.getString(resId) + appWidgetId
}
