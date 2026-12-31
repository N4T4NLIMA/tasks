package org.tasks.themes

import android.app.Activity
import android.content.Intent
import android.os.Parcelable
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.parcelize.Parcelize
import org.tasks.R
import org.tasks.extensions.Context.isNightMode
import org.tasks.preferences.Preferences

@Parcelize
class ThemeBase(val index: Int) : Parcelable {

    val isFree: Boolean
        get() = BaseTheme.isFree(index)

    fun isDarkTheme(activity: Activity): Boolean =
        if (index == 4 || index == 5) activity.isNightMode else index > 0

    fun getSettingsSurfaceColor(activity: Activity) =
        if (isDarkTheme(activity)) SETTINGS_SURFACE_DARK else SETTINGS_SURFACE_LIGHT

    fun set(activity: Activity) = activity.setTheme(THEMES[index])

    fun setDefaultNightMode() = AppCompatDelegate.setDefaultNightMode(NIGHT_MODE[index])

    companion object {
        const val EXTRA_THEME_OVERRIDE = "extra_theme_override"
        const val DEFAULT_BASE_THEME = 5

        private val NIGHT_MODE = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES,
            AppCompatDelegate.MODE_NIGHT_YES,
            AppCompatDelegate.MODE_NIGHT_YES,
            AppCompatDelegate.MODE_NIGHT_AUTO_TIME,
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        )
        private val THEMES = intArrayOf(
            R.style.Tasks,
            R.style.ThemeBlack,
            R.style.Tasks,
            R.style.Wallpaper,
            R.style.Tasks,
            R.style.Tasks,
        )

        fun getThemeBase(preferences: Preferences, intent: Intent?) =
            if (intent != null && intent.hasExtra(EXTRA_THEME_OVERRIDE)) {
                ThemeBase(intent.getIntExtra(EXTRA_THEME_OVERRIDE, DEFAULT_BASE_THEME))
            } else {
                ThemeBase(preferences.themeBase)
            }
    }
}
