package org.tasks.compose.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity.RESULT_OK
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat.getParcelableExtra
import com.todoroo.astrid.activity.MainActivity.Companion.OPEN_FILTER
import org.tasks.caldav.BaseCaldavCalendarSettingsActivity.Companion.EXTRA_CALDAV_ACCOUNT
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.listSettingsClass
import org.tasks.filters.Filter

@Composable
fun rememberNewListHandler(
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
    return { account ->
        newList.launch(
            Intent(context, account.listSettingsClass())
                .putExtra(EXTRA_CALDAV_ACCOUNT, account)
        )
    }
}
