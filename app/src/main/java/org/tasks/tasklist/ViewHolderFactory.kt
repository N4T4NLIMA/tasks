package org.tasks.tasklist

import android.app.Activity
import android.content.Context
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import org.tasks.themes.ColorProvider
import dagger.hilt.android.qualifiers.ActivityContext
import org.tasks.R
import org.tasks.dialogs.Linkify
import org.tasks.kmp.org.tasks.time.DateFormatter
import org.tasks.markdown.MarkdownProvider
import org.tasks.preferences.Preferences
import org.tasks.preferences.ResourceResolver
import org.tasks.tasklist.TaskViewHolder.ViewHolderCallbacks
import org.tasks.themes.Theme
import org.tasks.ui.ChipProvider
import javax.inject.Inject

class ViewHolderFactory @Inject constructor(
    @param:ActivityContext private val context: Context,
    private val preferences: Preferences,
    private val chipProvider: ChipProvider,
    private val colorProvider: ColorProvider,
    private val linkify: Linkify,
    private val theme: Theme,
) {
    private val metrics: DisplayMetrics = context.resources.displayMetrics
    private val style = preferences.fontSize.let { fontSize ->
        TaskRowStyle(
            titleSize = fontSize.sp,
            detailSize = max(10, fontSize - 3).sp,
            rowPadding = preferences.getInt(R.string.p_rowPadding, 16).dp,
            fullTitle = preferences.getBoolean(R.string.p_fullTaskTitle, false),
            fullDescription = preferences.getBoolean(R.string.p_show_full_description, false),
            showDescription = preferences.getBoolean(R.string.p_show_description, true),
            background = Color(ResourceResolver.getData(context, android.R.attr.colorBackground)),
            selectedColor = Color(
                ResourceResolver.getData(context, androidx.appcompat.R.attr.colorControlHighlight)
            ),
            overdueColor = Color(context.getColor(R.color.overdue)),
        )
    }
    private val markdown =
        MarkdownProvider(context, preferences).markdown(R.string.p_linkify_task_list)

    lateinit var dateFormatter: DateFormatter

    fun newHeaderViewHolder(
        callback: (Long) -> Unit,
        onReschedule: () -> Unit,
    ) =
            HeaderViewHolder(
                    context,
                    ComposeView(context),
                    theme,
                    callback,
                    onReschedule,
            )

    fun newViewHolder(callbacks: ViewHolderCallbacks) =
            TaskViewHolder(
                context as Activity,
                ComposeView(context),
                preferences,
                chipProvider,
                colorProvider,
                style,
                callbacks,
                metrics,
                linkify,
                markdown,
                theme = theme,
                dateFormatter = dateFormatter,
            )
}
