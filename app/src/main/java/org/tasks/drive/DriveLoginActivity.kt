package org.tasks.drive

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.api.services.drive.DriveScopes
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.gtasks.GoogleAccountPicker
import org.tasks.dialogs.showProgress
import org.tasks.gtasks.accountErrorMessage
import org.tasks.preferences.Preferences
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class DriveLoginActivity : AppCompatActivity() {
    @Inject lateinit var theme: Theme
    @Inject lateinit var googleAccountPicker: GoogleAccountPicker
    @Inject lateinit var preferences: Preferences

    private var progressDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            try {
                val accountName = googleAccountPicker.pick(
                    loginHint = null, scope = DriveScopes.DRIVE_FILE,
                    onAccountChosen = {
                        progressDialog = showProgress(theme, getString(R.string.gtasks_GLA_authenticating))
                    },
                )
                preferences.setString(R.string.p_google_drive_backup_account, accountName)
                preferences.setBoolean(R.string.p_google_drive_backup, true)
                setResult(RESULT_OK)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                preferences.setBoolean(R.string.p_google_drive_backup, false)
                setResult(RESULT_CANCELED, Intent().putExtra(EXTRA_ERROR, accountErrorMessage(e)))
            } finally {
                progressDialog?.dismiss()
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_ERROR = "extra_error"
    }
}
