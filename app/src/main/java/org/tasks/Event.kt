package org.tasks

class Event<T>(private val value: T) {
    private var handled = false

    val ifUnhandled: T?
        get() =
            if (handled) {
                null
            } else {
                handled = true
                value
            }
}
