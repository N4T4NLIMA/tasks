/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.andlib.utility

import android.os.Build
import android.os.Build.VERSION_CODES
import android.os.Looper
import android.util.DisplayMetrics
import org.tasks.BuildConfig

/**
 * Android Utility Classes
 *
 * @author Tim Su <tim></tim>@todoroo.com>
 */
object AndroidUtilities {
    // --- utility methods
    fun convertDpToPixels(displayMetrics: DisplayMetrics, dp: Int): Int {
        // developer.android.com/guide/practices/screens_support.html#dips-pels
        return (dp * displayMetrics.density + 0.5f).toInt()
    }

    fun preS(): Boolean {
        return !atLeastS()
    }

    fun preUpsideDownCake(): Boolean {
        return Build.VERSION.SDK_INT <= VERSION_CODES.TIRAMISU
    }

    fun atLeastOreoMR1(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.O_MR1
    }

    fun atLeastP(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.P
    }

    @JvmStatic
    fun atLeastQ(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.Q
    }

    @JvmStatic
    fun atLeastR(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.R
    }

    @JvmStatic
    fun atLeastS(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.S
    }

    @JvmStatic
    fun atLeastTiramisu(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.TIRAMISU
    }

    fun atLeastAndroid15(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.VANILLA_ICE_CREAM
    }

    fun atLeastAndroid16(): Boolean {
        return Build.VERSION.SDK_INT >= VERSION_CODES.BAKLAVA
    }

    fun assertMainThread() {
        check(!(BuildConfig.DEBUG && !isMainThread)) { "Should be called from main thread" }
    }

    fun assertNotMainThread() {
        check(!(BuildConfig.DEBUG && isMainThread)) { "Should not be called from main thread" }
    }

    private val isMainThread: Boolean
        get() = Thread.currentThread() === Looper.getMainLooper().thread
}
