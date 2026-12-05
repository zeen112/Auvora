@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.android.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.auvora.android.R
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.onboarding_continue_without_sign_in
import com.auvora.shared.generated.resources.onboarding_first_run_description
import com.auvora.shared.generated.resources.onboarding_first_run_sign_in_later
import com.auvora.shared.generated.resources.onboarding_sign_in_with_google
import com.auvora.shared.generated.resources.side_menu_welcome
import com.auvora.shared.ui.theme.AuvoraDesign
import org.jetbrains.compose.resources.stringResource

/**
 * The first screen after a fresh install: one screen, two choices.
 *
 * Sign in with Google opens the existing YouTube Music sign-in flow; continuing
 * without signing in goes straight to Home. Either choice marks first-run as
 * complete, so this screen is shown only once. Crash reporting is not asked
 * here; it stays opt-in from Settings.
 *
 * Ronde 4 (gaya Auvalys): susunannya mengikuti layar signup — logo,
 * headline besar, tombol utama aksen pil "Masuk dengan Google" dengan
 * logo G, tombol kaca gelap "Lanjutkan tanpa login", catatan kaki.
 * Latarnya gradasi violet gelap yang tenang di atas tinta nyaris hitam
 * (hanya di tema gelap, supaya teks tetap terbaca di tema terang).
 * Dua pilihan tetap sama — hanya tampilannya mengikuti gaya Auvalys.
 */
@Composable
internal fun OnboardingScreen(onComplete: (OnboardingDestination) -> Unit) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(
            modifier =
                Modifier.fillMaxSize().then(
                    if (isDark) Modifier.background(AuvoraDesign.backgroundBrush()) else Modifier,
                ),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Auvora wave "A": white glyph on dark surfaces, black glyph on light ones.
                val iconRes =
                    if (isDark) {
                        R.drawable.ic_launcher_foreground
                    } else {
                        R.drawable.ic_launcher_monochrome
                    }
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                )
                Text(
                    text = stringResource(Res.string.side_menu_welcome),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 24.dp),
                )
                Text(
                    text = stringResource(Res.string.onboarding_first_run_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Spacer(Modifier.height(48.dp))
                Button(
                    onClick = { onComplete(OnboardingDestination.LOGIN) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shapes = ButtonDefaults.shapes(),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = AuvoraDesign.Accent,
                            contentColor = AuvoraDesign.Ink,
                        ),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_google_g),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        stringResource(Res.string.onboarding_sign_in_with_google),
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                OutlinedButton(
                    onClick = { onComplete(OnboardingDestination.HOME) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 12.dp),
                    shapes = ButtonDefaults.shapes(),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    border =
                        BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                        ),
                ) {
                    Text(stringResource(Res.string.onboarding_continue_without_sign_in))
                }
                Text(
                    text = stringResource(Res.string.onboarding_first_run_sign_in_later),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
