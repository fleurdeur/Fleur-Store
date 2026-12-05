package com.fleur.store.data

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Finds the best app icon, banner and screenshots from the repository itself.
 *
 * The recursive Git tree gives us files that are not linked from the README,
 * while README parsing catches custom names such as docs/schnitt-icon.png. Icons
 * are picked by name and location, never by simply taking the first image: a
 * README opening with a screenshot should not turn that screenshot into an icon.
 */
object MediaDiscovery {
    private val imageExtensions = listOf(".png", ".svg", ".webp", ".jpg", ".jpeg")
    private val htmlImage = Regex("""<img\b[^>]*>""", setOf(RegexOption.IGNORE_CASE))
    private val htmlSrc = Regex("""\bsrc\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", setOf(RegexOption.IGNORE_CASE))
    private val htmlAlt = Regex("""\balt\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", setOf(RegexOption.IGNORE_CASE))
    private val markdownImage = Regex("""!\[([^\]]*)]\(\s*<?([^)\s>]+)>?(?:\s+["'][^"']*["'])?\s*\)""")
    private val markdownImageReference = Regex("""!\[([^\]]*)]\[([^\]]*)]""")
    private val markdownReference = Regex("""^\s*\[([^\]]+)]\s*:\s*(\S+)""", setOf(RegexOption.MULTILINE))
    private val iconWord = Regex("""\b(icon|logo|launcher|appicon|favicon)\b""", setOf(RegexOption.IGNORE_CASE))
    private val screenshotWord = Regex("""\b(screenshot|screenshots|screen|shot)\b""", setOf(RegexOption.IGNORE_CASE))
    private val bannerWord = Regex("""\b(banner|feature|featuregraphic|hero|cover|promo|social)\b""", setOf(RegexOption.IGNORE_CASE))

    fun discover(repo: Repo, readme: String?, treePaths: List<String>): MediaSet {
        val fromReadme = readmeImages(readme, repo)
        val fromTree = treePaths
            .filter { isImage(it) }
            .map { Candidate(url = rawUrl(repo, it), path = it, alt = "", fromReadme = false, score = 0) }
        val all = (fromReadme + fromTree).distinctBy { it.url.lowercase() }

        val icon = all
            .map { it.copy(score = iconScore(it)) }
            .filter { it.score >= 60 }
            .maxByOrNull { it.score }
            ?.url

        val feature = all
            .map { it.copy(score = featureScore(it)) }
            .filter { it.score >= 55 }
            .maxByOrNull { it.score }
            ?.url

        val treeShots = treePaths
            .filter { isScreenshotPath(it) }
            .filterNot { isBadgePath(it) }
            .sortedWith(naturalOrder())
        val readmeShots = fromReadme
            .filter { it.path != null && !isIconPath(it) && !isFeaturePath(it) && !isBadgePath(it.path.orEmpty()) }
            .filter { isScreenshotPath(it.path.orEmpty()) || screenshotWord.containsMatchIn(it.alt) }
            .mapNotNull { it.path }
            .sortedWith(naturalOrder())
        val screenshots = (treeShots + readmeShots)
            .distinct()
            .take(12)
            .map { rawUrl(repo, it) }

        return MediaSet(iconUrl = icon, screenshots = screenshots, featureUrl = feature)
    }

    fun rawUrl(repo: Repo, path: String): String {
        val clean = normalizePath(path)
        val encoded = clean.split('/').joinToString("/") { encode(segmentValue(it)) }
        val branch = repo.defaultBranch.split('/').joinToString("/") { encode(it) }
        return "https://raw.githubusercontent.com/${repo.fullName}/$branch/$encoded"
    }

    private fun readmeImages(markdown: String?, repo: Repo): List<Candidate> {
        if (markdown.isNullOrBlank()) return emptyList()
        val references = markdownReference.findAll(markdown).associate { match ->
            match.groupValues[1].lowercase() to match.groupValues[2]
        }
        val found = mutableListOf<Candidate>()

        htmlImage.findAll(markdown).forEach { tagMatch ->
            val tag = tagMatch.value
            val src = htmlSrc.find(tag)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() } ?: return@forEach
            val alt = htmlAlt.find(tag)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }.orEmpty()
            resolve(src, repo)?.let { found.add(Candidate(it.url, it.path, alt, true, 0)) }
        }

