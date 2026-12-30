package org.tasks.notifications

internal class NotificationLimiter(private val maxSize: Int) {
    private val queue = ArrayDeque<Long>()
    private var summary = false

    @Synchronized
    fun add(id: Long): List<Long> {
        if (id == NotificationManager.SUMMARY_NOTIFICATION_ID.toLong()) {
            summary = true
        } else {
            remove(id)
            queue.add(id)
        }
        // Count the excess once: the size shrinks as entries are evicted
        val excess = queue.size + (if (summary) 1 else 0) - maxSize
        return List(excess.coerceAtLeast(0)) { queue.removeFirst() }
    }

    @Synchronized
    fun remove(ids: Iterable<Long>) = ids.forEach { remove(it) }

    @Synchronized
    fun remove(id: Long) {
        if (id == NotificationManager.SUMMARY_NOTIFICATION_ID.toLong()) {
            summary = false
        } else {
            queue.remove(id)
        }
    }
}
