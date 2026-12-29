package org.tasks.preferences.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.fragment.compose.content
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.resources.getString
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.tasks_org
import org.tasks.compose.accounts.AddAccountActivity
import org.tasks.compose.settings.AndroidMainSettingsScreen
import org.tasks.compose.settings.SettingsDestination
import org.tasks.data.entity.CaldavAccount
import android.view.View
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.MainPreferences
import org.tasks.preferences.MainSettingsViewModel
import org.tasks.preferences.Preferences
import org.tasks.preferences.PreferencesViewModel
import org.tasks.preferences.ProCardViewModel
import org.tasks.preferences.fragments.GoogleTasksAccount.Companion.newGoogleTasksAccountPreference
import org.tasks.preferences.fragments.CaldavAccountFragment.Companion.newCaldavAccountFragment
import org.tasks.preferences.fragments.LocalAccount.Companion.newLocalAccountPreference
import org.tasks.preferences.fragments.TasksAccount.Companion.newTasksAccountPreference
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class MainSettingsComposeFragment : Fragment() {

    @Inject lateinit var theme: Theme
    @Inject lateinit var preferences: Preferences

    private val viewModel: MainSettingsViewModel by viewModels()
    private val proCardViewModel: ProCardViewModel by viewModels()
    private val preferencesViewModel: PreferencesViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = content {
        SettingsTheme(theme) {
            val filteredAccounts = proCardViewModel.filteredAccounts.collectAsStateWithLifecycle().value
            val environmentLabel = proCardViewModel.environmentLabel.collectAsStateWithLifecycle().value

            // Calculate backup warning from activity's PreferencesViewModel
            val showBackupWarning = preferences.showBackupWarnings() &&
                    (preferencesViewModel.usingPrivateStorage ||
                            preferencesViewModel.staleLocalBackup ||
                            preferencesViewModel.staleRemoteBackup)

            AndroidMainSettingsScreen(
                accounts = filteredAccounts,
                environmentLabel = environmentLabel,
                showBackupWarning = showBackupWarning,
                showWidgets = viewModel.supportsWidgets,
                onAccountClick = { account -> handleAccountClick(account) },
                onAddAccountClick = { addAccount() },
                onSettingsClick = { destination -> navigateToSettings(destination) },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        preferencesViewModel.updateBackups()
        val surfaceColor = theme.themeBase.getSettingsSurfaceColor(requireActivity())
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(surfaceColor)
            (toolbar.parent as? View)?.setBackgroundColor(surfaceColor)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        val defaultColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.content_background)
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(defaultColor)
            (toolbar.parent as? View)?.setBackgroundColor(defaultColor)
        }
    }

    private fun handleAccountClick(account: CaldavAccount) {
        val activity = activity as? MainPreferences ?: return
        when {
            account.isTasksOrg -> {
                viewLifecycleOwner.lifecycleScope.launch {
                    activity.startPreference(
                        newTasksAccountPreference(account),
                        getString(Res.string.tasks_org)
                    )
                }
            }
            account.isGoogleTasks -> {
                activity.startPreference(
                    newGoogleTasksAccountPreference(account),
                    getString(R.string.gtasks_GPr_header)
                )
            }
            account.isLocalList -> {
                activity.startPreference(
                    newLocalAccountPreference(account),
                    getString(R.string.local_lists)
                )
            }
            account.isCaldavAccount -> {
                activity.startPreference(
                    newCaldavAccountFragment(account),
                    getString(R.string.caldav)
                )
            }
            else -> {}
        }
    }

    private fun addAccount() {
        startActivityForResult(
            Intent(requireContext(), AddAccountActivity::class.java),
            REQUEST_ADD_ACCOUNT
        )
    }

    private fun navigateToSettings(destination: SettingsDestination) {
        val activity = activity as? MainPreferences ?: return
        val fragment: Fragment = when (destination) {
            SettingsDestination.LookAndFeel -> LookAndFeel()
            SettingsDestination.Notifications -> Notifications()
            SettingsDestination.TaskDefaults -> TaskDefaults()
            SettingsDestination.TaskList -> TaskListPreferences()
            SettingsDestination.TaskEdit -> TaskEditPreferences()
            SettingsDestination.DateAndTime -> DateAndTime()
            SettingsDestination.NavigationDrawer -> NavigationDrawer()
            SettingsDestination.Backups -> Backups()
            SettingsDestination.Widgets -> Widgets()
            SettingsDestination.Advanced -> Advanced()
            SettingsDestination.WorksWith -> WorksWith()
            SettingsDestination.HelpAndFeedback -> HelpAndFeedback()
            SettingsDestination.Debug -> Debug()
            SettingsDestination.McpServer -> return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            activity.startPreference(
                fragment,
                getString(destination.titleRes)
            )
        }
    }

    companion object {
        const val REQUEST_GOOGLE_TASKS = 10014
        const val REQUEST_TASKS_ORG = 10016
        private const val REQUEST_ADD_ACCOUNT = 10017
    }
}
