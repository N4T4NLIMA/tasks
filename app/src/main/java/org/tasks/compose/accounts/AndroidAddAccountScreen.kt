package org.tasks.compose.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import org.tasks.PlatformConfiguration
import org.tasks.themes.TasksSettingsTheme

@Composable
fun AddAccountScreenWrapper(
    configuration: PlatformConfiguration,
    onBack: () -> Unit,
    signIn: (Platform) -> Unit,
) {
    BackHandler(onBack = onBack)
    AddAccountScreen(
        configuration = configuration,
        onBack = onBack,
        signIn = signIn,
    )
}

@PreviewLightDark
@PreviewScreenSizes
@PreviewFontScale
@Composable
fun AddAccountPreview() {
    TasksSettingsTheme {
        AddAccountScreen(
            configuration = PlatformConfiguration(
                supportsTasksOrg = false,
                supportsCaldav = true,
                supportsGoogleTasks = true,
            ),
            onBack = {},
            signIn = {},
        )
    }
}
