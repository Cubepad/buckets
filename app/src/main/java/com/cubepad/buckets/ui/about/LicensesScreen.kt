package com.cubepad.buckets.ui.about

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

/** A bundled font and the resource holding its license text (fonts aren't Gradle dependencies, so listed by hand). */
private data class BundledFont(val name: String, val author: String, @param:RawRes val license: Int)

private val BundledFonts = listOf(
    BundledFont("Space Grotesk", "The Space Grotesk Project Authors", R.raw.license_space_grotesk),
    BundledFont("DM Sans", "The DM Sans Project Authors", R.raw.license_dm_sans),
)

/**
 * Open-source licenses: the two bundled fonts (SIL Open Font License 1.1, full text included) and every library in
 * the release build, generated at build time by the AboutLibraries Gradle plugin (no network at runtime).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val libraries by produceLibraries(R.raw.aboutlibraries)
    var openFont by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.licenses_title), style = MaterialTheme.typography.titleLargeEmphasized) },
                navigationIcon = { TooltipIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LibrariesContainer(
            libraries = libraries,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()),
            header = {
                item(key = "fonts-header") {
                    Text(
                        stringResource(R.string.licenses_fonts),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
                BundledFonts.forEach { font ->
                    item(key = "font-${font.name}") {
                        ListItem(
                            onClick = { openFont = font.name },
                            supportingContent = { Text("${font.author} · SIL Open Font License 1.1") },
                            leadingContent = { Icon(Icons.Outlined.FontDownload, contentDescription = null) },
                            modifier = Modifier.heightIn(min = 56.dp),
                        ) { Text(font.name) }
                    }
                }
                item(key = "libraries-header") {
                    Column {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text(
                            stringResource(R.string.licenses_libraries),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
            },
        )
    }

    BundledFonts.firstOrNull { it.name == openFont }?.let { font ->
        FontLicenseDialog(font) { openFont = null }
    }
}

@Composable
private fun FontLicenseDialog(font: BundledFont, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val text = remember(font) {
        resources.openRawResource(font.license).bufferedReader().use { it.readText() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(font.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
