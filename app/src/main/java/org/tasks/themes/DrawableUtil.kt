package org.tasks.themes

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.widget.TextView
import androidx.annotation.DrawableRes

object DrawableUtil {
    @JvmStatic
    fun getWrapped(context: Context, @DrawableRes resId: Int): Drawable =
        context.getDrawable(resId)!!.mutate()

    fun setLeftDrawable(context: Context, tv: TextView, @DrawableRes resId: Int) {
        tv.setCompoundDrawablesRelativeWithIntrinsicBounds(getWrapped(context, resId), null, null, null)
    }

    fun getLeftDrawable(tv: TextView): Drawable? = tv.compoundDrawablesRelative[0]

    @JvmStatic
    fun setTint(drawable: Drawable?, tint: Int) {
        val target = if (drawable is LayerDrawable) drawable.getDrawable(0) else drawable
        target?.setTint(tint)
    }
}
