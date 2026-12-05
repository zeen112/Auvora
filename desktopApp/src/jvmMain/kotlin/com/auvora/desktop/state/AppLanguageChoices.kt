package com.auvora.desktop.state

import androidx.compose.runtime.Composable
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.app_language_system
import com.auvora.shared.ui.settings.SettingsChoice
import org.jetbrains.compose.resources.stringResource

@Composable
fun appLanguageChoices(): List<SettingsChoice> =
    DesktopLocaleManager.languages().map { language ->
        SettingsChoice(
            language.tag,
            when {
                language.isSystem -> stringResource(Res.string.app_language_system)
                else -> requireNotNull(language.displayName)
            },
        )
    }
