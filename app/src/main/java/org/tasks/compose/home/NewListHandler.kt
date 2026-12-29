package org.tasks.compose.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity.RESULT_OK
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat.getParcelableExtra
import com.todoroo.astrid.activity.MainActivity.Companion.OPEN_FILTER
import kotlinx.coroutines.launch
import org.tasks.billing.PurchaseActivity
import org.tasks.billing.PurchaseActivity.Companion.EXTRA_NAME_YOUR_PRICE
import org.tasks.billing.PurchaseActivity.Companion.EXTRA_SOURCE
import org.tasks.caldav.BaseCaldavCalendarSettingsActivity.Companion.EXTRA_CALDAV_ACCOUNT
import org.tasks.compose.GuestCreateListDialog
import org.tasks.compose.TasksAlertDialog
import org.tasks.data.NewListAccounts
import org.tasks.data.NewListAction
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.listSettingsClass
import org.tasks.data.newListAction
import org.tasks.filters.Filter

@Composable
fun rememberNewListHandler(
    accounts: NewListAccounts,
    onResult: (Filter?) -> Unit,
): (CaldavAccount) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    val newList =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            currentOnResult(
                result.data
                    ?.takeIf { result.resultCode == RESULT_OK }
                    ?.let { getParcelableExtra(it, OPEN_FILTER, Filter::class.java) }
            )
        }
    fun launchListSettings(account: CaldavAccount) {
        newList.launch(
            Intent(context, account.listSettingsClass())
                .putExtra(EXTRA_CALDAV_ACCOUNT, account)
        )
    }
    var guestAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showGuestDialog by rememberSaveable { mutableStateOf(false) }
    val guestPurchase =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val accountId = guestAccountId
            guestAccountId = null
            if (result.resultCode != RESULT_OK || accountId == null) {
                currentOnResult(null)
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                val account = accounts
                    .takeIf { it.refreshTasksGuest() == false }
                    ?.getAccount(accountId)
                if (account == null) {
                    currentOnResult(null)
                } else {
                    launchListSettings(account)
                }
            }
        }

    if (showGuestDialog) {
        GuestCreateListDialog(
            onUpgrade = {
                showGuestDialog = false
                guestPurchase.launch(
                    Intent(context, PurchaseActivity::class.java)
                        .putExtra(EXTRA_SOURCE, "guest_create_list")
                        .putExtra(EXTRA_NAME_YOUR_PRICE, false)
                )
            },
            onLocalLists = {
                showGuestDialog = false
                guestAccountId = null
                scope.launch { launchListSettings(accounts.getOrCreateLocalAccount()) }
            },
            onDismiss = {
                showGuestDialog = false
                guestAccountId = null
                currentOnResult(null)
            },
        )
    }

    return { account ->
        scope.launch {
            when (val action = accounts.newListAction(account)) {
                is NewListAction.GuestUpgrade -> {
                    guestAccountId = action.account.id
                    showGuestDialog = true
                }
                is NewListAction.ListSettings -> launchListSettings(action.account)
            }
        }
    }
}
