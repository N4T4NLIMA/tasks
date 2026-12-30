package org.tasks.auth

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tasks.analytics.Analytics
import org.tasks.analytics.AnalyticsEvents
import org.tasks.analytics.Constants
import org.tasks.data.dao.CaldavDao
import org.tasks.data.entity.CaldavAccount
import org.tasks.gtasks.GoogleAccountManager
import org.tasks.gtasks.GoogleAccountPicker
import org.tasks.ui.DisplayableException
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.cannot_access_account

fun interface PlatformSignIn {
    suspend fun signIn(loginHint: String?, onAuthorized: () -> Unit)
}

class DeviceGoogleTasksSignIn(
    private val googleAccountPicker: GoogleAccountPicker,
    private val caldavDao: CaldavDao,
    private val analytics: Analytics,
    private val authorizedOnAccountChosen: Boolean = false,
) : PlatformSignIn {

    override suspend fun signIn(loginHint: String?, onAuthorized: () -> Unit) {
        val accountName = if (authorizedOnAccountChosen) {
            googleAccountPicker.pick(loginHint, onAccountChosen = onAuthorized)
        } else {
            googleAccountPicker.pick(loginHint).also { onAuthorized() }
        }
        withContext(NonCancellable) {
            setupGoogleTasksAccount(accountName, caldavDao, analytics)
        }
    }
}

class CannotAccessAccountSignIn(private val delegate: PlatformSignIn) : PlatformSignIn {
    override suspend fun signIn(loginHint: String?, onAuthorized: () -> Unit) {
        try {
            delegate.signIn(loginHint, onAuthorized)
        } catch (e: GoogleAccountManager.AccountNotFoundException) {
            throw DisplayableException(Res.string.cannot_access_account)
        }
    }
}

private val setupLock = Mutex()

private suspend fun setupGoogleTasksAccount(
    accountName: String,
    caldavDao: CaldavDao,
    analytics: Analytics,
) {
    val added = setupLock.withLock {
        val existing = caldavDao.getAccounts(listOf(CaldavAccount.TYPE_GOOGLE_TASKS))
            .find { it.username.equals(accountName, ignoreCase = true) }
        if (existing != null) {
            caldavDao.update(existing.copy(error = ""))
            caldavDao.resetLastSync(existing.uuid ?: accountName)
            false
        } else {
            caldavDao.insert(
                CaldavAccount(
                    accountType = CaldavAccount.TYPE_GOOGLE_TASKS,
                    uuid = accountName,
                    name = accountName,
                    username = accountName,
                )
            )
            true
        }
    }
    if (added) {
        analytics.logEvent(
            AnalyticsEvents.SYNC_ADD_ACCOUNT,
            AnalyticsEvents.PARAM_TYPE to Constants.SYNC_TYPE_GOOGLE_TASKS,
        )
    }
}
