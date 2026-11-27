package com.cubepad.buckets.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.cubepad.buckets.BuildConfig
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.settings.IconBadge
import com.cubepad.buckets.ui.settings.SegmentedGroup
import com.cubepad.buckets.ui.settings.SettingsScaffold
import com.cubepad.buckets.ui.theme.BucketsTheme
import java.time.Year

private const val WEBSITE_URL = "https://davidolaniyan.com/"
private const val GITHUB_URL = "https://github.com/Cubepad/buckets"

@Composable
fun AboutRoute(onBack: () -> Unit) = AboutScreen(versionName = BuildConfig.VERSION_NAME, onBack = onBack)

private data class AboutRow(val icon: ImageVector, val label: Int, val value: String, val uri: String?)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(versionName: String, onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val email = stringResource(R.string.about_email_value)
    val year = remember { Year.now().value }

    SettingsScaffold(
        title = stringResource(R.string.about_title),
        onBack = onBack,
        contentAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.about_logo),
            contentDescription = null,
            modifier = Modifier.size(160.dp).clip(MaterialShapes.Cookie12Sided.toShape()),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLargeEmphasized)
            Text(
                text = stringResource(R.string.about_version, versionName),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val rows = listOf(
            AboutRow(Icons.Outlined.Person, R.string.about_developer, stringResource(R.string.about_developer_name), null),
            AboutRow(Icons.Outlined.Public, R.string.about_website, stringResource(R.string.about_website_value), WEBSITE_URL),
            AboutRow(Icons.Outlined.Code, R.string.about_github, stringResource(R.string.about_github_value), GITHUB_URL),
            AboutRow(Icons.Outlined.Email, R.string.about_email, email, "mailto:$email"),
        )
        SegmentedGroup {
            rows.forEachIndexed { index, row ->
                val shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size)
                val leading: @Composable () -> Unit = { IconBadge(row.icon) }
                val supporting: @Composable () -> Unit = { Text(row.value) }
                val content: @Composable () -> Unit = { Text(stringResource(row.label)) }
                if (row.uri == null) {
                    SegmentedListItem(shapes = shapes, leadingContent = leading, supportingContent = supporting, content = content)
                } else {
                    SegmentedListItem(
                        onClick = { runCatching { uriHandler.openUri(row.uri) } },
                        shapes = shapes,
                        leadingContent = leading,
                        supportingContent = supporting,
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.opens_externally))
                        },
                        content = content,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.about_copyright, year),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun AboutPreview() = BucketsTheme(dynamicColor = false) { AboutScreen(versionName = "2.0.0", onBack = {}) }
