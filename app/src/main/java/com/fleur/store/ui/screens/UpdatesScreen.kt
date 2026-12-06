package com.fleur.store.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fleur.store.data.AppSettings
import com.fleur.store.data.DownloadStatus
import com.fleur.store.data.InstalledRecord
import com.fleur.store.data.StoreApp
import com.fleur.store.data.UpdateItem
import com.fleur.store.data.formatBytes
import com.fleur.store.ui.StoreViewModel
import com.fleur.store.ui.components.AppIcon
import com.fleur.store.ui.components.AppRow
import com.fleur.store.ui.components.EmptyState
import com.fleur.store.ui.components.MarkdownView
import com.fleur.store.ui.components.SectionHeader
import com.fleur.store.ui.components.revealOnScroll
import com.fleur.store.ui.relativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    viewModel: StoreViewModel,
    settings: AppSettings,
    onOpenApp: (String, String) -> Unit,
    onOpenInstallSettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val updates = remember(state.apps, library.installed, settings.showPrerelease, library.skippedVersions) {
        viewModel.updates(state.apps, library.installed, settings.showPrerelease, library.skippedVersions)
    }
    var expanded by remember { mutableStateOf<String?>(null) }
    val appByRepo = remember(state.apps) { state.apps.associateBy { it.repo.fullName } }

    fun updateAll() {
        if (updates.isEmpty()) return
        if (!viewModel.canInstall()) { onOpenInstallSettings(); return }
        updates.forEach { viewModel.installUpdate(it) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Updates", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (updates.isEmpty()) "Your apps are up to date" else "${updates.size} ${if (updates.size == 1) "app has" else "apps have"} a new version",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (updates.isNotEmpty()) {
                Button(onClick = { updateAll() }, shape = RoundedCornerShape(50)) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update all")
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                if (updates.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Everything is current",
                            body = if (library.installed.isEmpty()) {
                                "Install an app from the store and its updates will show up here."
                            } else {
                                "No newer stable releases were found for your installed apps. Pull down to check again."
                            },
                        )
                    }
                } else {
                    itemsIndexed(updates, key = { _, item -> item.app.repo.id }) { index, item ->
                        Box(Modifier.revealOnScroll(index)) {
                        UpdateCard(
                            item = item,
                            downloading = downloads[item.app.repo.fullName]?.status == DownloadStatus.Downloading,
                            progress = downloads[item.app.repo.fullName]?.progress ?: 0f,
                            expanded = expanded == item.app.repo.fullName,
                            onToggle = { expanded = if (expanded == item.app.repo.fullName) null else item.app.repo.fullName },
                            onUpdate = {
                                if (!viewModel.canInstall()) onOpenInstallSettings() else viewModel.installUpdate(item)
                            },
                            onOpen = { onOpenApp(item.app.repo.owner, item.app.repo.name) },
                            onSkip = { viewModel.skipVersion(item.app.repo.fullName, item.release.tagName) },
                            onLink = onOpenUrl,
                        )
                        }
                    }
                }
                if (library.installed.isNotEmpty()) {
                    item { SectionHeader("Installed", "${library.installed.size} ${if (library.installed.size == 1) "app" else "apps"} on this device") }
                    items(library.installed.values.sortedBy { it.repoFullName }, key = { "installed-" + it.repoFullName }) { record ->
                        InstalledRow(
                            record = record,
                            app = appByRepo[record.repoFullName],
                            hasUpdate = updates.any { it.installed.repoFullName == record.repoFullName },
                            onOpenApp = {
                                val app = appByRepo[record.repoFullName]
                                if (app != null) onOpenApp(app.repo.owner, app.repo.name)
                            },
                            onLaunch = { viewModel.openPackage(record.packageName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(
    item: UpdateItem,
    downloading: Boolean,
    progress: Float,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: () -> Unit,
    onOpen: () -> Unit,
    onSkip: () -> Unit,
    onLink: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(item.app, 54.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
                    Text(item.app.repo.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${item.installed.versionName}  →  ${item.release.tagName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Released ${relativeTime(item.release.publishedAt)}" +
                            (item.asset?.let { " · ${formatBytes(it.size)}" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (downloading) {
                    CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(34.dp), strokeWidth = 3.dp)
                } else {
                    Button(onClick = onUpdate, shape = RoundedCornerShape(50)) { Text("Update") }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onToggle) {
                    Text(if (expanded) "Hide notes" else "What's new")
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onSkip) { Text("Skip version") }
            }
            if (expanded) {
                MarkdownView(
                    markdown = item.release.body.ifBlank { "No release notes provided." },
                    onLink = onLink,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun InstalledRow(
    record: InstalledRecord,
    app: StoreApp?,
    hasUpdate: Boolean,
    onOpenApp: () -> Unit,
    onLaunch: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpenApp).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app != null) {
            AppIcon(app, 46.dp)
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(46.dp),
            ) {}
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(app?.repo?.name ?: record.repoFullName.substringAfter('/'), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "Version ${record.versionName}" + if (hasUpdate) " · update available" else "",
                style = MaterialTheme.typography.labelSmall,
                color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onLaunch) { Text("Open") }
    }
}