package com.fleur.store.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fleur.store.data.AppSettings
import com.fleur.store.data.InstalledRecord
import com.fleur.store.data.StoreApp
import com.fleur.store.data.compareVersions
import com.fleur.store.ui.StoreViewModel
import com.fleur.store.ui.components.AppIcon
import com.fleur.store.ui.components.AppRow
import com.fleur.store.ui.components.EmptyState
import com.fleur.store.ui.components.SectionHeader
import com.fleur.store.ui.components.revealOnScroll
import com.fleur.store.ui.components.StatusPill

private enum class LibraryTab(val label: String) {
    Installed("Installed"), Favorites("Favourites"), Wishlist("Wishlist"), Hidden("Hidden"),
}

@Composable
fun LibraryScreen(
    viewModel: StoreViewModel,
    settings: AppSettings,
    onOpenApp: (String, String) -> Unit,
    onSearch: () -> Unit,
    onOpenUpdates: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(LibraryTab.Installed) }
    val apps = remember(state.apps) { state.apps.associateBy { it.repo.fullName } }
    val installedRecords = library.installed.values.sortedBy { it.repoFullName }
    val favorites = library.favorites.mapNotNull { apps[it] }.sortedBy { it.repo.name.lowercase() }
    val wishlist = library.wishlist.mapNotNull { apps[it] }.sortedBy { it.repo.name.lowercase() }
    val hidden = library.hidden.mapNotNull { apps[it] }.sortedBy { it.repo.name.lowercase() }
    val recently = library.recentlyViewed.mapNotNull { apps[it] }.take(8)
    val updateCount = installedRecords.count { record ->
        val app = apps[record.repoFullName] ?: return@count false
        val latest = app.latestStable ?: app.latestAny ?: return@count false
        compareVersions(latest.tagName, record.versionName) > 0
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Library", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Your shelf, synced to this device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, contentDescription = "Search") }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            items(LibraryTab.entries) { value ->
                FilterChip(
                    selected = tab == value,
                    onClick = { tab = value },
                    label = {
                        Text(
                            when (value) {
                                LibraryTab.Installed -> "Installed ${installedRecords.size}"
                                LibraryTab.Favorites -> "Favourites ${favorites.size}"
                                LibraryTab.Wishlist -> "Wishlist ${wishlist.size}"
                                LibraryTab.Hidden -> "Hidden ${hidden.size}"
                            },
                        )
                    },
                )
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            when (tab) {
                LibraryTab.Installed -> {
                    if (installedRecords.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No apps installed",
                                body = "Apps you install through Fleur Store will appear here with their version and quick Open action.",
                            )
                        }
                    } else {
                        if (updateCount > 0) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).clickable(onClick = onOpenUpdates),
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "$updateCount ${if (updateCount == 1) "update" else "updates"} ready",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text("Review", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        itemsIndexed(installedRecords, key = { _, record -> record.repoFullName }) { index, record ->
                            val app = apps[record.repoFullName]
                            val latest = app?.latestStable ?: app?.latestAny
                            val hasUpdate = latest != null && compareVersions(latest.tagName, record.versionName) > 0
                            InstalledLibraryRow(
                                record = record,
                                app = app,
                                hasUpdate = hasUpdate,
                                onClick = {
                                    if (app != null) onOpenApp(app.repo.owner, app.repo.name)
                                },
                                onOpen = { viewModel.openPackage(record.packageName) },
                                modifier = Modifier.revealOnScroll(index),
                            )
                        }
                    }
                    if (recently.isNotEmpty()) {
                        item { SectionHeader("Recently viewed") }
                        itemsIndexed(recently, key = { _, app -> "recent-" + app.repo.id }) { index, app ->
                            AppRow(app, onClick = { onOpenApp(app.repo.owner, app.repo.name) }, modifier = Modifier.revealOnScroll(index))
                        }
                    }
                }
                LibraryTab.Favorites -> {
                    if (favorites.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No favourites yet",
                                body = "Tap the heart on an app to keep it close. Favourites stay on this device.",
                            )
                        }
                    } else {
                        itemsIndexed(favorites, key = { _, app -> app.repo.id }) { index, app ->
                            AppRow(app, onClick = { onOpenApp(app.repo.owner, app.repo.name) }, modifier = Modifier.revealOnScroll(index))
                        }
                    }
                }
                LibraryTab.Wishlist -> {
                    if (wishlist.isEmpty()) {
                        item {
                            EmptyState(
                                title = "Wishlist is empty",
                                body = "Save apps you want to try later with the bookmark button on an app page.",
                            )
                        }
                    } else {
                        itemsIndexed(wishlist, key = { _, app -> app.repo.id }) { index, app ->
                            AppRow(app, onClick = { onOpenApp(app.repo.owner, app.repo.name) }, modifier = Modifier.revealOnScroll(index))
                        }
                    }
                }
                LibraryTab.Hidden -> {
                    if (hidden.isEmpty()) {
                        item {
                            EmptyState(
                                title = "Nothing hidden",
                                body = "Apps you hide from the home page are collected here so you can bring them back.",
                            )
                        }
                    } else {
                        itemsIndexed(hidden, key = { _, app -> app.repo.id }) { index, app ->
                            AppRow(
                                app,
                                onClick = { onOpenApp(app.repo.owner, app.repo.name) },
                                modifier = Modifier.revealOnScroll(index),
                                trailing = {
                                    TextButton(onClick = { viewModel.setHidden(app.repo.fullName, false) }) { Text("Unhide") }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledLibraryRow(
    record: InstalledRecord,
    app: StoreApp?,
    hasUpdate: Boolean,
    onClick: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app != null) {
            AppIcon(app, 50.dp)
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(50.dp),
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(record.repoFullName.take(1).uppercase(), fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                app?.repo?.name ?: record.repoFullName.substringAfter('/'),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "v${record.versionName}" + if (hasUpdate) " · update available" else " · installed",
                style = MaterialTheme.typography.labelSmall,
                color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (hasUpdate) StatusPill("Update")
        Spacer(Modifier.width(6.dp))
        TextButton(onClick = onOpen) { Text("Open") }
    }
}