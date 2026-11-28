package com.cubepad.buckets.ui.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.cubepad.buckets.BuildConfig
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.settings.GroupCard
import com.cubepad.buckets.ui.settings.SectionHeader
import com.cubepad.buckets.ui.settings.SettingsGroup
import com.cubepad.buckets.ui.settings.SettingsPage
import com.cubepad.buckets.ui.settings.SettingsRow
import com.cubepad.buckets.ui.theme.BucketsTheme
import java.time.Year

private const val WEBSITE_URL = "https://davidolaniyan.com/"
private const val GITHUB_URL = "https://github.com/Cubepad/buckets"

@Composable
fun AboutRoute(onBack: (() -> Unit)?) = AboutScreen(versionName = BuildConfig.VERSION_NAME, onBack = onBack)

private data class Link(val icon: ImageVector, val label: Int, val value: String, val uri: String)

@Composable
fun AboutScreen(versionName: String, onBack: (() -> Unit)?) {
    SettingsPage(title = stringResource(R.string.about_title), subtitle = null, onBack = onBack) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 760.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.weight(1f).padding(top = 32.dp)) { AboutHero(versionName) }
                    Column(Modifier.weight(1f)) { AboutDetails() }
                }
            } else {
                Column {
                    Column(Modifier.padding(top = 8.dp)) { AboutHero(versionName) }
                    AboutDetails()
                }
            }
        }
    }
}

/** Hero and details stacked, without a page around them: the About pane of the Settings list-detail layout. */
@Composable
fun AboutContent(versionName: String = BuildConfig.VERSION_NAME) {
    Column {
        AboutHero(versionName)
        AboutDetails()
    }
}

/**
 * The logo on its own (it has a transparent background) over a soft glow in the theme's primary colour, with the
 * app name, tagline and version. The logo spins and springs in when the page opens; the text rises in after it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutHero(versionName: String) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    val glow = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(220.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to glow.copy(alpha = 0.32f),
                            0.55f to glow.copy(alpha = 0.10f),
                            1f to Color.Transparent,
                        ),
                        alpha = appear.value.coerceIn(0f, 1f),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.about_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(176.dp)
                    .graphicsLayer {
                        val p = appear.value
                        scaleX = 0.6f + 0.4f * p
                        scaleY = 0.6f + 0.4f * p
                        rotationZ = -120f * (1f - p)
                        alpha = p.coerceIn(0f, 1f)
                    },
            )
        }
        Column(
            Modifier.graphicsLayer {
                val p = appear.value.coerceIn(0f, 1f)
                alpha = p
                translationY = (1f - p) * 48f
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displayMediumEmphasized)
            Text(
                stringResource(R.string.about_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text(
                    stringResource(R.string.about_version, versionName),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun AboutDetails() {
    val uriHandler = LocalUriHandler.current
    val email = stringResource(R.string.about_email_value)
    val year = remember { Year.now().value }
    val links = listOf(
        Link(Icons.Outlined.Public, R.string.about_website, stringResource(R.string.about_website_value), WEBSITE_URL),
        Link(Icons.Outlined.Code, R.string.about_github, stringResource(R.string.about_github_value), GITHUB_URL),
        Link(Icons.Outlined.Email, R.string.about_email, email, "mailto:$email"),
    )

    SectionHeader(stringResource(R.string.about_developer))
    SettingsGroup {
        GroupCard(0, 1) {
            SettingsRow(
                icon = Icons.Outlined.Person,
                title = stringResource(R.string.about_developer_name),
                summary = stringResource(R.string.about_developer_role),
            )
        }
    }

    SectionHeader(stringResource(R.string.about_links))
    SettingsGroup {
        links.forEachIndexed { index, link ->
            GroupCard(index, links.size) {
                SettingsRow(
                    icon = link.icon,
                    title = stringResource(link.label),
                    summary = link.value,
                    onClick = { runCatching { uriHandler.openUri(link.uri) } },
                    trailing = {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.opens_externally),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
        }
    }

    Text(
        text = stringResource(R.string.about_copyright, year),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
    )
}

@PreviewLightDark
@Composable
private fun AboutPreview() = BucketsTheme(dynamicColor = false) { AboutScreen(versionName = "2.0.0", onBack = {}) }

@Preview(name = "Tablet", device = Devices.TABLET)
@Composable
private fun AboutTabletPreview() = BucketsTheme(dynamicColor = false) { AboutScreen(versionName = "2.0.0", onBack = {}) }
