package com.todoroo.astrid.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.Checkable
import androidx.appcompat.widget.AppCompatImageView

class CheckableImageView(context: Context, attrs: AttributeSet?) :
    AppCompatImageView(context, attrs), Checkable {

    private var checkedState = false

    override fun performClick(): Boolean {
        toggle()
        return super.performClick()
    }

    override fun toggle() {
        isChecked = !checkedState
    }

    override fun isChecked(): Boolean = checkedState

    override fun setChecked(checked: Boolean) {
        if (checkedState != checked) {
            checkedState = checked
            refreshDrawableState()
        }
    }

    override fun onCreateDrawableState(extraSpace: Int): IntArray {
        val drawableState = super.onCreateDrawableState(extraSpace + 1)
        if (isChecked) {
            mergeDrawableStates(drawableState, CHECKED_STATE_SET)
        }
        return drawableState
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        drawable?.let {
            it.state = drawableState
            invalidate()
        }
    }

    private companion object {
        val CHECKED_STATE_SET = intArrayOf(android.R.attr.state_checked)
    }
}
