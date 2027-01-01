package org.tasks.preferences.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.ui.Modifier
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.PlatformConfiguration
import org.tasks.compose.settings.WorksWithScreen
import org.tasks.extensions.Context.openUri
import org.tasks.themes.Theme
import javax.inject.Inject

@AndroidEntryPoint
class WorksWith : Fragment() {

    @Inject lateinit var theme: Theme
    @Inject lateinit var configuration: PlatformConfiguration

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = content {
        SettingsTheme(theme) {
            WorksWithScreen(
                configuration = configuration,
                onLinkClick = { context?.openUri(it) },
                onMcpSettingsClick = {},
                bottomInsets = {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                },
            )
        }
    }
}
