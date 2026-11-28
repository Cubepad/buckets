package com.cubepad.buckets.ui.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.cubepad.buckets.BuildConfig
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.components.pressScale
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
fun AboutRoute(onBack: (() -> Unit)?, onOpenLicenses: () -> Unit) =
    AboutScreen(versionName = BuildConfig.VERSION_NAME, onBack = onBack, onOpenLicenses = onOpenLicenses)

private data class Link(val icon: ImageVector, val label: Int, val value: String, val uri: String)

@Composable
fun AboutScreen(versionName: String, onBack: (() -> Unit)?, onOpenLicenses: () -> Unit) {
    SettingsPage(title = stringResource(R.string.about_title), subtitle = null, onBack = onBack) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 760.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { AboutHero(versionName) }
                    Column(Modifier.weight(1f)) { AboutDetails(onOpenLicenses) }
                }
            } else {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = 560.dp)) {
                        AboutHero(versionName)
                        AboutDetails(onOpenLicenses)
                    }
                }
            }
        }
    }
}

/** Hero and details stacked, without a page around them: the About pane of the Settings list-detail layout. */
@Composable
fun AboutContent(onOpenLicenses: () -> Unit, versionName: String = BuildConfig.VERSION_NAME) {
    Column(Modifier.widthIn(max = 640.dp)) {
        AboutHero(versionName)
        AboutDetails(onOpenLicenses)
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
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(200.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to glow.copy(alpha = 0.30f),
                            0.55f to glow.copy(alpha = 0.08f),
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
                    .size(148.dp)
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
        ) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMediumEmphasized,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp).padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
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

/**
 * Developer card, the links as a row of tonal tiles, then privacy & legal (privacy policy, open-source licenses),
 * the no-affiliation disclaimer and the copyright line.
 */
@Composable
private fun AboutDetails(onOpenLicenses: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
    val email = stringResource(R.string.about_email_value)
    val year = remember { Year.now().value }
    val links = listOf(
        Link(Icons.Outlined.Public, R.string.about_website, stringResource(R.string.about_website_value), WEBSITE_URL),
        Link(Icons.Outlined.Code, R.string.about_github, stringResource(R.string.about_github_value), GITHUB_URL),
        Link(Icons.Outlined.Email, R.string.about_email, email, "mailto:$email"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DeveloperCard()
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            links.forEach { LinkTile(it, Modifier.weight(1f)) }
        }
        SectionHeader(stringResource(R.string.about_legal))
        SettingsGroup {
            GroupCard(0, 2) {
                SettingsRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = stringResource(R.string.privacy_policy),
                    summary = stringResource(R.string.privacy_policy_desc),
                    onClick = { runCatching { uriHandler.openUri(privacyPolicyUrl) } },
                )
            }
            GroupCard(1, 2) {
                SettingsRow(
                    icon = Icons.Outlined.Description,
                    title = stringResource(R.string.licenses_title),
                    summary = stringResource(R.string.licenses_desc),
                    onClick = onOpenLicenses,
                )
            }
        }
        Text(
            text = stringResource(R.string.about_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, start = 8.dp, end = 8.dp),
        )
        Text(
            text = stringResource(R.string.about_copyright, year),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeveloperCard() {
    val name = stringResource(R.string.about_developer_name)
    val monogram = remember(name) { name.split(' ').mapNotNull { it.firstOrNull() }.take(2).joinToString("") }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(60.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Cookie9Sided.toShape())
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    monogram,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.about_developer),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.about_developer_role),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One link as a tonal tile (icon over label) that squishes when pressed and opens in the browser / mail app. */
@Composable
private fun LinkTile(link: Link, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressed = 0.94f)
    val label = stringResource(link.label)
    val description = "$label, ${link.value}. ${stringResource(R.string.opens_externally)}"
    Surface(
        onClick = { runCatching { uriHandler.openUri(link.uri) } },
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = description
                role = Role.Button
            },
    ) {
        Column(
            Modifier.padding(vertical = 20.dp, horizontal = 8.dp).clearAndSetSemantics { },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(link.icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@PreviewLightDark
@Composable
private fun AboutPreview() = BucketsTheme(dynamicColor = false) { AboutScreen(versionName = "2.0.0", onBack = {}, onOpenLicenses = {}) }

@Preview(name = "Tablet", device = Devices.TABLET)
@Composable
private fun AboutTabletPreview() = BucketsTheme(dynamicColor = false) { AboutScreen(versionName = "2.0.0", onBack = {}, onOpenLicenses = {}) }
