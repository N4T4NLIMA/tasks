 package org.tasks.compose.accounts

import org.tasks.PlatformConfiguration
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import com.todoroo.astrid.gtasks.auth.GtasksLoginActivity
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.analytics.Firebase
import org.tasks.caldav.CaldavSignInActivity
import org.tasks.themes.TasksSettingsTheme
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class AddAccountActivity : ComponentActivity() {
    @Inject lateinit var theme: Theme
    @Inject lateinit var firebase: Firebase
    @Inject lateinit var configuration: PlatformConfiguration

    private val viewModel: AddAccountViewModel by viewModels()

    private val syncLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            result.data
                ?.getStringExtra(GtasksLoginActivity.EXTRA_ERROR)
                ?.let { /* ignore error, user can try again */ }
        }
    }

    private fun doSignIn(platform: Platform) {
        when (platform) {
            Platform.GOOGLE_TASKS ->
                syncLauncher.launch(Intent(this, GtasksLoginActivity::class.java))
            Platform.CALDAV ->
                syncLauncher.launch(Intent(this, CaldavSignInActivity::class.java))
            else -> throw IllegalArgumentException()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LaunchedEffect(Unit) {
                viewModel.accountAdded.collect {
                    setResult(Activity.RESULT_OK)
                    finish()
                }
            }
            TasksSettingsTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                AddAccountScreenWrapper(
                    configuration = configuration,
                    onBack = { finish() },
                    signIn = { platform ->
                        firebase.logEvent(
                            R.string.event_add_account,
                            R.string.param_source to "settings",
                            R.string.param_selection to platform
                        )
                        doSignIn(platform)
                    },
                )
            }
        }
    }
}