        markdownImage.findAll(markdown).forEach { match ->
            val alt = match.groupValues[1]
            val src = match.groupValues[2]
            if (src.isNotBlank()) resolve(src, repo)?.let { found.add(Candidate(it.url, it.path, alt, true, 0)) }
        }

        markdownImageReference.findAll(markdown).forEach { match ->
            val alt = match.groupValues[1]
            val id = match.groupValues[2].ifBlank { alt }
            val src = references[id.trim().lowercase()].orEmpty()
            if (src.isNotBlank()) resolve(src, repo)?.let { found.add(Candidate(it.url, it.path, alt, true, 0)) }
        }

        return found
            .filterNot { isBadgePath(it.path.orEmpty()) || isBadgeUrl(it.url) }
            .distinctBy { it.url.lowercase() }
    }

    private fun resolve(raw: String, repo: Repo): Resolved? {
        var value = raw.trim().trim('<', '>').replace("&amp;", "&")
        if (value.isBlank() || value.startsWith("data:", true) || value.startsWith("#")) return null
        if (value.startsWith("//")) value = "https:$value"

        val githubPrefix = "https://github.com/${repo.fullName}/"
        if (value.startsWith(githubPrefix, true)) {
            val tail = value.substring(githubPrefix.length)
            val mode = tail.substringBefore('/').lowercase()
            if (mode == "blob" || mode == "raw") {
                val rest = tail.substringAfter('/')
                val branchPrefix = "${repo.defaultBranch}/"
                val path = if (rest.startsWith(branchPrefix, true)) rest.substring(branchPrefix.length) else rest.substringAfter('/')
                val clean = normalizePath(path.substringBefore('?').substringBefore('#'))
                if (clean.isNotBlank()) return Resolved(rawUrl(repo, clean), clean)
            }
        }

        val rawPrefix = "https://raw.githubusercontent.com/${repo.fullName}/"
        if (value.startsWith(rawPrefix, true)) {
            val rest = value.substring(rawPrefix.length)
            val branchPrefix = "${repo.defaultBranch}/"
            val path = if (rest.startsWith(branchPrefix, true)) rest.substring(branchPrefix.length) else rest.substringAfter('/')
            val clean = normalizePath(path.substringBefore('?').substringBefore('#'))
            if (clean.isNotBlank()) return Resolved(rawUrl(repo, clean), clean)
        }

        if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
            return Resolved(value, null)
        }

        val path = value.substringBefore('?').substringBefore('#').trimStart('/')
        val clean = normalizePath(path)
        if (clean.isBlank()) return null
        return Resolved(rawUrl(repo, clean), clean)
    }

    private fun iconScore(candidate: Candidate): Int {
        val path = candidate.path.orEmpty().lowercase()
        val alt = candidate.alt.lowercase()
        if (path.isBlank()) return 0
        if (isBadgePath(path) || isBadgeUrl(candidate.url)) return 0
        if (path.contains("screenshot") || path.contains("/screen/") || path.contains("preview")) return 0
        if (isFeaturePath(candidate)) return 0

        var score = 0
        if (path.contains("ic_launcher") || path.contains("app_icon") || path.contains("appicon")) score += 110
        if (path.substringAfterLast('/').contains("icon")) score += 90
        if (path.contains("launcher")) score += 75
        if (path.substringAfterLast('/').contains("logo")) score += 60
        if (path.contains("/icon/") || path.contains("/icons/")) score += 55
        if (path.startsWith(".store/")) score += 45
        if (path.contains("mipmap-xxxhdpi")) score += 55
        if (path.contains("mipmap-xxhdpi")) score += 48
        if (path.contains("mipmap-xhdpi")) score += 40
        if (path.contains("mipmap-hdpi")) score += 30
        if (path.contains("mipmap-mdpi")) score += 20
        if (path.contains("fastlane/metadata/android/") && path.endsWith("/icon.png")) score += 80
        if (path.contains("/docs/") || path.contains("/assets/") || path.contains("/images/")) score += 12
        if (candidate.fromReadme) score += 14
        if (iconWord.containsMatchIn(alt)) score += 80
        score += extensionScore(path)
        return score
    }

    private fun featureScore(candidate: Candidate): Int {
        val path = candidate.path.orEmpty().lowercase()
        val alt = candidate.alt.lowercase()
        if (path.isBlank() || isBadgePath(path) || isBadgeUrl(candidate.url)) return 0
        if (path.contains("screenshot") || path.contains("phoneScreenshots".lowercase())) return 0
        if (isIconPath(candidate)) return 0

        var score = 0
        if (path.contains("featuregraphic") || path.contains("feature_graphic")) score += 130
        if (path.contains("/feature")) score += 105
        if (path.endsWith("/banner.png") || path.endsWith("/banner.jpg") || path.endsWith("/banner.webp") || path.endsWith("/banner.svg")) score += 90
        if (path.contains("-banner") || path.contains("_banner")) score += 85
        if (path.contains("/hero")) score += 75
        if (path.contains("/cover")) score += 65
        if (path.startsWith(".store/")) score += 35
        if (path.contains("fastlane/metadata/android/")) score += 35
        if (candidate.fromReadme) score += 12
        if (bannerWord.containsMatchIn(alt)) score += 55
        score += extensionScore(path)
        return score
    }

    private fun extensionScore(path: String): Int = when {
        path.endsWith(".png") -> 18
        path.endsWith(".svg") -> 15
        path.endsWith(".webp") -> 10
        path.endsWith(".jpg") || path.endsWith(".jpeg") -> 6
        else -> 0
    }

    private fun isIconPath(candidate: Candidate): Boolean {
        val path = candidate.path.orEmpty().lowercase()
        return path.contains("icon") || path.contains("logo") || path.contains("launcher") ||
            path.contains("appicon") || iconWord.containsMatchIn(candidate.alt)
    }

    private fun isFeaturePath(candidate: Candidate): Boolean {
        val path = candidate.path.orEmpty().lowercase()
        return path.contains("feature") || path.contains("banner") || path.contains("/hero") ||
            path.contains("/cover") || bannerWord.containsMatchIn(candidate.alt)
    }

    private fun isScreenshotPath(path: String): Boolean {
        val lower = path.lowercase()
        if (!isImage(lower)) return false
        if (lower.contains("icon") || lower.contains("logo") || lower.contains("launcher")) return false
        if (lower.contains("feature") || lower.contains("banner") || lower.contains("hero") || lower.contains("cover")) return false
        return lower.contains("screenshot") || lower.contains("phoneScreenshots".lowercase()) ||
            lower.contains("/screens/") || lower.contains("/screen/") ||
            lower.substringAfterLast('/').startsWith("screen")
    }

    private fun isBadgePath(path: String): Boolean {
        val lower = path.lowercase()
        return lower.contains("badge") || lower.contains("shields") || lower.contains("visitor") ||
            lower.contains("trendshift") || lower.contains("contrib.rocks") ||
            lower.contains("star-history") || lower.contains("github-readme-stats")
    }

    private fun isBadgeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("shields.io") || lower.contains("badgen.net") ||
            lower.contains("visitor-badge") || lower.contains("trendshift") ||
            lower.contains("contrib.rocks") || lower.contains("star-history") ||
            lower.contains("github-readme-stats") || lower.contains("gplv3")
    }

    private fun isImage(path: String): Boolean {
        val lower = path.lowercase()
        return imageExtensions.any { lower.endsWith(it) }
    }

    private fun normalizePath(path: String): String {
        val parts = mutableListOf<String>()
        path.replace('\\', '/').split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(part)
            }
        }
        return parts.joinToString("/")
    }

    private fun segmentValue(value: String): String {
        if (!value.contains('%')) return value
        return runCatching { URLDecoder.decode(value.replace("+", "%2B"), "UTF-8") }.getOrDefault(value)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun naturalOrder(): Comparator<String> = compareBy<String> { path ->
        Regex("""\d+""").findAll(path.lowercase()).joinToString("|") { it.value.padStart(8, '0') }
    }.thenBy { it.lowercase() }

    private data class Candidate(
        val url: String,
        val path: String?,
        val alt: String,
        val fromReadme: Boolean,
        val score: Int,
    )

    private data class Resolved(val url: String, val path: String?)
}