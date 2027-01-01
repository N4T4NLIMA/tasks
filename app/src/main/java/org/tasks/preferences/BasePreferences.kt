package org.tasks.preferences

import android.graphics.Color as AndroidColor
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentContainerView
import org.tasks.themes.TasksTheme
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.analytics.Firebase
import org.tasks.injection.ThemedInjectingAppCompatActivity
import timber.log.Timber
import javax.inject.Inject

private const val EXTRA_TITLE = "extra_title"

abstract class BasePreferences : ThemedInjectingAppCompatActivity() {

    @Inject lateinit var firebase: Firebase
    @Inject lateinit var tasksPreferences: TasksPreferences

    private var barTitle by mutableStateOf("")

    override fun onTitleChanged(title: CharSequence?, color: Int) {
        super.onTitleChanged(title, color)
        barTitle = title?.toString().orEmpty()
    }

    /** Top bar and, below it, the container of the settings fragments */
    @OptIn(ExperimentalMaterial3Api::class)
    private fun createContentView() = LinearLayout(this).apply {
        val surface = tasksTheme.themeBase.getSettingsSurfaceColor(this@BasePreferences)
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(surface)
        val topBar = ComposeView(context).apply {
            setContent {
                TasksTheme(
                    theme = tasksTheme.themeBase.index,
                    primary = tasksTheme.themeColor.primaryColor,
                ) {
                    TopAppBar(
                        title = { Text(barTitle) },
                        navigationIcon = {
                            IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_outline_arrow_back_24px),
                                    contentDescription = stringResource(R.string.back),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(surface)),
                    )
                }
            }
        }
        addView(topBar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(
            FragmentContainerView(context).apply { id = R.id.settings },
            LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = if (tasksTheme.themeBase.isDarkTheme(this)) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )

        title = savedInstanceState?.getCharSequence(EXTRA_TITLE) ?: getString(getRootTitle())
        setContentView(createContentView())

        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.settings, getRootPreference())
                .commit()
        }
        supportFragmentManager.addOnBackStackChangedListener {
            if (supportFragmentManager.backStackEntryCount == 0) {
                title = getString(getRootTitle())
            }
        }
        lifecycleScope.launch {
            tasksPreferences
                .flow(TasksPreferences.needsCloudOnboarding, false)
                .filter { it }
                .first()
            Timber.d("CloudOnboarding: needsCloudOnboarding=true, finishing ${this@BasePreferences::class.simpleName}")
            finish()
        }
    }

    abstract fun getRootTitle(): Int

    abstract fun getRootPreference(): Fragment

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putCharSequence(EXTRA_TITLE, title)
    }

    fun startPreference(
            fragment: Fragment,
            title: CharSequence
    ): Boolean {
        firebase.logEvent(
            R.string.event_settings_navigation,
            R.string.param_screen to title.toString()
        )
        supportFragmentManager.beginTransaction()
                .replace(R.id.settings, fragment)
                .addToBackStack(null)
                .commit()
        this.title = title
        return true
    }
}
