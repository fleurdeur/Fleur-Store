package com.fleur.store.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

internal sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(
        val text: String,
        val ordered: Boolean,
        val number: Int,
        val depth: Int = 0,
        val checked: Boolean? = null,
    ) : MdBlock
    data class Code(val code: String, val language: String) : MdBlock
    data class Image(val url: String, val alt: String, val width: Int? = null) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Alert(val kind: String, val text: String) : MdBlock
    data class Table(
        val header: List<String>,
        val rows: List<List<String>>,
        val aligns: List<TextAlign>,
    ) : MdBlock
    data class Details(val summary: String, val body: String) : MdBlock
    data object Rule : MdBlock
}

private data class ImageSpec(val url: String, val alt: String, val width: Int? = null)

@Composable
fun MarkdownView(
    markdown: String,
    baseUrl: String = "",
    onLink: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // A README is untrusted input. A parser edge case should degrade to plain
    // text, never to a crashed detail screen.
    val blocks = remember(markdown) { parseSafely(markdown) }
    MarkdownBlocks(blocks, baseUrl, onLink, modifier.fillMaxWidth())
}

@Composable
private fun MarkdownBlocks(
    blocks: List<MdBlock>,
    baseUrl: String,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // A very long README is capped so scrolling stays smooth on low-end
        // devices; everything past the cap is reachable on GitHub.
        val shown = if (blocks.size > MAX_BLOCKS) blocks.take(MAX_BLOCKS) else blocks
        shown.forEachIndexed { index, block ->
            val blockModifier = if (index < 12) Modifier.revealOnScroll(index, distance = 10.dp) else Modifier
            Box(blockModifier) {
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        4 -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.labelLarge
                    }
                    InlineMarkdown(
                        text = block.text,
                        style = style,
                        color = MaterialTheme.colorScheme.onSurface,
                        onLink = onLink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index == 0) 0.dp else if (block.level <= 2) 14.dp else 10.dp, bottom = 2.dp),
                    )
                }
                is MdBlock.Paragraph -> InlineMarkdown(
                    text = block.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    onLink = onLink,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                )
                is MdBlock.Bullet -> {
                    val marker = when {
                        block.checked == true -> "☑"
                        block.checked == false -> "☐"
                        block.ordered -> block.number.toString() + "."
                        else -> "•"
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = (block.depth * 18).dp, top = 1.dp, bottom = 1.dp),
                    ) {
                        Text(
                            marker,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (block.checked != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(if (block.ordered) 28.dp else 20.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        InlineMarkdown(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            onLink = onLink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MdBlock.Code -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    ) {
                        Column {
                            if (block.language.isNotBlank()) {
                                Text(
                                    block.language.lowercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 14.dp, top = 8.dp),
                                )
                            }
                            Text(
                                block.code.trimEnd(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                ),
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                is MdBlock.Image -> {
                    // A logo should stay a logo. Screenshots still use the full
                    // width, while an icon-sized image is capped to a sane size.
                    val iconLike = block.width == null && (
                        block.alt.contains("icon", ignoreCase = true) ||
                            block.alt.contains("logo", ignoreCase = true) ||
                            block.url.substringAfterLast('/').contains("icon", ignoreCase = true) ||
                            block.url.substringAfterLast('/').contains("logo", ignoreCase = true)
                        )
                    val width = (block.width ?: if (iconLike) 140 else null)?.coerceIn(48, 360)?.dp
                    AsyncImage(
                        model = resolveUrl(block.url, baseUrl),
                        contentDescription = block.alt.ifBlank { null },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .then(if (width != null) Modifier.widthIn(max = width) else Modifier.fillMaxWidth())
                            .heightIn(max = 300.dp)
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
                is MdBlock.Quote -> {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 5.dp),
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), RoundedCornerShape(2.dp)),
                        )
                        Spacer(Modifier.width(11.dp))
                        InlineMarkdown(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            onLink = onLink,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is MdBlock.Alert -> {
                    val accent = when (block.kind) {
                        "WARNING", "CAUTION" -> MaterialTheme.colorScheme.error
                        "IMPORTANT" -> MaterialTheme.colorScheme.tertiary
                        "TIP" -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                    Surface(
                        color = accent.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Row(Modifier.padding(12.dp)) {
                            Box(Modifier.width(3.dp).height(20.dp).background(accent, RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(block.kind.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = accent)
                                Spacer(Modifier.height(2.dp))
                                InlineMarkdown(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                    onLink = onLink,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                is MdBlock.Table -> MarkdownTable(block, onLink)
                is MdBlock.Details -> {
                    var open by remember(block.summary) { mutableStateOf(false) }
                    val motion = LocalMotionEnabled.current
                    val rotation by animateFloatAsState(
                        targetValue = if (open) 180f else 0f,
                        animationSpec = tween(if (motion) 180 else 0),
                        label = "details-arrow",
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Column {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { open = !open }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    block.summary.ifBlank { "Details" },
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    if (rotation < 90f) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = if (open) "Collapse" else "Expand",
                                    modifier = Modifier.width(20.dp),
                                )
                            }
                            AnimatedVisibility(
                                visible = open,
                                enter = if (motion) expandVertically() + fadeIn() else EnterTransition.None,
                                exit = if (motion) shrinkVertically() + fadeOut() else ExitTransition.None,
                            ) {
                                MarkdownBlocks(
                                    blocks = remember(block.body) { parseSafely(block.body) },
                                    baseUrl = baseUrl,
                                    onLink = onLink,
                                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                )
                            }
                        }
                    }
                }
                MdBlock.Rule -> HorizontalDivider(Modifier.padding(vertical = 9.dp))
            }
            }
        }
        if (blocks.size > MAX_BLOCKS) {
            Text(
                "The rest of this README is shortened to keep scrolling smooth.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

private const val MAX_BLOCKS = 260

@Composable
private fun MarkdownTable(block: MdBlock.Table, onLink: (String) -> Unit) {
    val columns = maxOf(block.header.size, block.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
    ) {
        BoxWithConstraints {
            val fitted = (maxWidth - 8.dp) / columns
            val cellWidth = if (columns <= 3) fitted.coerceAtLeast(118.dp) else 138.dp
            Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row(Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))) {
                repeat(columns) { column ->
                    val text = block.header.getOrElse(column) { "" }
                    InlineMarkdown(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        onLink = onLink,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(cellWidth).padding(horizontal = 10.dp, vertical = 9.dp),
                        align = block.aligns.getOrElse(column) { TextAlign.Start },
                        weight = FontWeight.SemiBold,
                    )
                }
            }
            HorizontalDivider()
            block.rows.forEachIndexed { rowIndex, row ->
                Row {
                    repeat(columns) { column ->
                        InlineMarkdown(
                            text = row.getOrElse(column) { "" },
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            onLink = onLink,
                            modifier = Modifier.width(cellWidth).padding(horizontal = 10.dp, vertical = 8.dp),
                            align = block.aligns.getOrElse(column) { TextAlign.Start },
                        )
                    }
                }
                if (rowIndex != block.rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
            }
        }
    }
}

@Composable
private fun InlineMarkdown(
    text: String,
    style: TextStyle,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    align: TextAlign? = null,
    weight: FontWeight? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val currentOnLink by rememberUpdatedState(onLink)
    // Links now carry their target in the text itself, which keeps them
    // readable to screen readers and avoids rebuilding a clickable layout.
    val annotated = remember(text, primary) {
        // The wrapper closes over the State object, so a navigation lambda that
        // changes between recompositions is still the one that opens the link.
        runCatching { buildInline(text, primary) { url -> currentOnLink(url) } }
            .getOrElse { AnnotatedString(text) }
    }
    Text(
        text = annotated,
        style = style.copy(color = color, fontWeight = weight, textAlign = align ?: TextAlign.Start),
        modifier = modifier,
    )
}

private fun buildInline(text: String, linkColor: Color, open: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    // Inline code must survive verbatim: emoji shortcodes and HTML inside a
    // code span are literal text, not markup.
    val prepared = transformOutsideCode(text) { emojis(decodeEntities(htmlInlineToMarkdown(it))) }
    appendInline(prepared, linkColor, 0, open, LinkStyles(linkColor))
}

private fun transformOutsideCode(text: String, transform: (String) -> String): String {
    val out = StringBuilder(text.length)
    var index = 0
    while (index < text.length) {
        if (text[index] == '`') {
            var run = 0
            while (index + run < text.length && text[index + run] == '`') run++
            val fence = "`".repeat(run)
            val end = text.indexOf(fence, index + run)
            if (end >= 0) {
                out.append(text, index, end + run)
                index = end + run
                continue
            }
        }
        var next = index
        while (next < text.length && text[next] != '`') next++
        if (next == index) {
            out.append(text[index])
            index++
        } else {
            out.append(transform(text.substring(index, next)))
            index = next
        }
    }
    return out.toString()
}

private fun parseSafely(markdown: String): List<MdBlock> =
    runCatching { parseMarkdown(markdown) }.getOrElse { listOf(MdBlock.Paragraph(markdown.take(4_000))) }

private class LinkStyles(color: Color) {
    val text = TextLinkStyles(style = SpanStyle(color = color, textDecoration = TextDecoration.Underline))
}

private fun AnnotatedString.Builder.appendInline(
    text: String,
    linkColor: Color,
    depth: Int,
    open: (String) -> Unit,
    links: LinkStyles,
) {
    if (depth > 4) {
        append(text)
        return
    }
    var index = 0
    while (index < text.length) {
        val char = text[index]
        when {
            char == '\\' && index + 1 < text.length && text[index + 1] in "\\`*_{}[]()#+-.!|>" -> {
                append(text[index + 1])
                index += 2
            }
            char == '`' -> {
                val end = text.indexOf('`', index + 1)
                if (end > index + 1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = linkColor.copy(alpha = 0.12f))) {
                        append(text.substring(index + 1, end))
                    }
                    index = end + 1
                } else {
                    append(char)
                    index++
                }
            }
            text.startsWith("![", index) -> {
                val parsed = parseLink(text, index + 1)
                if (parsed != null) {
                    append(parsed.label)
                    index = parsed.end
                } else {
                    append(char)
                    index++
                }
            }
            char == '[' -> {
                val parsed = parseLink(text, index)
                if (parsed != null) {
                    withLink(LinkAnnotation.Clickable(parsed.url, links.text) { open(parsed.url) }) {
                        appendInline(parsed.label, linkColor, depth + 1, open, links)
                    }
                    index = parsed.end
                } else {
                    append(char)
                    index++
                }
            }
            text.startsWith("**", index) || text.startsWith("__", index) -> {
                val marker = text.substring(index, index + 2)
                val end = text.indexOf(marker, index + 2)
                if (end > index + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        appendInline(text.substring(index + 2, end), linkColor, depth + 1, open, links)
                    }
                    index = end + 2
                } else {
                    append(char)
                    index++
                }
            }
            text.startsWith("~~", index) -> {
                val end = text.indexOf("~~", index + 2)
                if (end > index + 2) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        appendInline(text.substring(index + 2, end), linkColor, depth + 1, open, links)
                    }
                    index = end + 2
                } else {
                    append(char)
                    index++
                }
            }
            char == '*' || char == '_' -> {
                val end = findItalicEnd(text, index, char)
                if (end > index + 1 && isItalicBoundary(text, index, end, char)) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendInline(text.substring(index + 1, end), linkColor, depth + 1, open, links)
                    }
                    index = end + 1
                } else {
                    append(char)
                    index++
                }
            }
            text.startsWith("http://", index, ignoreCase = true) || text.startsWith("https://", index, ignoreCase = true) -> {
                var end = index
                while (end < text.length && !text[end].isWhitespace() && text[end] != ')') end++
                val url = text.substring(index, end).trimEnd('.', ',', ';', ':')
                withLink(LinkAnnotation.Clickable(url, links.text) { open(url) }) { append(url) }
                index += url.length
            }
            else -> {
                append(char)
                index++
            }
        }
    }
}

private data class ParsedLink(val label: String, val url: String, val end: Int)

private fun parseLink(text: String, start: Int): ParsedLink? {
    if (start >= text.length || text[start] != '[') return null
    val close = text.indexOf(']', start + 1)
    if (close <= start) return null
    val label = text.substring(start + 1, close)
    if (close + 1 >= text.length || text[close + 1] != '(') return null
    var index = close + 2
    var nested = 0
    while (index < text.length) {
        when (text[index]) {
            '(' -> nested++
            ')' -> {
                if (nested == 0) break
                nested--
            }
        }
        index++
    }
    if (index >= text.length) return null
    var destination = text.substring(close + 2, index).trim()
    if (destination.startsWith("<")) {
        val end = destination.indexOf('>')
        if (end > 0) destination = destination.substring(1, end)
    } else {
        destination = destination.substringBefore(' ').substringBefore('\t')
    }
    if (destination.isBlank()) return null
    return ParsedLink(label, destination, index + 1)
}

private fun findItalicEnd(text: String, start: Int, marker: Char): Int {
    var index = start + 1
    while (index < text.length) {
        if (text[index] == marker && text.getOrNull(index + 1) != marker && text.getOrNull(index - 1) != marker) return index
        index++
    }
    return -1
}

private fun isItalicBoundary(text: String, start: Int, end: Int, marker: Char): Boolean {
    if (start + 1 >= end) return false
    val before = text.getOrNull(start - 1)
    val after = text.getOrNull(end + 1)
    val opens = before == null || before.isWhitespace() || before in "([{>"
    val closes = after == null || after.isWhitespace() || after in ")]}>,.!?;:"
    if (!opens || !closes) return false
    if (text[start + 1].isWhitespace() || text[end - 1].isWhitespace()) return false
    return true
}

private val DetailsBlock = Regex("""<details\b[^>]*>.*?</details>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val TableBlock = Regex("""<table\b[^>]*>.*?</table>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val TableRow = Regex("""<tr\b[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val TableCell = Regex("""<t[dh]\b[^>]*>(.*?)</t[dh]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val ImageTag = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
private val SourceTag = Regex("""<source\b[^>]*>""", RegexOption.IGNORE_CASE)
private val HtmlLink = Regex("""<a\b[^>]*?\bhref\s*=\s*["\']([^"\']+)["\'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val HeadingTag = Regex("""<h([1-6])\b[^>]*>(.*?)</h\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

/**
 * GitHub renders raw HTML in READMEs. Converting the block-level tags to the
 * Markdown they represent keeps headings, tables, lists, images and rules from
 * collapsing into one wall of text, while inline tags are left for the span
 * renderer. `<details>` is protected so it can stay collapsible.
 */
private fun normalizeHtmlBlocks(markdown: String): String {
    if (!markdown.contains('<')) return markdown
    val details = mutableListOf<String>()
    var text = DetailsBlock.replace(markdown) { match ->
        details.add(match.value)
        "\n\n@@FLEUR_DETAILS_${details.lastIndex}@@\n\n"
    }
    text = text.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
    text = Regex("""<pre\b[^>]*>(.*?)</pre>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).replace(text) { match ->
        val code = decodeEntities(match.groupValues[1].replace(Regex("""<[^>]+>"""), ""))
        "\n\n```\n" + code.trim('\n') + "\n```\n\n"
    }
    text = TableBlock.replace(text) { htmlTableToMarkdown(it.value) }
    text = ImageTag.replace(text) { tag ->
        val src = htmlAttribute(tag.value, "src")
        when {
            src.isNullOrBlank() -> ""
            // Keep sized artwork as HTML so its width reaches the renderer.
            htmlAttribute(tag.value, "width") != null -> tag.value
            else -> {
                val alt = htmlAttribute(tag.value, "alt").orEmpty().replace("]", "")
                "\n\n![" + alt + "](" + src + ")\n\n"
            }
        }
    }
    text = SourceTag.replace(text, "")
    text = HtmlLink.replace(text) { match ->
        "[" + match.groupValues[2].trim() + "](" + match.groupValues[1] + ")"
    }
    // A linked logo is still just a logo: keep the image, drop the wrapper.
    text = Regex("""\[!\[([^\]]*)]\(([^)\s]+)\)]\([^)]*\)""").replace(text) {
        "![" + it.groupValues[1] + "](" + it.groupValues[2] + ")"
    }
    text = HeadingTag.replace(text) { match ->
        val level = match.groupValues[1].toIntOrNull()?.coerceIn(1, 6) ?: 1
        "\n\n" + "#".repeat(level) + " " + match.groupValues[2].trim() + "\n\n"
    }
    text = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE).replace(text, "  \n")
    text = Regex("""<hr\b[^>]*/?>""", RegexOption.IGNORE_CASE).replace(text, "\n\n---\n\n")
    text = Regex("""<li\b[^>]*>""", RegexOption.IGNORE_CASE).replace(text, "\n- ")
    text = Regex("""</li>""", RegexOption.IGNORE_CASE).replace(text, "\n")
    text = Regex("""</?(?:p|div|center|section|article|header|footer|main|ul|ol|picture|figure|figcaption|table|thead|tbody|tfoot|tr|td|th)\b[^>]*>""", RegexOption.IGNORE_CASE)
        .replace(text, "\n\n")
    text = Regex("""\n{3,}""").replace(text, "\n\n")
    return Regex("""@@FLEUR_DETAILS_(\d+)@@""").replace(text) { details[it.groupValues[1].toInt()] }
}

private fun htmlAttribute(tag: String, name: String): String? =
    Regex("""\b""" + Regex.escape(name) + """\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE)
        .find(tag)
        ?.let { it.groupValues.drop(1).firstOrNull { value -> value.isNotEmpty() } }

private fun htmlTableToMarkdown(html: String): String {
    val rows = TableRow.findAll(html)
        .map { row -> TableCell.findAll(row.groupValues[1]).map { htmlCellText(it.groupValues[1]) }.toList() }
        .filter { it.isNotEmpty() }
        .toList()
    if (rows.isEmpty()) return ""
    val columns = rows.maxOf { it.size }.coerceAtLeast(1)
    fun row(cells: List<String>): String = buildString {
        append("|")
        repeat(columns) { column ->
            append(' ')
            append(cells.getOrElse(column) { "" })
            append(" |")
        }
    }
    return buildString {
        append("\n\n")
        append(row(rows.first()))
        append("\n")
        append(row(List(columns) { "---" }))
        append("\n")
        rows.drop(1).forEach { append(row(it)).append("\n") }
        append("\n")
    }
}

private fun htmlCellText(raw: String): String {
    val withAlt = ImageTag.replace(raw) { htmlAttribute(it.value, "alt").orEmpty() }
    val plain = htmlInlineToMarkdown(withAlt).replace(Regex("""\s+"""), " ").trim()
    return plain.replace("|", "\\|")
}

internal fun parseMarkdown(markdown: String): List<MdBlock> {
    val normalized = normalizeHtmlBlocks(markdown.replace("\r\n", "\n").replace('\r', '\n').replace("\t", "    "))
    val rawLines = normalized.split("\n")
    val references = mutableMapOf<String, String>()
    val lines = mutableListOf<String>()
    val firstLine = rawLines.firstOrNull()?.trim()
    // A horizontal rule at the top of a README is common. Only strip a YAML
    // front-matter block when the lines before the closing fence look like keys.
    val closingFence = rawLines.drop(1).indexOfFirst { it.trim() == "---" || it.trim() == "..." }
    val yamlHeader = closingFence in 1..60 && rawLines.subList(1, closingFence + 1)
        .any { Regex("""^[A-Za-z0-9_.-]+\s*:""").containsMatchIn(it) }
    var frontMatter = firstLine == "---" && yamlHeader
    rawLines.forEachIndexed { lineIndex, line ->
        if (frontMatter) {
            // The opening fence is at index 0; the next fence closes the block.
            if (lineIndex > 0 && (line.trim() == "---" || line.trim() == "...")) frontMatter = false
            return@forEachIndexed
        }
        val definition = Regex("""^\s{0,3}\[([^\]]+)]\s*:\s*<?(\S+?)>?(?:\s+["'(].*)?$""").find(line)
        if (definition != null && !line.contains("![")) {
            references[definition.groupValues[1].trim().lowercase()] = definition.groupValues[2]
            return@forEachIndexed
        }
        lines.add(line)
    }
    val blocks = mutableListOf<MdBlock>()
    var index = 0
    while (index < lines.size) {
        val startIndex = index
        val raw = lines[index]
        val line = raw.trimEnd()
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> index++
            trimmed.startsWith("```") || trimmed.startsWith("~~~") -> {
                val fence = trimmed.take(3)
                val language = trimmed.removePrefix(fence).trim().substringBefore(' ')
                val body = StringBuilder()
                index++
                while (index < lines.size && !lines[index].trim().startsWith(fence)) {
                    body.appendLine(lines[index])
                    index++
                }
                blocks.add(MdBlock.Code(body.toString(), language))
                index++
            }
            trimmed.startsWith("<details", ignoreCase = true) -> {
                val body = StringBuilder()
                while (index < lines.size) {
                    body.appendLine(lines[index])
                    if (lines[index].contains("</details>", ignoreCase = true)) {
                        index++
                        break
                    }
                    index++
                }
                val html = body.toString()
                val summary = Regex("""<summary[^>]*>(.*?)</summary>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(html)?.groupValues?.get(1).orEmpty()
                val content = html
                    .replace(Regex("""<details[^>]*>""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""</details>""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""<summary[^>]*>.*?</summary>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
                blocks.add(MdBlock.Details(htmlInlineToMarkdown(summary).trim(), content.trim()))
            }
            trimmed.startsWith("<") && Regex("""<img\b""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) -> {
                val html = StringBuilder()
                while (index < lines.size) {
                    html.appendLine(lines[index])
                    val done = lines[index].contains("</p>", true) || lines[index].contains("</div>", true) || lines[index].contains("</picture>", true)
                    index++
                    if (done) break
                    if (index < lines.size && lines[index].isBlank()) break
                }
                addHtmlBlock(html.toString(), blocks)
            }
            trimmed.startsWith("<table", ignoreCase = true) -> {
                val html = StringBuilder()
                while (index < lines.size) {
                    html.appendLine(lines[index])
                    if (lines[index].contains("</table>", true)) { index++; break }
                    index++
                }
                addHtmlTable(html.toString(), blocks)
            }
            trimmed.startsWith("<") -> {
                val html = StringBuilder()
                while (index < lines.size && lines[index].isNotBlank()) {
                    val candidate = lines[index]
                    if (html.isNotEmpty() && !candidate.trim().startsWith("<") && isMarkdownBlockStart(lines, index)) break
                    html.appendLine(candidate)
                    index++
                    if (candidate.contains("</p>", true) || candidate.contains("</div>", true) || candidate.contains("</center>", true)) break
                }
                addHtmlBlock(html.toString(), blocks)
            }
            isTable(lines, index) -> {
                val header = splitTableRow(lines[index])
                val alignCells = splitTableRow(lines[index + 1])
                val aligns = alignCells.map { cell ->
                    val value = cell.trim()
                    when {
                        value.startsWith(":") && value.endsWith(":") -> TextAlign.Center
                        value.endsWith(":") -> TextAlign.End
                        else -> TextAlign.Start
                    }
                }
                index += 2
                val rows = mutableListOf<List<String>>()
                while (index < lines.size && lines[index].contains('|') && lines[index].isNotBlank()) {
                    rows.add(splitTableRow(lines[index]))
                    index++
                }
                blocks.add(MdBlock.Table(header, rows, aligns))
            }
            isRule(trimmed) -> {
                blocks.add(MdBlock.Rule)
                index++
            }
            Regex("^#{1,6}(\\s|$)").containsMatchIn(trimmed) -> {
                // `#hashtag` is text, not a heading.
                val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 6)
                val text = trimmed.drop(level).trim().trimEnd('#').trim()
                blocks.add(MdBlock.Heading(level, text))
                index++
            }
            index + 1 < lines.size && trimmed.isNotEmpty() && lines[index + 1].trim().matches(Regex("^=+$")) -> {
                blocks.add(MdBlock.Heading(1, trimmed))
                index += 2
            }
            index + 1 < lines.size && trimmed.isNotEmpty() && lines[index + 1].trim().matches(Regex("^-+$")) -> {
                blocks.add(MdBlock.Heading(2, trimmed))
                index += 2
            }
            trimmed.startsWith(">") -> {
                val quote = mutableListOf<String>()
                while (index < lines.size && lines[index].trim().startsWith(">")) {
                    quote.add(lines[index].trim().removePrefix(">").removePrefix(" "))
                    index++
                }
                val first = quote.firstOrNull().orEmpty()
                val alert = Regex("""^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)]\s*(.*)$""", RegexOption.IGNORE_CASE).find(first)
                if (alert != null) {
                    val text = buildString {
                        append(alert.groupValues[2])
                        quote.drop(1).forEach { if (it.isNotBlank()) append(' ').append(it.trim()) }
                    }
                    blocks.add(MdBlock.Alert(alert.groupValues[1].uppercase(), text))
                } else {
                    blocks.add(MdBlock.Quote(quote.joinToString("\n").trim()))
                }
            }
            listMatch(trimmed) != null -> {
                val match = listMatch(trimmed)!!
                val indent = raw.takeWhile { it == ' ' }.length
                val depth = (indent / 2).coerceIn(0, 4)
                val ordered = match.groupValues[1].first().isDigit()
                val number = if (ordered) match.groupValues[1].dropLast(1).toIntOrNull() ?: 1 else 1
                var text = match.groupValues[2].trim()
                var checked: Boolean? = null
                val task = Regex("""^\[([ xX])]\s+(.*)$""").find(text)
                if (task != null) {
                    checked = task.groupValues[1].equals("x", true)
                    text = task.groupValues[2]
                }
                index++
                while (index < lines.size && lines[index].isNotBlank() && lines[index].startsWith("  ") && !isMarkdownBlockStart(lines, index)) {
                    text += " " + lines[index].trim()
                    index++
                }
                blocks.add(MdBlock.Bullet(text, ordered, number, depth, checked))
            }
            imageSpecs(resolveReferences(trimmed, references)).isNotEmpty() && isOnlyImages(trimmed) -> {
                val images = imageSpecs(resolveReferences(trimmed, references))
                images.filterNot { isBadge(it.url) }.forEach { blocks.add(MdBlock.Image(it.url, it.alt, it.width)) }
                index++
            }
            else -> {
                val paragraph = StringBuilder()
                var hardBreak = false
                // Consume at least one line. Otherwise a line that looks like a
                // block start to isMarkdownBlockStart but was not handled above
                // would leave index unchanged and spin forever.
                while (index < lines.size && lines[index].isNotBlank() &&
                    (paragraph.isEmpty() || !isMarkdownBlockStart(lines, index))
                ) {
                    val source = lines[index]
                    if (paragraph.isNotEmpty()) paragraph.append(if (hardBreak) '\n' else ' ')
                    paragraph.append(source.trim().trimEnd('\\'))
                    hardBreak = source.endsWith("  ") || source.endsWith("\\")
                    index++
                }
                addRichText(resolveReferences(paragraph.toString(), references), blocks)
            }
        }
        // Defensive: a README is untrusted input, and a future branch that
        // forgets to advance the cursor must not hang the UI thread.
        if (index == startIndex) index++
    }
    return blocks
}

private fun listMatch(text: String): MatchResult? = Regex("""^([-+*]|\d+[.)])\s+(.*)$""").find(text)

private fun isMarkdownBlockStart(lines: List<String>, index: Int): Boolean {
    val line = lines[index].trim()
    if (line.isBlank()) return true
    if (line.startsWith("```") || line.startsWith("~~~")) return true
    if (Regex("^#{1,6}(\\s|$)").containsMatchIn(line)) return true
    if (line.startsWith(">") || line.startsWith("<details") || line.startsWith("<table")) return true
    if (line.startsWith("<img") || line.startsWith("<p ") || line.startsWith("<div") || line.startsWith("<picture")) return true
    if (listMatch(line) != null) return true
    if (isRule(line)) return true
    if (isTable(lines, index)) return true
    if (imageSpecs(line).isNotEmpty() && isOnlyImages(line)) return true
    return false
}

private fun isRule(line: String): Boolean {
    val compact = line.replace(" ", "")
    return compact.length >= 3 && (compact.all { it == '-' } || compact.all { it == '*' } || compact.all { it == '_' })
}

private fun isTable(lines: List<String>, index: Int): Boolean {
    if (index + 1 >= lines.size) return false
    val header = lines[index].trim()
    if (!header.contains('|')) return false
    val separator = lines[index + 1].trim().trim('|')
    if (separator.isBlank()) return false
    return separator.split('|').all { cell -> cell.trim().matches(Regex("^:?-{1,}:?$")) }
}

private fun splitTableRow(raw: String): List<String> {
    val content = raw.trim().trim('|')
    val cells = mutableListOf<String>()
    val current = StringBuilder()
    var escaped = false
    content.forEach { char ->
        when {
            escaped -> { current.append(char); escaped = false }
            char == '\\' -> { current.append(char); escaped = true }
            char == '|' -> { cells.add(current.toString().trim()); current.clear() }
            else -> current.append(char)
        }
    }
    cells.add(current.toString().trim())
    return cells
}

private fun addRichText(text: String, blocks: MutableList<MdBlock>) {
    // HTML images disappear when tags are stripped, so collect them first.
    htmlImageSpecs(text).filterNot { isBadge(it.url) }.forEach { blocks.add(MdBlock.Image(it.url, it.alt, it.width)) }

    val normalized = transformOutsideCode(text) { htmlInlineToMarkdown(it) }.trim()
    if (normalized.isBlank()) return
    if (MarkdownImage.find(normalized) == null) {
        blocks.add(MdBlock.Paragraph(normalized))
        return
    }

    var cursor = 0
    MarkdownImage.findAll(normalized).forEach { match ->
        val before = normalized.substring(cursor, match.range.first).trim()
        if (before.isNotBlank()) blocks.add(MdBlock.Paragraph(before))
        val url = match.groupValues[2]
        val alt = match.groupValues[1]
        if (!isBadge(url)) blocks.add(MdBlock.Image(url, alt))
        cursor = match.range.last + 1
    }
    val rest = normalized.substring(cursor).trim()
    if (rest.isNotBlank()) blocks.add(MdBlock.Paragraph(rest))
}

private fun addHtmlBlock(html: String, blocks: MutableList<MdBlock>) {
    val images = htmlImageSpecs(html)
    if (images.isNotEmpty()) {
        images.filterNot { isBadge(it.url) }.forEach { blocks.add(MdBlock.Image(it.url, it.alt, it.width)) }
        // Keep only real text around the images, not empty <a> wrappers.
        val text = htmlInlineToMarkdown(html).replace("[]()", "").trim()
        if (text.isNotBlank()) addRichText(text, blocks)
    } else {
        addRichText(html, blocks)
    }
}

private fun addHtmlTable(html: String, blocks: MutableList<MdBlock>) {
    val rows = Regex("""<tr[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .findAll(html)
        .map { row ->
            Regex("""<t[dh][^>]*>(.*?)</t[dh]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .findAll(row.groupValues[1])
                .map { htmlInlineToMarkdown(it.groupValues[1]).trim() }
                .toList()
        }
        .filter { it.isNotEmpty() }
        .toList()
    if (rows.isNotEmpty()) {
        blocks.add(MdBlock.Table(rows.first(), rows.drop(1), List(rows.first().size) { TextAlign.Start }))
    }
}

private val MarkdownImage = Regex("""!\[([^\]]*)]\(\s*<?([^)\s>]+)>?(?:\s+["'][^"']*["'])?\s*\)""")
private val HtmlImage = Regex("""<img\b[^>]*?\bsrc\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
private val HtmlSource = Regex("""<source\b[^>]*?\bsrcset\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

private fun imageSpecs(text: String): List<ImageSpec> {
    val fromMarkdown = MarkdownImage.findAll(text).map { ImageSpec(it.groupValues[2], it.groupValues[1]) }.toList()
    val fromHtml = htmlImageSpecs(text)
    return fromMarkdown + fromHtml
}

private fun htmlImageSpecs(html: String): List<ImageSpec> {
    val direct = HtmlImage.findAll(html).map {
        ImageSpec(it.groupValues[1], htmlAttribute(it.value, "alt").orEmpty(), imageWidth(it.value))
    }.toList()
    if (direct.isNotEmpty()) return direct
    return HtmlSource.findAll(html).map { match ->
        ImageSpec(match.groupValues[1].substringBefore(' ').substringBefore(','), "", null)
    }.toList()
}

private fun imageWidth(tag: String): Int? =
    htmlAttribute(tag, "width")?.filter { it.isDigit() }?.toIntOrNull()

private fun isOnlyImages(text: String): Boolean {
    val stripped = MarkdownImage.replace(text, "").replace(HtmlImage, "").trim()
    return stripped.isBlank()
}

private fun resolveReferences(text: String, references: Map<String, String>): String {
    if (references.isEmpty()) return text
    var result = Regex("""!\[([^\]]*)]\[([^\]]*)]""").replace(text) { match ->
        val id = (if (match.groupValues[2].isBlank()) match.groupValues[1] else match.groupValues[2]).trim().lowercase()
        references[id]?.let { "![" + match.groupValues[1] + "](" + it + ")" } ?: match.value
    }
    result = Regex("""\[([^\]]+)]\[([^\]]*)]""").replace(result) { match ->
        val id = (if (match.groupValues[2].isBlank()) match.groupValues[1] else match.groupValues[2]).trim().lowercase()
        references[id]?.let { "[" + match.groupValues[1] + "](" + it + ")" } ?: match.value
    }
    result = Regex("""(?<!!)\[([^\]]+)](?!\(|\[)""").replace(result) { match ->
        references[match.groupValues[1].trim().lowercase()]?.let { "[" + match.groupValues[1] + "](" + it + ")" } ?: match.value
    }
    return result
}

private fun htmlInlineToMarkdown(raw: String): String {
    var text = raw
    text = text.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
    text = text.replace(Regex("""<((?:https?://|mailto:)[^>\s]+)>""", RegexOption.IGNORE_CASE)) { match ->
        val target = match.groupValues[1]
        "[" + target + "](" + target + ")"
    }
    text = text.replace(Regex("""<a\b[^>]*?href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
        "[" + it.groupValues[2] + "](" + it.groupValues[1] + ")"
    }
    text = text.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("""</?(strong|b)>""", RegexOption.IGNORE_CASE), "**")
    text = text.replace(Regex("""</?(em|i)>""", RegexOption.IGNORE_CASE), "*")
    text = text.replace(Regex("""</?(code|kbd)>""", RegexOption.IGNORE_CASE), "`")
    text = text.replace(Regex("""</?(del|s|strike)>""", RegexOption.IGNORE_CASE), "~~")
    text = text.replace(Regex("""</?(p|div|section|center|h[1-6]|ul|ol|table|thead|tbody|tr|td|th|picture|source|summary|details)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("""<li[^>]*>""", RegexOption.IGNORE_CASE), "\n- ")
    text = text.replace(Regex("""<[^>]+>"""), "")
    return decodeEntities(text)
}

private fun stripTags(text: String): String = htmlInlineToMarkdown(text)

private fun decodeEntities(raw: String): String {
    val named = mapOf(
        "nbsp" to "\u00A0", "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
        "mdash" to "—", "ndash" to "–", "hellip" to "…", "copy" to "©", "reg" to "®", "trade" to "™",
        "times" to "×", "rarr" to "→", "larr" to "←", "uarr" to "↑", "darr" to "↓", "check" to "✓",
        "star" to "★", "hearts" to "♥", "laquo" to "«", "raquo" to "»", "bull" to "•", "middot" to "·",
    )
    return Regex("""&(#x?[0-9a-fA-F]+|[a-zA-Z]+);""").replace(raw) { match ->
        val token = match.groupValues[1]
        when {
            token.startsWith("#x", true) -> token.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: match.value
            token.startsWith("#") -> token.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: match.value
            else -> named[token.lowercase()] ?: match.value
        }
    }
}

private val Emoji = mapOf(
    ":rocket:" to "🚀", ":sparkles:" to "✨", ":tada:" to "🎉", ":fire:" to "🔥", ":star:" to "⭐",
    ":star2:" to "🌟", ":heart:" to "❤️", ":hearts:" to "♥️", ":heart_eyes:" to "😍", ":wave:" to "👋",
    ":thumbsup:" to "👍", ":+1:" to "👍", ":thumbsdown:" to "👎", ":clap:" to "👏", ":pray:" to "🙏",
    ":eyes:" to "👀", ":bulb:" to "💡", ":zap:" to "⚡", ":boom:" to "💥", ":100:" to "💯",
    ":white_check_mark:" to "✅", ":heavy_check_mark:" to "✔️", ":x:" to "❌", ":warning:" to "⚠️",
    ":construction:" to "🚧", ":hammer:" to "🔨", ":wrench:" to "🔧", ":gear:" to "⚙️", ":package:" to "📦",
    ":computer:" to "💻", ":phone:" to "📱", ":art:" to "🎨", ":book:" to "📖", ":books:" to "📚",
    ":memo:" to "📝", ":link:" to "🔗", ":lock:" to "🔒", ":key:" to "🔑", ":shield:" to "🛡️",
    ":bug:" to "🐛", ":test_tube:" to "🧪", ":mag:" to "🔍", ":chart_with_upwards_trend:" to "📈",
    ":globe_with_meridians:" to "🌐", ":earth_africa:" to "🌍", ":sunny:" to "☀️", ":moon:" to "🌙",
    ":seedling:" to "🌱", ":herb:" to "🌿", ":cherry_blossom:" to "🌸", ":rose:" to "🌹", ":tulip:" to "🌷",
    ":coffee:" to "☕", ":beer:" to "🍺", ":cake:" to "🍰", ":gift:" to "🎁", ":crown:" to "👑",
    ":dizzy:" to "💫", ":rainbow:" to "🌈", ":cloud:" to "☁️", ":zap:" to "⚡",
)

private fun emojis(text: String): String = Regex(""":[a-z0-9_+-]+:""", RegexOption.IGNORE_CASE).replace(text) {
    Emoji[it.value.lowercase()] ?: it.value
}

private fun isBadge(url: String): Boolean {
    val lower = url.lowercase()
    return lower.contains("shields.io") ||
        lower.contains("badgen.net") ||
        lower.contains("badge.fury.io") ||
        lower.contains("badge") && (lower.contains("github.com") || lower.contains(".svg")) ||
        lower.contains("trendshift") ||
        lower.contains("contrib.rocks")
}

internal fun resolveUrl(url: String, baseUrl: String): String {
    if (url.startsWith("http://") || url.startsWith("https://")) return url
    if (url.startsWith("//")) return "https:" + url
    if (url.startsWith("data:")) return url
    if (url.startsWith("/")) return "https://raw.githubusercontent.com" + url
    if (baseUrl.isBlank()) return url
    // Resolve relative paths (including ../ segments) against the README so
    // images stored in sibling folders still render.
    val base = baseUrl.trimEnd('/')
    val relative = url.substringBefore('#').substringBefore('?')
    val suffix = url.removePrefix(relative)
    if (relative.startsWith("../") || relative.contains("/../")) {
        val stack = base.split('/').toMutableList()
        relative.split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> if (stack.size > 3) stack.removeAt(stack.lastIndex)
                else -> stack.add(part)
            }
        }
        return stack.joinToString("/") + suffix
    }
    return base + "/" + relative.removePrefix("./") + suffix
}
