/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.about
import com.auvora.shared.generated.resources.brand_github
import com.auvora.shared.generated.resources.credits_license_desc
import com.auvora.shared.generated.resources.credits_license_name
import com.auvora.shared.ui.components.PlayerMenuAction
import com.auvora.shared.ui.components.PlayerMenuPrimaryActions
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.icons.AuvoraIconsBrand
import org.jetbrains.compose.resources.stringResource as sharedStringResource

@Composable
fun rememberAboutScreenText(): AboutScreenText =
    AboutScreenText(
        title = sharedStringResource(Res.string.about),
        github = sharedStringResource(Res.string.brand_github),
        license = sharedStringResource(Res.string.credits_license_name),
        licenseDescription = sharedStringResource(Res.string.credits_license_desc),
    )

enum class AboutCommunityLinkKind {
    REPOSITORY,
    LICENSE,
}

data class AboutCommunityLink(
    val kind: AboutCommunityLinkKind,
    val url: String,
)

val aboutCommunityLinks: List<AboutCommunityLink> =
    listOf(
        AboutCommunityLink(AboutCommunityLinkKind.REPOSITORY, "https://github.com/zeen112/Auvora"),
    )

val aboutLicenseLink: AboutCommunityLink =
    AboutCommunityLink(AboutCommunityLinkKind.LICENSE, "https://github.com/zeen112/Auvora/blob/main/LICENSE")

data class AboutScreenText(
    val title: String,
    val github: String,
    val license: String,
    val licenseDescription: String,
) {
    fun communityLabel(kind: AboutCommunityLinkKind): String =
        when (kind) {
            AboutCommunityLinkKind.REPOSITORY -> github
            AboutCommunityLinkKind.LICENSE -> license
        }
}

@Composable
internal fun CommunitySection(
    text: AboutScreenText,
    onOpenLink: (AboutCommunityLink) -> Unit,
) {
    PlayerMenuPrimaryActions(
        actions =
            aboutCommunityLinks.map { link ->
                PlayerMenuAction(
                    icon =
                        when (link.kind) {
                            AboutCommunityLinkKind.REPOSITORY -> AuvoraIconsBrand.Github
                            AboutCommunityLinkKind.LICENSE -> AuvoraIcons.Outlined.Info
                        },
                    title = text.communityLabel(link.kind),
                    onClick = { onOpenLink(link) },
                )
            },
    )
}
