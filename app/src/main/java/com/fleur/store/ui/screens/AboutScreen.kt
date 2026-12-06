package com.fleur.store.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fleur.store.BuildConfig
import com.fleur.store.ui.components.FleurIllustration
import com.fleur.store.ui.components.FleurLogo

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AboutScreen(onBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        FleurIllustration(Modifier.size(120.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Fleur Store", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "A quiet little app store for the tools @fleurdeur builds in the open. It reads public GitHub releases, verifies every APK, and stays out of your way.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            item { AboutSection("Privacy") {
                AboutParagraph("No accounts. No analytics. No advertising SDKs. Fleur Store does not run a server and does not collect telemetry.")
                AboutParagraph("The only network requests go to api.github.com, github.com, raw.githubusercontent.com and codeload.github.com to list repositories, releases, READMEs and media. GitHub can see those requests, as it would with any browser.")
                AboutParagraph("Settings, favourites, wishlist and install records are stored locally. A GitHub token, if you choose to add one, is encrypted with a non-exportable AES-GCM key in the Android Keystore and never leaves the device.")
                AboutParagraph("Clearing the library or uninstalling the app removes this local data. Installed apps stay installed.")
            } }
            item { AboutSection("Security") {
                AboutParagraph("Every APK is verified before Android is asked to install it: the SHA-256 digest published by GitHub is checked, the package name must match the repository you requested, and the signing certificate must match the previously installed copy when one exists.")
                AboutParagraph("The APK is streamed into the app cache, handed to a PackageInstaller session, and then deleted. Fleur Store requests the REQUEST_INSTALL_PACKAGES permission only for that hand-off; Android still shows its own confirmation and you can revoke permission at any time.")
                AboutParagraph("Release assets are downloaded over HTTPS. Where GitHub exposes a digest, it is enforced. Older assets without digests are still checked for a valid Android package and signer.")
                AboutParagraph("Fleur Store does not silently install anything. Updates require a tap, and background checks only notify you.")
            } }
            item { AboutSection("Open source and licences") {
                AboutParagraph("Fleur Store is open source under the Apache License 2.0. The source, issue tracker and releases live on GitHub.")
                AboutLink("github.com/fleurdeur/Fleur-Store", "https://github.com/fleurdeur/Fleur-Store", onOpenUrl)
                AboutParagraph("Built with Jetpack Compose, Material 3, Navigation Compose, Room, WorkManager, OkHttp, Coil and Kotlin Coroutines. Their licences are reproduced below.")
                AboutParagraph("Android, Google Play and the Google Play logo are trademarks of Google LLC. Apple App Store is a trademark of Apple Inc. Fleur Store is not affiliated with GitHub, Google or Apple.")
            } }
            item { AboutSection("Credits") {
                AboutParagraph("Design and code by @fleurdeur. Icons from Material Symbols. Thanks to the Kotlin and Compose communities for the libraries that make this possible.")
                AboutParagraph("The catalogue is whatever is public on GitHub. If a release is missing, the repository has not published an APK yet.")
            } }
            item {
                Row(
                    Modifier.fillMaxWidth().clickable {
                        onOpenUrl("https://github.com/fleurdeur/Fleur-Store")
                    }.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FleurLogo(Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("View source on GitHub", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) { content() }
        }
    }
}

@Composable
private fun AboutParagraph(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

@Composable
private fun AboutLink(label: String, url: String, onOpenUrl: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onOpenUrl(url) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
    }
}