package org.tasks.locale.bundle

import android.os.Bundle
import org.tasks.BuildConfig

class TaskCreationBundle(bundle: Bundle? = null) {
    private val bundle = bundle ?: Bundle()

    var title: String?
        get() = bundle.getString(EXTRA_TITLE)
        set(value) = bundle.putString(EXTRA_TITLE, value)

    var dueDate: String?
        get() = bundle.getString(EXTRA_DUE_DATE)
        set(value) = bundle.putString(EXTRA_DUE_DATE, value)

    var dueTime: String?
        get() = bundle.getString(EXTRA_DUE_TIME)
        set(value) = bundle.putString(EXTRA_DUE_TIME, value)

    var priority: String?
        get() = bundle.getString(EXTRA_PRIORITY)
        set(value) = bundle.putString(EXTRA_PRIORITY, value)

    var description: String?
        get() = bundle.getString(EXTRA_DESCRIPTION)
        set(value) = bundle.putString(EXTRA_DESCRIPTION, value)

    fun build(): Bundle = bundle.apply { putInt(EXTRA_VERSION_CODE, BuildConfig.VERSION_CODE) }

    override fun toString() = "TaskCreationBundle(bundle=$bundle)"

    companion object {
        const val EXTRA_BUNDLE = "org.tasks.locale.create"
        const val EXTRA_TITLE = "org.tasks.locale.create.STRING_TITLE"
        const val EXTRA_DUE_DATE = "org.tasks.locale.create.STRING_DUE_DATE"
        const val EXTRA_DUE_TIME = "org.tasks.locale.create.STRING_DUE_TIME"
        const val EXTRA_PRIORITY = "org.tasks.locale.create.STRING_PRIORITY"
        const val EXTRA_DESCRIPTION = "org.tasks.locale.create.STRING_DESCRIPTION"
        private const val EXTRA_VERSION_CODE = "org.tasks.locale.create.INT_VERSION_CODE"

        fun isBundleValid(bundle: Bundle) = bundle.getInt(EXTRA_VERSION_CODE, -1) != -1
    }
}
