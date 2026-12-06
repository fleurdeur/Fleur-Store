package com.fleur.store.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.fleur.store.data.AppContainer
import com.fleur.store.data.GitHubUser
import com.fleur.store.data.formatCount
import com.fleur.store.ui.StoreViewModel
import com.fleur.store.ui.components.AppRow
import com.fleur.store.ui.components.SectionHeader

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun DeveloperScreen(
    container: AppContainer,
    viewModel: StoreViewModel,
    onBack: () -> Unit,
    onOpenApp: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile by produceState<GitHubUser?>(initialValue = null) {
        value = runCatching { container.repository.profile() }.getOrNull()
    }
    val apps = viewModel.visibleApps(state.apps)
    val followers = profile?.followers ?: 0
    val totalStars = apps.sumOf { it.repo.stars }
    val totalDownloads = apps.sumOf { it.downloadCount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Developer") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { onOpenUrl("https://github.com/${profile?.login ?: "fleurdeur"}") }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open GitHub profile")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.surface,
                            ),
                        ),
                    ).padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (profile?.avatarUrl != null) {
                            AsyncImage(
                                model = profile!!.avatarUrl,
                                contentDescription = "Avatar",
                                modifier = Modifier.size(88.dp).clip(CircleShape),
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(88.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        (profile?.login ?: "F").take(1).uppercase(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                profile?.name?.takeIf { it.isNotBlank() } ?: "@${profile?.login ?: "fleurdeur"}",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                "@${profile?.login ?: "fleurdeur"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (profile?.location?.isNotBlank() == true) {
                                Text(
                                    profile!!.location,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        profile?.bio?.takeIf { it.isNotBlank() } ?: "Building small Android tools in the open.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatPill("${profile?.publicRepos ?: apps.size}", "repositories")
                        StatPill(formatCount(followers), "followers")
                        StatPill(formatCount(totalStars), "stars")
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatCard("Apps", apps.size.toString(), Modifier.weight(1f))
                    StatCard("Downloads", formatCount(totalDownloads), Modifier.weight(1f))
                    StatCard("Stars", formatCount(totalStars), Modifier.weight(1f))
                }
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("How this store works", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Fleur Store has no backend. It reads public repositories, releases and READMEs through the GitHub REST API, caches responses with ETags, and verifies every APK locally. Nothing is curated by an algorithm.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            if (apps.isNotEmpty()) {
                item { SectionHeader("Published apps", "${apps.size} public repositories") }
                items(apps.sortedByDescending { it.repo.stars }, key = { it.repo.id }) { app ->
                    AppRow(app, onClick = { onOpenApp(app.repo.owner, app.repo.name) })
                }
            } else if (state.loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(value: String, label: String) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}