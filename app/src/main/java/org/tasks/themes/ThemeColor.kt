package org.tasks.themes

import android.app.Activity
import android.content.Context
import android.view.View
import androidx.annotation.ColorInt
import kotlinx.parcelize.Parcelize
import org.tasks.dialogs.ColorPalettePicker.Pickable

@Parcelize
class ThemeColor(
    val originalColor: Int,
    private val color: Int = originalColor,
) : Pickable {

    @get:ColorInt
    val primaryColor: Int
        // remove alpha
        get() = if (color == 0) BLUE else color or 0xFF000000.toInt()

    @get:ColorInt
    val colorOnPrimary: Int
        get() = contentColor(primaryColor)

    /** not white means dark background */
    val isDark: Boolean
        get() = colorOnPrimary != -1

    override val pickerColor: Int
        get() = primaryColor

    override val isFree: Boolean
        get() = when (originalColor) {
            -14575885, // blue_500
            -10453621, // blue_grey_500
            -14606047, // grey_900
            -> true
            else -> false
        }

    @Suppress("DEPRECATION")
    fun applyToNavigationBar(activity: Activity) {
        activity.window.navigationBarColor = primaryColor
        val decorView = activity.window.decorView
        val flags = decorView.systemUiVisibility
        decorView.systemUiVisibility =
            if (isDark) {
                flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
            }
    }

    override fun equals(other: Any?) =
        this === other || (other is ThemeColor && originalColor == other.originalColor)

    override fun hashCode() = originalColor

    companion object {
        val ICONS = intArrayOf(
            org.tasks.kmp.R.mipmap.ic_launcher_blue_grey,
            org.tasks.kmp.R.mipmap.ic_launcher_dark_grey,
            org.tasks.kmp.R.mipmap.ic_launcher_red,
            org.tasks.kmp.R.mipmap.ic_launcher_pink,
            org.tasks.kmp.R.mipmap.ic_launcher_purple,
            org.tasks.kmp.R.mipmap.ic_launcher_deep_purple,
            org.tasks.kmp.R.mipmap.ic_launcher_indigo,
            org.tasks.kmp.R.mipmap.ic_launcher_blue,
            org.tasks.kmp.R.mipmap.ic_launcher_light_blue,
            org.tasks.kmp.R.mipmap.ic_launcher_cyan,
            org.tasks.kmp.R.mipmap.ic_launcher_teal,
            org.tasks.kmp.R.mipmap.ic_launcher_green,
            org.tasks.kmp.R.mipmap.ic_launcher_light_green,
            org.tasks.kmp.R.mipmap.ic_launcher_lime,
            org.tasks.kmp.R.mipmap.ic_launcher_yellow,
            org.tasks.kmp.R.mipmap.ic_launcher_amber,
            org.tasks.kmp.R.mipmap.ic_launcher_orange,
            org.tasks.kmp.R.mipmap.ic_launcher_deep_orange,
            org.tasks.kmp.R.mipmap.ic_launcher_brown,
            org.tasks.kmp.R.mipmap.ic_launcher_grey,
        )

        val LAUNCHERS = arrayOf(
            ".BlueGrey",
            ".DarkGrey",
            ".Red",
            ".Pink",
            ".Purple",
            ".DeepPurple",
            ".Indigo",
            "",
            ".LightBlue",
            ".Cyan",
            ".Teal",
            ".Green",
            ".LightGreen",
            ".Lime",
            ".Yellow",
            ".Amber",
            ".Orange",
            ".DeepOrange",
            ".Brown",
            ".Grey",
        )

        val LAUNCHER_COLORS = intArrayOf(
            org.tasks.kmp.R.color.blue_grey_500,
            org.tasks.kmp.R.color.grey_900,
            org.tasks.kmp.R.color.red_500,
            org.tasks.kmp.R.color.pink_500,
            org.tasks.kmp.R.color.purple_500,
            org.tasks.kmp.R.color.deep_purple_500,
            org.tasks.kmp.R.color.indigo_500,
            org.tasks.kmp.R.color.blue_500,
            org.tasks.kmp.R.color.light_blue_500,
            org.tasks.kmp.R.color.cyan_500,
            org.tasks.kmp.R.color.teal_500,
            org.tasks.kmp.R.color.green_500,
            org.tasks.kmp.R.color.light_green_500,
            org.tasks.kmp.R.color.lime_500,
            org.tasks.kmp.R.color.yellow_500,
            org.tasks.kmp.R.color.amber_500,
            org.tasks.kmp.R.color.orange_500,
            org.tasks.kmp.R.color.deep_orange_500,
            org.tasks.kmp.R.color.brown_500,
            org.tasks.kmp.R.color.grey_500,
        )

        fun getLauncherColor(context: Context, index: Int) =
            ThemeColor(context.getColor(LAUNCHER_COLORS[index]))
    }
}
