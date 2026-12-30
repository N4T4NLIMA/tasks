package org.tasks.billing

import org.tasks.data.dao.CaldavDao
import org.tasks.data.entity.CaldavAccount.Companion.TYPE_CALDAV
import org.tasks.data.entity.CaldavAccount.Companion.TYPE_TASKS
import org.tasks.data.isTasksSubscription
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Inventory @Inject constructor(
    private val caldavDao: CaldavDao,
) : PurchaseState {
    override var hasTasksAccount = false
        private set

    override val hasTasksSubscription: Boolean
        get() = hasTasksAccount

    override val hasPro = true

    suspend fun updateTasksAccount() {
        hasTasksAccount = caldavDao.getAccounts(TYPE_TASKS, TYPE_CALDAV).any {
            it.isTasksSubscription()
        }
    }
}
