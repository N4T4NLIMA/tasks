@file:Suppress("DEPRECATION")

package org.tasks.dialogs

import android.app.Activity.RESULT_OK
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import org.tasks.R
import org.tasks.data.Location
import org.tasks.data.displayName
import org.tasks.data.entity.Geofence
import org.tasks.preferences.PermissionChecker
import org.tasks.themes.Theme

@AndroidEntryPoint
class GeofenceDialog : DialogFragment() {
    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var theme: Theme
    @Inject lateinit var permissionChecker: PermissionChecker

    private var arrival by mutableStateOf(false)
    private var departure by mutableStateOf(false)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val original = requireArguments().getParcelable<Location>(EXTRA_ORIGINAL)!!
        val geofence =
            if (savedInstanceState == null) {
                original.geofence
            } else {
                savedInstanceState.getParcelable<Geofence>(EXTRA_GEOFENCE)!!
            }
        arrival = geofence.isArrival
        departure = geofence.isDeparture
        return dialogBuilder
            .newDialog(original.displayName)
            .setContent {
                DialogTheme(theme) {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                        DialogSwitchRow(
                            label = stringResource(R.string.location_remind_arrival),
                            checked = arrival,
                            onCheckedChange = { arrival = it },
                        )
                        DialogSwitchRow(
                            label = stringResource(R.string.location_remind_departure),
                            checked = departure,
                            onCheckedChange = { departure = it },
                        )
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .setOnCancelListener { sendResult() }
            .setPositiveButton(R.string.ok) { _, _ -> sendResult() }
            .create()
    }

    override fun onCancel(dialog: DialogInterface) = sendResult()

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(EXTRA_GEOFENCE, toGeofence() as Parcelable)
    }

    override fun onResume() {
        super.onResume()
        if (!permissionChecker.canAccessBackgroundLocation()) {
            dismiss()
        }
    }

    private fun toGeofence() = Geofence(
        isArrival = arrival,
        isDeparture = departure,
    )

    private fun sendResult() {
        val data = Intent().putExtra(EXTRA_GEOFENCE, toGeofence() as Parcelable)
        targetFragment?.onActivityResult(targetRequestCode, RESULT_OK, data)
        dismiss()
    }

    companion object {
        const val EXTRA_GEOFENCE = "extra_geofence"
        private const val EXTRA_ORIGINAL = "extra_original"

        fun newGeofenceDialog(location: Location?) = GeofenceDialog().apply {
            arguments = Bundle().apply { putParcelable(EXTRA_ORIGINAL, location) }
        }
    }
}
