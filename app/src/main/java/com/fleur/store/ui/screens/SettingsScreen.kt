package com.fleur.store.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fleur.store.BuildConfig
import com.fleur.store.data.AppContainer
import com.fleur.store.data.AppSettings
import com.fleur.store.data.formatBytes
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onRescheduleUpdates: () -> Unit,
) {
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var hasToken by remember { mutableStateOf(container.tokens.hasToken()) }
    var tokenStored by remember { mutableStateOf(container.tokens.hasStoredToken()) }
    var rateStatus by remember { mutableStateOf<com.fleur.store.data.RateSnapshot?>(null) }
    var tokenRejected by remember { mutableStateOf(false) }
    var throttled by remember { mutableStateOf(false) }
    var secondary by remember { mutableStateOf(false) }
    var showTokenDialog by remember { mutableStateOf(false) }
    var tokenDraft by remember { mutableStateOf("") }
    var usernameDraft by remember { mutableStateOf(settings.username) }
    var showResetDialog by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cacheBytes = runCatching { container.repository.cacheSizeBytes() }.getOrDefault(0L)
        rateStatus = runCatching { container.repository.rateStatus(force = true) }.getOrNull()
        tokenRejected = container.repository.isTokenRejected()
        throttled = container.repository.isThrottled()
    }

    fun refreshRateStatus() {
        scope.launch {
            rateStatus = runCatching { container.repository.rateStatus(force = true) }.getOrNull()
            tokenRejected = container.repository.isTokenRejected()
            throttled = container.repository.isThrottled()
            secondary = container.repository.isSecondaryLimited()
        }
    }

    val tokenSubtitle = when {
        tokenStored && !hasToken -> "Saved token can't be read · tap to re-enter"
        tokenRejected -> "Token rejected by GitHub · using anonymous access"
        !hasToken -> "Recommended · 5,000 calls/hour, encrypted"
        throttled || secondary -> "Connected · briefly slowing down burst requests"
        rateStatus == null -> "Connected · checking the live budget…"
        rateStatus!!.limit > 60 -> "Connected · " + com.fleur.store.data.formatCount(rateStatus!!.remaining) +
            " of " + com.fleur.store.data.formatCount(rateStatus!!.limit) + " calls left"
        else -> "Connected · " + rateStatus!!.remaining + " anonymous calls left"
    }

    fun update(transform: (AppSettings) -> AppSettings) = container.settings.update(transform)

    fun openUrl(url: String) = onOpenUrl(url)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
                SettingsGroup(title = "Your store") {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("GitHub username", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Fleur Store lists public repositories and releases from this account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = usernameDraft,
                                onValueChange = { usernameDraft = it.trimStart('@') },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                prefix = { Text("@") },
                                shape = RoundedCornerShape(14.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    container.settings.setUsername(usernameDraft)
                                    usernameDraft = container.settings.settings.value.username
                                    scope.launch { snackbar.showSnackbar("Username updated") }
                                },
                            ) { Text("Save") }
                        }
                        if (settings.username != "fleurdeur") {
                            TextButton(onClick = {
                                container.settings.setUsername("fleurdeur")
                                usernameDraft = "fleurdeur"
                            }) { Text("Reset to @fleurdeur") }
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    ClickRow(
                        icon = Icons.Rounded.Key,
                        title = "GitHub access token",
                        subtitle = tokenSubtitle,
                        onClick = { tokenDraft = ""; showTokenDialog = true },
                    )
                }
            }

            item {
                SettingsGroup(title = "Appearance") {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Theme", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (value, label) ->
                                FilterChip(
                                    selected = settings.themeMode == value,
                                    onClick = { update { it.copy(themeMode = value) } },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    SwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = "Dynamic colour",
                        subtitle = "Use the wallpaper palette on Android 12+",
                        checked = settings.dynamicColor,
                        onCheckedChange = { value -> update { it.copy(dynamicColor = value) } },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Pure black",
                        subtitle = "True black surfaces in dark theme",
                        checked = settings.amoled,
                        onCheckedChange = { value -> update { it.copy(amoled = value) } },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.Animation,
                        title = "Motion and tilt",
                        subtitle = "Scroll reveals, floating icons and page transitions",
                        checked = settings.animations,
                        onCheckedChange = { value -> update { it.copy(animations = value) } },
                    )
                }
            }

            item {
                SettingsGroup(title = "Catalogue") {
                    SwitchRow(
                        icon = Icons.Rounded.Storefront,
                        title = "Show forks",
                        subtitle = "Include repositories that are forks",
                        checked = settings.showForks,
                        onCheckedChange = { value -> update { it.copy(showForks = value) } },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.Storefront,
                        title = "Show archived",
                        subtitle = "Include archived repositories",
                        checked = settings.showArchived,
                        onCheckedChange = { value -> update { it.copy(showArchived = value) } },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.Storefront,
                        title = "Show apps without releases",
                        subtitle = "Repositories with no installable APK",
                        checked = settings.showNoRelease,
                        onCheckedChange = { value -> update { it.copy(showNoRelease = value) } },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Include pre-releases",
                        subtitle = "Allow beta builds in the install picker",
                        checked = settings.showPrerelease,
                        onCheckedChange = { value -> update { it.copy(showPrerelease = value) } },
                    )
                }
            }

            item {
                SettingsGroup(title = "Downloads") {
                    SwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = "Wi-Fi only",
                        subtitle = "Hold APK downloads until Wi-Fi is available",
                        checked = settings.wifiOnly,
                        onCheckedChange = { value -> update { it.copy(wifiOnly = value) } },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Background update checks",
                        subtitle = "Check installed apps for new releases",
                        checked = settings.autoUpdate,
                        onCheckedChange = { value ->
                            update { it.copy(autoUpdate = value) }
                            onRescheduleUpdates()
                        },
                    )
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Check every", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(3, 6, 12, 24).forEach { hours ->
                                FilterChip(
                                    selected = settings.updateHours == hours,
                                    onClick = {
                                        update { it.copy(updateHours = hours) }
                                        onRescheduleUpdates()
                                    },
                                    label = { Text("${hours}h") },
                                )
                            }
                        }
                    }
                    ClickRow(
                        icon = Icons.Rounded.Security,
                        title = "Allow app installs",
                        subtitle = if (container.installer.canInstall()) "Allowed on this device" else "Required before Fleur Store can hand an APK to Android",
                        onClick = {
                            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
            }

            item {
                SettingsGroup(title = "Notifications") {
                    ClickRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Notification settings",
                        subtitle = "Download progress, installed apps and update alerts",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            runCatching { context.startActivity(intent) }
                        },
                    )
                    ClickRow(
                        icon = Icons.Rounded.Info,
                        title = "Announcements",
                        subtitle = "News from the store maintainer",
                        onClick = onOpenAnnouncements,
                    )
                }
            }

            item {
                SettingsGroup(title = "Storage") {
                    ClickRow(
                        icon = Icons.Rounded.Storage,
                        title = "Cached GitHub data",
                        subtitle = when {
                            clearing -> "Clearing…"
                            cacheBytes == null -> "Calculating…"
                            else -> formatBytes(cacheBytes ?: 0L) + " · tap to clear"
                        },
                        onClick = {
                            if (clearing) return@ClickRow
                            clearing = true
                            scope.launch {
                                runCatching { container.repository.clearCache() }
                                cacheBytes = runCatching { container.repository.cacheSizeBytes() }.getOrDefault(0L)
                                clearing = false
                                snackbar.showSnackbar("Cache cleared")
                            }
                        },
                    )
                    ClickRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Clear search history",
                        subtitle = "Remove recent searches from this device",
                        onClick = {
                            container.library.clearSearchHistory()
                            scope.launch { snackbar.showSnackbar("Search history cleared") }
                        },
                    )
                    ClickRow(
                        icon = Icons.Rounded.Delete,
                        title = "Reset library",
                        subtitle = "Favourites, wishlist, hidden apps and install records",
                        onClick = { showResetDialog = true },
                    )
                }
            }

            item {
                SettingsGroup(title = "About") {
                    ClickRow(
                        icon = Icons.Rounded.Info,
                        title = "About Fleur Store",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} · privacy, licences and credits",
                        onClick = onOpenAbout,
                    )
                    ClickRow(
                        icon = Icons.Rounded.Code,
                        title = "Developer",
                        subtitle = "Meet @${settings.username} and browse the source",
                        onClick = onOpenDeveloper,
                    )
                    ClickRow(
                        icon = Icons.Rounded.BugReport,
                        title = "Report a bug",
                        subtitle = "Open an issue on GitHub",
                        onClick = { openUrl("https://github.com/fleurdeur/Fleur-Store/issues/new") },
                    )
                    ClickRow(
                        icon = Icons.Rounded.Language,
                        title = "Source code",
                        subtitle = "github.com/fleurdeur/Fleur-Store",
                        onClick = { openUrl("https://github.com/fleurdeur/Fleur-Store") },
                    )
                }
            }

            item {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(
                        "Fleur Store is a personal, open-source app store for Android. No ads, no trackers, no account required. APKs are delivered by GitHub and verified on-device before installation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showResetDialog = true }) { Text("Reset all local data") }
                }
            }
        }
    }

    if (showTokenDialog) {
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text("GitHub access token") },
            text = {
                Column {
                    Text(
                        "A fine-grained token with public read access is enough. It lifts the GitHub API budget from 60 to 5,000 calls per hour and enables starring. It is encrypted with a key that never leaves the Android Keystore. Fleur Store also caches aggressively and pauses before the anonymous budget runs out, so browsing stays available without a token.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tokenDraft,
                        onValueChange = { tokenDraft = it },
                        label = { Text("ghp_…") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    if (hasToken) {
                        TextButton(onClick = {
                            container.tokens.clear()
                            hasToken = false
                            tokenStored = false
                            showTokenDialog = false
                            refreshRateStatus()
                            scope.launch { snackbar.showSnackbar("Token removed") }
                        }) { Text("Remove saved token") }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = tokenDraft.isNotBlank(),
                    onClick = {
                        runCatching { container.tokens.save(tokenDraft.trim()) }
                            .onSuccess {
                                hasToken = true
                                tokenStored = true
                                showTokenDialog = false
                                tokenDraft = ""
                                refreshRateStatus()
                                scope.launch { snackbar.showSnackbar("Token saved · checking GitHub") }
                            }
                            .onFailure { error ->
                                scope.launch { snackbar.showSnackbar(error.message ?: "Could not save token") }
                            }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTokenDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset local data?") },
            text = {
                Text(
                    "This removes favourites, wishlist, hidden apps, search history, install records and any saved token. Installed apps and cached GitHub responses stay untouched.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    container.library.reset()
                    container.tokens.clear()
                    hasToken = false
                    showResetDialog = false
                    scope.launch { snackbar.showSnackbar("Local library reset") }
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 24.dp, bottom = 6.dp),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    }
}