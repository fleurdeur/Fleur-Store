package com.fleur.store.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fleur.store.data.Announcement
import com.fleur.store.data.AppSettings
import com.fleur.store.data.StoreApp
import com.fleur.store.ui.StoreViewModel
import com.fleur.store.ui.components.AppCard
import com.fleur.store.ui.components.AppRow
import com.fleur.store.ui.components.EmptyState
import com.fleur.store.ui.components.FeaturedHero
import com.fleur.store.ui.components.FleurLogo
import com.fleur.store.ui.components.SectionHeader
import com.fleur.store.ui.components.ShimmerBox
import com.fleur.store.ui.components.StatusPill
import com.fleur.store.ui.components.revealOnScroll
import com.fleur.store.ui.greeting

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: StoreViewModel,
    settings: AppSettings,
    onOpenApp: (String, String) -> Unit,
    onSearch: () -> Unit,
    onAnnouncements: () -> Unit,
    onSettings: () -> Unit,
    onDeveloper: () -> Unit,
    onUpdates: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val apps = viewModel.visibleApps(state.apps)
    val featured = apps.firstOrNull { it.media.featureUrl != null || it.screenshots.isNotEmpty() } ?: apps.firstOrNull()
    val newest = apps.sortedByDescending { it.repo.updatedAt.orEmpty() }.take(10)
    val trending = apps.sortedByDescending { it.repo.stars }.take(10)
    val downloaded = apps.sortedByDescending { it.downloadCount }.take(10)
    val languages = apps.mapNotNull { it.repo.language }.distinct().take(6)

    val compact = LocalConfiguration.current.screenWidthDp < 360
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FleurLogo(Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Fleur Store", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "made for @${settings.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onSearch) {
                Icon(Icons.Rounded.Search, contentDescription = "Search apps")
            }
            if (!compact) {
                BadgedBox(badge = { if (announcements.isNotEmpty()) Badge() }) {
                    IconButton(onClick = onAnnouncements) {
                        Icon(Icons.Rounded.Campaign, contentDescription = "Announcements")
                    }
                }
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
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
                item {
                    Column(Modifier.revealOnScroll(0).padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Today", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${apps.size} ${if (apps.size == 1) "app" else "apps"} from GitHub",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            val remaining = state.rateRemaining
                            if (remaining != null && remaining < 15) {
                                StatusPill(
                                    "$remaining left · Settings",
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onSettings),
                                )
                            }
                        }
                    }
                }

                if (state.fromCache && apps.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (state.rateLimited) {
                                    "API budget resting · showing your cached library"
                                } else {
                                    "Offline · showing your cached library"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (state.rateLimited && !(state.fromCache && apps.isNotEmpty())) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onSettings)
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "GitHub paused requests to protect your hourly limit · open Settings",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                val banner = announcements.firstOrNull()
                if (banner != null) {
                    item { AnnouncementBanner(banner, onClick = onAnnouncements, modifier = Modifier.revealOnScroll(1)) }
                }

                if (state.loading) {
                    item { ShimmerBox(Modifier.padding(20.dp).fillMaxWidth().height(320.dp)) }
                    item {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            repeat(3) { ShimmerBox(Modifier.width(150.dp).height(170.dp)) }
                        }
                    }
                    item { ShimmerBox(Modifier.padding(20.dp).fillMaxWidth().height(120.dp)) }
                } else if (state.error != null && apps.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Can't load the store",
                            body = state.error ?: "Check your connection and try again.",
                            action = {
                                TextButton(onClick = { viewModel.refresh() }) { Text("Try again") }
                            },
                        )
                    }
                } else if (featured == null) {
                    item {
                        EmptyState(
                            title = "Nothing here yet",
                            body = "No public repositories match your filters. Loosen the filters in Settings or refresh.",
                            action = { TextButton(onClick = viewModel::refresh) { Text("Refresh") } },
                        )
                    }
                } else {
                    item {
                        FeaturedHero(
                            featured,
                            onClick = { onOpenApp(featured.repo.owner, featured.repo.name) },
                            modifier = Modifier.revealOnScroll(0),
                        )
                    }
                    item { Spacer(Modifier.height(14.dp)) }

                    if (newest.isNotEmpty()) {
                        item { SectionHeader("New and updated", "Fresh commits from ${settings.username}", modifier = Modifier.revealOnScroll(1)) }
                        item { AppCarousel(newest, onOpenApp) }
                    }
                    if (trending.any { it.repo.stars > 0 }) {
                        item { SectionHeader("Trending", "Most starred in this store", modifier = Modifier.revealOnScroll(1)) }
                        item { AppCarousel(trending, onOpenApp) }
                    }
                    if (downloaded.any { it.downloadCount > 0 }) {
                        item { SectionHeader("Most downloaded", "Across every release", modifier = Modifier.revealOnScroll(1)) }
                        item { AppCarousel(downloaded, onOpenApp) }
                    }
                    if (languages.isNotEmpty()) {
                        item { SectionHeader("By language", "A quick way into the catalogue", modifier = Modifier.revealOnScroll(1)) }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(languages) { index, language ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.revealOnScroll(index).clip(RoundedCornerShape(50)).clickable(onClick = onSearch),
                                    ) {
                                        Text(
                                            language,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { SectionHeader("Recently updated", "The latest pushes", modifier = Modifier.revealOnScroll(1)) }
                    itemsIndexed(apps.sortedByDescending { it.repo.updatedAt.orEmpty() }.take(12), key = { _, app -> app.repo.id }) { index, app ->
                        AppRow(app, onClick = { onOpenApp(app.repo.owner, app.repo.name) }, modifier = Modifier.revealOnScroll(index))
                    }
                    item {
                        Row(
                            Modifier.revealOnScroll(0).fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onDeveloper)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.LocalFlorist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Meet the developer", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Every app in this store is built in the open by @${settings.username}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppCarousel(apps: List<StoreApp>, onOpenApp: (String, String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(apps, key = { _, app -> app.repo.id }) { index, app ->
            AppCard(
                app,
                onClick = { onOpenApp(app.repo.owner, app.repo.name) },
                modifier = Modifier.revealOnScroll(index),
            )
        }
    }
}

/**
 * The Home banner is a two-line preview, not a Markdown surface. Strip the
 * syntax so `**bold**` and links do not show their source characters.
 */
private fun announcementPreview(markdown: String): String = markdown
    .replace(Regex("""!\[[^\]]*]\([^)]*\)"""), "")
    .replace(Regex("""\[([^\]]+)]\([^)]*\)""")) { it.groupValues[1] }
    .replace(Regex("""<[^>]+>"""), "")
    .replace(Regex("""[#>*_`~]"""), "")
    .replace(Regex("""(?m)^\s*[-+]\s+"""), "")
    .replace(Regex("""\s+"""), " ")
    .trim()

@Composable
private fun AnnouncementBanner(announcement: Announcement, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = when (announcement.severity) {
            "critical" -> MaterialTheme.colorScheme.errorContainer
            "warning" -> MaterialTheme.colorScheme.tertiaryContainer
            "success" -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Campaign, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(announcement.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val preview = remember(announcement.body) { announcementPreview(announcement.body) }
                Text(
                    preview,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}