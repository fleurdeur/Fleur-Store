package com.fleur.store.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.fleur.store.data.AppSettings
import com.fleur.store.data.DownloadState
import com.fleur.store.data.DownloadStatus
import com.fleur.store.data.InstalledRecord
import com.fleur.store.data.Release
import com.fleur.store.data.ReleaseAsset
import com.fleur.store.data.StoreApp
import com.fleur.store.data.compareVersions
import com.fleur.store.data.formatBytes
import com.fleur.store.data.formatCount
import com.fleur.store.ui.DetailViewModel
import com.fleur.store.ui.abiOptions
import com.fleur.store.ui.components.AppIcon
import com.fleur.store.ui.components.DownloadStatusLine
import com.fleur.store.ui.components.EmptyState
import com.fleur.store.ui.components.InstallSplitButton
import com.fleur.store.ui.components.LanguageBadge
import com.fleur.store.ui.components.MarkdownView
import com.fleur.store.ui.components.SectionHeader
import com.fleur.store.ui.components.StatusPill
import com.fleur.store.ui.components.StarMeta
import com.fleur.store.ui.components.LocalMotionEnabled
import com.fleur.store.ui.components.revealOnScroll
import com.fleur.store.ui.formatDate
import com.fleur.store.ui.recommendedAsset
import com.fleur.store.ui.relativeTime
import com.fleur.store.ui.theme.rememberTilt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    related: List<StoreApp>,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenApp: (String, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val app = state.app
    val record: InstalledRecord? = library.installed[viewModel.fullName]
    val installed = record != null && viewModel.isInstalled(record.packageName)
    val download: DownloadState? = downloads[viewModel.fullName]
    val latest = app?.latestStable ?: app?.latestAny
    val installedVersion = record?.versionName
    val updateAvailable = installed && latest != null && compareVersions(latest.tagName, installedVersion) > 0
    val recommended = recommendedAsset(latest)
    val tilt = rememberTilt(settings.animations)
    var showOptions by remember { mutableStateOf(false) }
    var showPrereleases by remember { mutableStateOf(settings.showPrerelease) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var expandedRelease by remember { mutableStateOf<Long?>(null) }
    val compact by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380 } }
    val barColor by animateColorAsState(
        targetValue = if (compact) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(if (settings.animations) 220 else 0),
        label = "detailBar",
    )
    val isFavorite = viewModel.fullName in library.favorites
    val inWishlist = viewModel.fullName in library.wishlist

    fun performInstall() {
        val target = latest ?: return
        val asset = recommendedAsset(target) ?: return
        if (!viewModel.canInstall()) {
            onOpenInstallSettings()
            return
        }
        viewModel.install(target, asset, record?.packageName.orEmpty())
    }

    fun resumeDownload() {
        val target = latest ?: return
        val asset = target.apks.firstOrNull { it.name == download?.assetName } ?: recommendedAsset(target) ?: return
        viewModel.install(target, asset, record?.packageName.orEmpty())
    }

    fun share() {
        if (app == null) return
        val text = "${app.repo.name} — ${app.repo.tagline}\n${app.repo.htmlUrl}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${app.repo.name}"))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    if (compact && app != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app, 30.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(app.repo.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (state.starred == null) {
                                scope.launch { snackbar.showSnackbar("Add a GitHub token in Settings to star repositories.") }
                            } else {
                                viewModel.toggleStar()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (state.starred == true) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (state.starred == true) "Unstar repository" else "Star repository",
                            tint = if (state.starred == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { share() }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share app")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isFavorite) "Remove from favourites" else "Add to favourites") },
                                leadingIcon = {
                                    Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = null)
                                },
                                onClick = {
                                    viewModel.toggleFavorite()
                                    menuOpen = false
                                },
                            )
                            if (record != null) {
                                DropdownMenuItem(
                                    text = { Text("App info") },
                                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.parse("package:${record.packageName}"),
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Uninstall") },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_DELETE,
                                                    Uri.parse("package:${record.packageName}"),
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Report an issue") },
                                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    if (app != null) onOpenUrl(app.repo.htmlUrl + "/issues/new")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Hide from home") },
                                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                                onClick = { menuOpen = false; viewModel.hide(); onBack() },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor),
            )
        },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            app == null -> Column(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    title = "App unavailable",
                    body = state.error ?: "This app could not be loaded.",
                    action = { TextButton(onClick = { viewModel.load(true) }) { Text("Try again") } },
                )
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // Start below the status bar and collapsing app bar. The header
                    // still scrolls underneath the transparent bar, but its title
                    // and icon never collide with the system clock or signal icons.
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding(),
                        bottom = 36.dp + padding.calculateBottomPadding(),
                    ),
                ) {
                    item {
                        Box(Modifier.revealOnScroll(0)) {
                        DetailHeader(
                            app = app,
                            latest = latest,
                            recommended = recommended,
                            download = download,
                            installed = installed,
                            updateAvailable = updateAvailable,
                            installedVersion = installedVersion,
                            inWishlist = inWishlist,
                            tiltX = tilt.x,
                            tiltY = tilt.y,
                            animations = settings.animations,
                            onInstall = { performInstall() },
                            onOpen = { record?.let { viewModel.open(it.packageName) } },
                            onResume = { resumeDownload() },
                            onPause = { viewModel.pause() },
                            onMore = { showOptions = true },
                            onWishlist = { viewModel.toggleWishlist() },
                        )
                        }
                    }
                    if (app.screenshots.isNotEmpty()) {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.revealOnScroll(1).padding(top = 18.dp, bottom = 8.dp),
                            ) {
                                itemsIndexed(app.screenshots) { index, shot ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .width(178.dp)
                                            .height(356.dp)
                                            .clickable { viewerIndex = index },
                                    ) {
                                        AsyncImage(
                                            model = shot,
                                            contentDescription = "Screenshot ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (download != null && download.status == DownloadStatus.Failed) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.revealOnScroll(0).fillMaxWidth().padding(20.dp),
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Install did not finish", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        download.message ?: "Something went wrong.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    if (download.message?.contains("unknown apps", true) == true) {
                                        TextButton(onClick = onOpenInstallSettings) { Text("Open install settings") }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Box(Modifier.revealOnScroll(0)) {
                            WhatsNewCard(app, latest, showHistory, onOpenUrl) { showHistory = !showHistory }
                        }
                    }
                    if (showHistory) {
                        item {
                            Column(Modifier.padding(horizontal = 20.dp)) {
                                app.releases.filter { !it.draft }.forEach { release ->
                                    VersionHistoryRow(
                                        release = release,
                                        expanded = expandedRelease == release.id,
                                        baseUrl = "https://raw.githubusercontent.com/${app.repo.fullName}/${app.repo.defaultBranch}/",
                                        onToggle = { expandedRelease = if (expandedRelease == release.id) null else release.id },
                                        onLink = onOpenUrl,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.revealOnScroll(0).padding(20.dp)) {
                            Text("Information", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Column(Modifier.padding(vertical = 4.dp)) {
                                    InfoRow(Icons.Rounded.PhoneAndroid, "Size", recommended?.let { formatBytes(it.size) } ?: "—")
                                    InfoRow(Icons.Rounded.Code, "Language", app.repo.language ?: "—")
                                    InfoRow(Icons.Rounded.Security, "License", app.repo.license ?: "Not specified")
                                    InfoRow(
                                        Icons.Rounded.PhoneAndroid,
                                        "Supported ABIs",
                                        latest?.abiOptions()?.joinToString(", ") { it.first } ?: "—",
                                    )
                                    InfoRow(Icons.Rounded.CalendarMonth, "Updated", formatDate(app.repo.pushedAt ?: app.repo.updatedAt))
                                    InfoRow(Icons.Rounded.Download, "Downloads", formatCount(app.downloadCount))
                                    InfoRow(
                                        Icons.Rounded.Star,
                                        "Stars",
                                        formatCount(app.repo.stars),
                                        onClick = { onOpenUrl(app.repo.htmlUrl) },
                                    )
                                    InfoRow(
                                        Icons.Rounded.Language,
                                        "Source code",
                                        app.repo.fullName,
                                        onClick = { onOpenUrl(app.repo.htmlUrl) },
                                    )
                                    if (record != null) {
                                        InfoRow(Icons.Rounded.CheckCircle, "Installed version", record.versionName)
                                        val min = viewModel.minSdk(record.packageName)
                                        if (min != null) {
                                            InfoRow(Icons.Rounded.PhoneAndroid, "Minimum Android", "API $min")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.revealOnScroll(0).fillMaxWidth().padding(horizontal = 20.dp),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Fleur Store verifies the SHA-256 digest, package name and signing certificate before handing this APK to Android.",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    if (state.readme.isNullOrBlank()) {
                        item {
                            Column(Modifier.padding(20.dp)) {
                                Text("About this app", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    app.repo.tagline,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        item {
                            Column(Modifier.revealOnScroll(0).padding(horizontal = 20.dp, vertical = 16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("README", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onOpenUrl(app.repo.htmlUrl) }) {
                                        Text("GitHub")
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(20.dp),
                                ) {
                                    MarkdownView(
                                        markdown = state.readme.orEmpty(),
                                        baseUrl = "https://raw.githubusercontent.com/${app.repo.fullName}/${app.repo.defaultBranch}/",
                                        onLink = onOpenUrl,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    val relatedApps = related.filter { it.repo.fullName != app.repo.fullName }.take(8)
                    if (relatedApps.isNotEmpty()) {
                        item { SectionHeader("More from ${app.repo.owner}", modifier = Modifier.revealOnScroll(0)) }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                itemsIndexed(relatedApps) { index, other ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.revealOnScroll(index).width(220.dp).clickable { onOpenApp(other.repo.owner, other.repo.name) },
                                    ) {
                                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            AppIcon(other, 46.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(other.repo.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                                Text(
                                                    other.repo.tagline,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(20.dp)) {
                            HorizontalDivider()
                            Spacer(Modifier.height(14.dp))
                            TextButton(onClick = { share() }) { Text("Share ${app.repo.name}") }
                            TextButton(onClick = { onOpenUrl(app.repo.htmlUrl + "/issues/new") }) { Text("Report an issue") }
                            Text(
                                "Distributed from GitHub releases. Fleur Store is not affiliated with ${app.repo.owner}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showOptions && app != null) {
        InstallOptionsSheet(
            releases = app.releases,
            initialRelease = latest,
            showPrereleases = showPrereleases,
            onTogglePrereleases = { showPrereleases = it },
            onInstall = { release, asset ->
                showOptions = false
                if (!viewModel.canInstall()) {
                    onOpenInstallSettings()
                } else {
                    viewModel.install(release, asset, record?.packageName.orEmpty())
                }
            },
            onDismiss = { showOptions = false },
        )
    }

    val shots = app?.screenshots.orEmpty()
    val start = viewerIndex
    if (start != null && shots.isNotEmpty()) {
        ScreenshotViewer(shots, start) { viewerIndex = null }
    }
}

@Composable
private fun DetailHeader(
    app: StoreApp,
    latest: Release?,
    recommended: ReleaseAsset?,
    download: DownloadState?,
    installed: Boolean,
    updateAvailable: Boolean,
    installedVersion: String?,
    inWishlist: Boolean,
    tiltX: Float,
    tiltY: Float,
    animations: Boolean,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onResume: () -> Unit,
    onPause: () -> Unit,
    onMore: () -> Unit,
    onWishlist: () -> Unit,
) {
    val status = download?.status
    val label = when {
        status == DownloadStatus.Verifying || status == DownloadStatus.Installing || status == DownloadStatus.VerifyingInstall -> "Installing…"
        status == DownloadStatus.Downloading || status == DownloadStatus.Queued ->
            if (download.progress > 0f) "Downloading ${(download.progress * 100).toInt()}%" else "Starting…"
        status == DownloadStatus.Paused -> "Resume"
        status == DownloadStatus.Failed -> "Retry"
        installed && !updateAvailable -> "Open"
        installed && updateAvailable -> "Update"
        latest != null -> "Get"
        else -> "Unavailable"
    }
    val canPress = latest != null || installed
    Box(
        Modifier.fillMaxWidth().background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    MaterialTheme.colorScheme.surface,
                ),
            ),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)) {
            Row {
                Box(
                    Modifier.graphicsLayer {
                        if (animations) {
                            rotationX = -tiltX * 6f
                            rotationY = tiltY * 6f
                            cameraDistance = 14f * density
                        }
                    },
                ) {
                    AppIcon(app, 100.dp)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.repo.name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        app.repo.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LanguageBadge(app.repo.language, Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(10.dp))
                        StarMeta(app.repo.stars)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (installed) {
                    StatusPill("Installed · $installedVersion", icon = Icons.Rounded.CheckCircle)
                    Spacer(Modifier.width(8.dp))
                }
                if (latest != null) {
                    Text(
                        buildString {
                            append(latest.tagName)
                            if (recommended != null) append("  ·  ${formatBytes(recommended.size)}")
                            append("  ·  ${latest.apks.size} APK")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InstallSplitButton(
                    label = label,
                    onMain = {
                        when {
                            status == DownloadStatus.Downloading || status == DownloadStatus.Queued -> onPause()
                            status == DownloadStatus.Paused -> onResume()
                            status == DownloadStatus.Failed -> onResume()
                            installed && !updateAvailable -> onOpen()
                            canPress -> onInstall()
                        }
                    },
                    progress = if (status == DownloadStatus.Downloading) download?.progress else null,
                    busy = status == DownloadStatus.Verifying || status == DownloadStatus.Installing || status == DownloadStatus.VerifyingInstall,
                    enabled = canPress,
                    onMore = if (latest != null) onMore else null,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(50.dp).clickable(onClick = onWishlist),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (inWishlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                            contentDescription = if (inWishlist) "Remove from wishlist" else "Add to wishlist",
                            modifier = Modifier.size(22.dp),
                            tint = if (inWishlist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (status == DownloadStatus.Downloading) {
                Spacer(Modifier.height(8.dp))
                DownloadStatusLine(download.progress, download.downloadedBytes, download.totalBytes)
            }
        }
    }
}

@Composable
private fun WhatsNewCard(app: StoreApp, latest: Release?, expanded: Boolean, onLink: (String) -> Unit, onToggle: () -> Unit) {
    Column(Modifier.padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("What's New", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (latest != null) {
                Text(
                    "Version ${latest.tagName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (latest == null) {
            Text(
                "No installable release yet. Watch the repository for updates.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Released ${formatDate(latest.publishedAt)} · ${relativeTime(latest.publishedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            shape = RoundedCornerShape(18.dp),
        ) {
            MarkdownView(
                markdown = latest.body.ifBlank { "No release notes were provided for this version." },
                baseUrl = "https://raw.githubusercontent.com/${app.repo.fullName}/${app.repo.defaultBranch}/",
                onLink = onLink,
                modifier = Modifier.padding(14.dp),
            )
        }
        TextButton(onClick = onToggle) {
            Text(if (expanded) "Hide version history" else "Version history (${app.releases.size})")
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }
    }
}

@Composable
private fun VersionHistoryRow(
    release: Release,
    expanded: Boolean,
    baseUrl: String,
    onToggle: () -> Unit,
    onLink: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(release.tagName, style = MaterialTheme.typography.titleSmall)
                    if (release.prerelease) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill("Pre-release")
                    }
                }
                Text(
                    formatDate(release.publishedAt) + " · " + formatCount(release.apkDownloadCount) + " downloads",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedChevron(expanded)
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (LocalMotionEnabled.current) expandVertically() + fadeIn() else EnterTransition.None,
            exit = if (LocalMotionEnabled.current) shrinkVertically() + fadeOut() else ExitTransition.None,
        ) {
            Column(Modifier.padding(top = 8.dp)) {
                MarkdownView(
                    markdown = release.body.ifBlank { "No release notes provided." },
                    baseUrl = baseUrl,
                    onLink = onLink,
                )
                release.abiOptions().forEach { (abi, asset) ->
                    Text(
                        "$abi · ${formatBytes(asset.size)} · ${asset.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.25f),
        )
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
        }
    }
}


@Composable
private fun AnimatedChevron(expanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (LocalMotionEnabled.current) 220 else 0),
        label = "chevron",
    )
    Icon(
        Icons.Rounded.KeyboardArrowDown,
        contentDescription = null,
        modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rotation },
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ScreenshotViewer(shots: List<String>, initialIndex: Int, onDismiss: () -> Unit) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { shots.size }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                AsyncImage(
                    model = shots[page],
                    contentDescription = "Screenshot ${page + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
            Text(
                "${pagerState.currentPage + 1} / ${shots.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp),
            )
        }
    }
}