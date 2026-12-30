package org.tasks.ui

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.todoroo.astrid.utility.Flags

class DraggableSwipeRefreshLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : SwipeRefreshLayout(context, attrs) {
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean =
        !Flags.check(Flags.TLFP_NO_INTERCEPT_TOUCH) && super.onInterceptTouchEvent(ev)
}
