package org.tasks.location

import org.tasks.dialogs.composeDialog
import org.tasks.dialogs.DialogCard
import org.tasks.dialogs.DialogAction
import android.app.Activity.RESULT_CANCELED
import android.app.Activity.RESULT_OK
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import com.todoroo.andlib.utility.AndroidUtilities.atLeastR
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import org.tasks.BuildConfig
import org.tasks.PermissionUtil.verifyPermissions
import org.tasks.R
import org.tasks.dialogs.DialogSwitchRow
import org.tasks.preferences.FragmentPermissionRequestor
import org.tasks.preferences.PermissionChecker
import org.tasks.preferences.PermissionRequestor.Companion.REQUEST_BACKGROUND_LOCATION
import org.tasks.themes.Theme
import timber.log.Timber

@AndroidEntryPoint
class LocationPermissionDialog : DialogFragment() {

    @Inject lateinit var permissionChecker: PermissionChecker
    @Inject lateinit var permissionRequestor: FragmentPermissionRequestor

    @Inject lateinit var theme: Theme

    private var hasForeground by mutableStateOf(false)
    private var hasBackground by mutableStateOf(false)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        composeDialog(theme) {
            DialogCard(
                title = stringResource(R.string.missing_permissions),
                dismiss = DialogAction(stringResource(R.string.cancel)) { dialog?.cancel() },
                neutral = DialogAction(stringResource(R.string.TLA_menu_settings)) {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        addCategory(Intent.CATEGORY_DEFAULT)
                        data = Uri.parse("package:${BuildConfig.APPLICATION_ID}")
                    })
                    dismiss()
                },
            ) {
                Content()
            }
        }

    @Composable
    private fun Content() {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.background_location_permission_required),
                style = MaterialTheme.typography.bodyMedium,
            )
            // before Android 11 both permissions are requested together
            if (atLeastR()) {
                DialogSwitchRow(
                    label = stringResource(R.string.foreground_location),
                    checked = hasForeground,
                    onCheckedChange = {
                        if (it) permissionRequestor.requestForegroundLocation()
                    },
                )
            }
            DialogSwitchRow(
                label = stringResource(R.string.background_location),
                checked = hasBackground,
                enabled = !atLeastR() || hasForeground,
                onCheckedChange = {
                    if (it) permissionRequestor.requestBackgroundLocation()
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        hasForeground = permissionChecker.canAccessForegroundLocation()
        hasBackground = permissionChecker.canAccessBackgroundLocation()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        Timber.d("onRequestPermissionResult(requestCode = $requestCode, permissions = [${permissions.joinToString()}], grantResults = [${grantResults.joinToString()}])")
        when(requestCode) {
            REQUEST_BACKGROUND_LOCATION -> {
                if (verifyPermissions(grantResults)) {
                    targetFragment?.onActivityResult(targetRequestCode, RESULT_OK, null)
                    dismiss()
                }
            }
            else -> super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        targetFragment?.onActivityResult(targetRequestCode, RESULT_CANCELED, null)
    }

    companion object {
        fun newLocationPermissionDialog(
                targetFragment: Fragment,
                rc: Int
        ): LocationPermissionDialog = LocationPermissionDialog().apply {
            setTargetFragment(targetFragment, rc)
        }
    }
}