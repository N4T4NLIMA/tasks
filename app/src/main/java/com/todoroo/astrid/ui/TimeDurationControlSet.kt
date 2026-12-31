/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.ui

import android.content.Context
import android.text.format.DateUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.tasks.R

class TimeDurationControlSet(
    private val context: Context,
    view: View,
    timeButtonId: Int,
) {
    private val timeButton: TextView = view.findViewById(timeButtonId)
    var timeDurationInSeconds = 0
        private set

    init {
        (timeButton.parent as View).setOnClickListener { showDialog() }
    }

    fun setTimeDuration(timeDurationInSeconds: Int) {
        this.timeDurationInSeconds = timeDurationInSeconds
        timeButton.text = if (timeDurationInSeconds == 0) {
            context.getString(R.string.WID_dateButtonUnset)
        } else {
            DateUtils.formatElapsedTime(timeDurationInSeconds.toLong())
        }
    }

    private fun showDialog() {
        val hours = picker(max = 999, current = timeDurationInSeconds / 3600)
        val minutes = picker(max = 59, current = timeDurationInSeconds / 60 % 60).apply {
            displayedValues = Array(60) { "%02d".format(it) }
        }
        val content = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            addView(hours)
            addView(TextView(context).apply {
                text = ":"
                textSize = 32f
            })
            addView(minutes)
        }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.DLG_hour_minutes)
            .setView(content)
            .setPositiveButton(R.string.ok) { _, _ ->
                // commits values typed with the keyboard
                hours.clearFocus()
                minutes.clearFocus()
                setTimeDuration(hours.value * 3600 + minutes.value * 60)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun picker(max: Int, current: Int) = NumberPicker(context).apply {
        minValue = 0
        maxValue = max
        value = current
    }
}
