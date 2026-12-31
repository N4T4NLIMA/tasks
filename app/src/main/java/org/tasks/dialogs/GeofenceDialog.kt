@file:Suppress("DEPRECATION")

package org.tasks.dialogs

import android.app.Activity
import android.app.Activity.RESULT_OK
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.view.LayoutInflater
import androidx.fragment.app.DialogFragment
import com.google.android.material.switchmaterial.SwitchMaterial
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.data.Location
import org.tasks.data.displayName
import org.tasks.data.entity.Geofence
import org.tasks.databinding.LocationDetailsBinding
import org.tasks.preferences.PermissionChecker
import javax.inject.Inject

@AndroidEntryPoint
class GeofenceDialog : DialogFragment() {
    @Inject lateinit var dialogBuilder: DialogBuilder
    @Inject lateinit var themedContext: Activity
    @Inject lateinit var permissionChecker: PermissionChecker

    private lateinit var arrivalView: SwitchMaterial
    private lateinit var departureView: SwitchMaterial

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val original = requireArguments().getParcelable<Location>(EXTRA_ORIGINAL)!!
        val geofence =
            if (savedInstanceState == null) {
                original.geofence
            } else {
                savedInstanceState.getParcelable<Geofence>(EXTRA_GEOFENCE)!!
            }
        val binding = LocationDetailsBinding.inflate(LayoutInflater.from(themedContext))
        arrivalView = binding.locationArrival
        departureView = binding.locationDeparture
        arrivalView.isChecked = geofence.isArrival
        departureView.isChecked = geofence.isDeparture
        return dialogBuilder
            .newDialog(original.displayName)
            .setView(binding.root)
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
        isArrival = arrivalView.isChecked,
        isDeparture = departureView.isChecked,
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
