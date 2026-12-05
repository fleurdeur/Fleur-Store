package com.fleur.store.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fleur.store.data.Release
import com.fleur.store.data.ReleaseAsset
import com.fleur.store.data.formatBytes
import com.fleur.store.data.formatCount
import com.fleur.store.ui.AbiLabel
import com.fleur.store.ui.abiOptions
import com.fleur.store.ui.recommendedAsset
import com.fleur.store.ui.relativeTime

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun InstallOptionsSheet(
    releases: List<Release>,
    initialRelease: Release?,
    showPrereleases: Boolean,
    onTogglePrereleases: (Boolean) -> Unit,
    onInstall: (Release, ReleaseAsset) -> Unit,
    onDismiss: () -> Unit,
) {
    val visible = releases.filter { !it.draft && it.apks.isNotEmpty() }
        .filter { showPrereleases || !it.prerelease }
        .sortedByDescending { it.publishedAt.orEmpty() }
    val initial = initialRelease ?: visible.firstOrNull()
    var selectedTag by remember { mutableStateOf(initial?.tagName) }
    var selectedAssetName by remember { mutableStateOf(recommendedAsset(initial)?.name) }
    val selected = visible.firstOrNull { it.tagName == selectedTag } ?: visible.firstOrNull()
    val options = selected?.abiOptions().orEmpty()
    val selectedAsset = options.firstOrNull { it.second.name == selectedAssetName }?.second
        ?: recommendedAsset(selected)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Text("Choose a build", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Pick a version and the ABI that matches your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visible.forEach { release ->
                    FilterChip(
                        selected = release.tagName == selected?.tagName,
                        onClick = {
                            selectedTag = release.tagName
                            selectedAssetName = recommendedAsset(release)?.name
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(release.tagName)
                                if (release.prerelease) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("beta", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Pre-releases",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = showPrereleases,
                    onClick = { onTogglePrereleases(!showPrereleases) },
                    label = { Text(if (showPrereleases) "Shown" else "Hidden") },
                )
            }
            if (selected != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(selected.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Released ${relativeTime(selected.publishedAt)} · ${formatCount(selected.apkDownloadCount)} downloads",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("ABI", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            if (options.isEmpty()) {
                Text(
                    "This release has no APK assets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            options.forEach { (abi, asset) ->
                val isRecommended = recommendedAsset(selected)?.name == asset.name
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { selectedAssetName = asset.name }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (asset.name == selectedAsset?.name) Icons.Rounded.CheckCircle else Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = if (asset.name == selectedAsset?.name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(AbiLabel(abi), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "${formatBytes(asset.size)} · ${formatCount(asset.downloadCount)} downloads" +
                                if (isRecommended) " · recommended for your device" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRecommended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (selected != null && selectedAsset != null) onInstall(selected, selectedAsset)
                },
                enabled = selected != null && selectedAsset != null,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(
                    if (selectedAsset != null) "Install ${selected?.tagName} · ${formatBytes(selectedAsset.size)}"
                    else "Install",
                    fontWeight = FontWeight.Bold,
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
        }
    }
}