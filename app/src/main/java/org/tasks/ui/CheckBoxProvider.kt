package org.tasks.ui

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import dagger.hilt.android.qualifiers.ActivityContext
import org.tasks.R
import org.tasks.data.entity.Task
import org.tasks.themes.ColorProvider
import javax.inject.Inject

class CheckBoxProvider @Inject constructor(
    @param:ActivityContext private val context: Context,
    private val colorProvider: ColorProvider
) {
    fun getCheckBox(task: Task) =
        getDrawable(task.getCheckboxRes(isSquare(context)), task.priority)

    private fun getDrawable(@DrawableRes resId: Int, priority: Int): Drawable {
        val original = AppCompatResources.getDrawable(context, resId)
        val wrapped = original!!.mutate()
        wrapped.setTint(colorProvider.getPriorityColor(priority))
        return wrapped
    }

    companion object {
        /** Círculo é o padrão; o quadrado é escolhido em Aparência. */
        fun isSquare(context: Context) =
            context
                .getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
                .getBoolean(context.getString(R.string.p_square_checkbox), false)

        fun Task.getCheckboxRes(square: Boolean) =
            getCheckboxRes(isCompleted, isRecurring, square)

        fun getCheckboxRes(isCompleted: Boolean, isRecurring: Boolean, square: Boolean) = when {
            isCompleted && square -> R.drawable.ic_outline_check_box_24px
            isCompleted -> R.drawable.ic_checkbox_circle_checked
            isRecurring && square -> R.drawable.ic_outline_repeat_24px
            isRecurring -> R.drawable.ic_checkbox_circle_repeat
            square -> R.drawable.ic_outline_check_box_outline_blank_24px
            else -> R.drawable.ic_checkbox_circle
        }
    }
}
