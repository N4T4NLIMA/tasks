package com.todoroo.astrid.utility

object Flags {
    /** If set, indicates that TaskListFragmentPager should not intercept touch events */
    const val TLFP_NO_INTERCEPT_TOUCH = 1 shl 7

    private var state = 0

    fun set(flag: Int) {
        state = state or flag
    }

    fun clear(flag: Int) {
        state = state and flag.inv()
    }

    fun check(flag: Int) = state and flag > 0
}
