package com.fleur.store.ui

import android.os.Build
import com.fleur.store.data.Release
import com.fleur.store.data.ReleaseAsset
import com.fleur.store.data.abiFromFileName
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun relativeTime(iso: String?): String {
    if (iso.isNullOrBlank()) return "recently"
    return runCatching {
        val instant = Instant.parse(iso)
        val duration = Duration.between(instant, Instant.now())
        val minutes = duration.toMinutes()
        when {
            minutes < 1 -> "just now"
            minutes < 60 -> "$minutes min ago"
            minutes < 1440 -> "${minutes / 60} h ago"
            minutes < 10080 -> "${minutes / 1440} d ago"
            minutes < 43200 -> "${minutes / 10080} wk ago"
            else -> formatDate(iso)
        }
    }.getOrDefault("recently")
}

fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(Instant.parse(iso))
    }.getOrDefault("—")
}

fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

fun languageColor(language: String?): Long = when (language?.lowercase(Locale.ROOT)) {
    "kotlin" -> 0xFF7F52FF
    "java" -> 0xFFB07219
    "rust" -> 0xFFDEA584
    "typescript" -> 0xFF3178C6
    "javascript" -> 0xFFF1E05A
    "python" -> 0xFF3572A5
    "swift" -> 0xFFF05138
    "go" -> 0xFF00ADD8
    "c++" -> 0xFFF34B7D
    "c" -> 0xFF555555
    "c#" -> 0xFF178600
    "dart" -> 0xFF00B4AB
    "html" -> 0xFFE34C26
    "css" -> 0xFF563D7C
    "shell" -> 0xFF89E051
    "ruby" -> 0xFF701516
    "php" -> 0xFF4F5D95
    else -> 0xFF7A5E8E
}

fun deviceAbis(): List<String> = Build.SUPPORTED_ABIS.toList()

fun Release.abiOptions(): List<Pair<String, ReleaseAsset>> {
    val grouped = apks.mapNotNull { asset ->
        val abi = abiFromFileName(asset.name) ?: "universal"
        abi to asset
    }
    return grouped.distinctBy { it.first }
}

fun recommendedAsset(release: Release?): ReleaseAsset? {
    if (release == null) return null
    val apks = release.apks
    if (apks.isEmpty()) return null
    val abis = deviceAbis()
    for (abi in abis) {
        apks.firstOrNull { abiFromFileName(it.name) == abi }?.let { return it }
    }
    return apks.firstOrNull { abiFromFileName(it.name) == "universal" } ?: apks.first()
}

fun AbiLabel(abi: String): String = when (abi) {
    "arm64-v8a" -> "ARM64 · 64-bit"
    "armeabi-v7a" -> "ARMv7 · 32-bit"
    "x86_64" -> "x86_64 · 64-bit"
    "x86" -> "x86 · 32-bit"
    else -> "Universal"
}