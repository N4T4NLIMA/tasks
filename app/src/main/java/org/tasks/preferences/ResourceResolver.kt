package org.tasks.preferences

import android.content.Context
import android.util.TypedValue

object ResourceResolver {
    fun getData(context: Context, attr: Int): Int = resolve(context, attr).data

    fun getResourceId(context: Context, attr: Int): Int = resolve(context, attr).resourceId

    private fun resolve(context: Context, attr: Int) =
        TypedValue().also { context.theme.resolveAttribute(attr, it, true) }
}
