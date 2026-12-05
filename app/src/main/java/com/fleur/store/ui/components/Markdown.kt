package com.fleur.store.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val text: String, val ordered: Boolean, val number: Int) : MdBlock
    data class Code(val code: String, val language: String) : MdBlock
    data class Image(val url: String, val alt: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Table(val rows: List<List<String>>) : MdBlock
    data object Rule : MdBlock
}

@Composable
fun MarkdownView(
    markdown: String,
    baseUrl: String = "",
    onLink: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    Column(modifier.fillMaxWidth()) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineMedium
                        2 -> MaterialTheme.typography.headlineSmall
                        3 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                    }
                    Text(
                        inlineAnnotated(block.text, MaterialTheme.colorScheme, onLink),
                        style = style,
                        modifier = Modifier.padding(top = if (block.level <= 2) 14.dp else 10.dp, bottom = 4.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                is MdBlock.Paragraph -> {
                    InlineMarkdown(block.text, MaterialTheme.typography.bodyLarge, onLink, Modifier.padding(vertical = 3.dp))
                }
                is MdBlock.Bullet -> {
                    Row(Modifier.padding(vertical = 2.dp, horizontal = 2.dp)) {
                        Text(
                            if (block.ordered) "${block.number}." else "•",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.widthIn(min = 20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        InlineMarkdown(block.text, MaterialTheme.typography.bodyLarge, onLink)
                    }
                }
                is MdBlock.Code -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    ) {
                        Text(
                            block.code.trimEnd(),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                            ),
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                        )
                    }
                }
                is MdBlock.Image -> {
                    AsyncImage(
                        model = resolveUrl(block.url, baseUrl),
                        contentDescription = block.alt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
                is MdBlock.Quote -> {
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(42.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        InlineMarkdown(
                            block.text,
                            MaterialTheme.typography.bodyMedium,
                            onLink,
                            Modifier.weight(1f),
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is MdBlock.Table -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        block.rows.forEachIndexed { index, row ->
                            Row {
                                row.forEach { cell ->
                                    Text(
                                        cell,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.widthIn(min = 90.dp).padding(8.dp),
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                            if (index == 0) HorizontalDivider()
                        }
                    }
                }
                MdBlock.Rule -> HorizontalDivider(Modifier.padding(vertical = 10.dp))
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
) {
    val primary = MaterialTheme.colorScheme.primary
    val annotated = remember(text, primary) { androidInline(text, primary) }
    ClickableText(
        text = annotated,
        style = style.copy(color = color),
        modifier = modifier,
        onClick = { offset ->
            annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { onLink(it.item) }
        },
    )
}

@Composable
private fun inlineAnnotated(text: String, colors: androidx.compose.material3.ColorScheme, onLink: (String) -> Unit): AnnotatedString {
    return remember(text, colors.primary) { androidInline(text, colors.primary) }
}

private fun androidInline(text: String, linkColor: Color): AnnotatedString {
    val plain = stripTags(text)
    val pattern = Regex("""\[([^\]]+)\]\(([^)\s]+)(?:\s+"[^"]*")?\)|\*\*([^*]+)\*\*|__([^_]+)__|`([^`]+)`|\*([^*]+)\*""")
    return buildAnnotatedString {
        var cursor = 0
        pattern.findAll(plain).forEach { match ->
            if (match.range.first > cursor) append(plain.substring(cursor, match.range.first))
            val link = match.groups[1]?.value
            val url = match.groups[2]?.value
            val bold = match.groups[3]?.value ?: match.groups[4]?.value
            val code = match.groups[5]?.value
            val italic = match.groups[6]?.value
            when {
                link != null && url != null -> {
                    pushStringAnnotation("URL", url)
                    withStyle(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium)) { append(link) }
                    pop()
                }
                bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                code != null -> withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = linkColor.copy(alpha = 0.10f),
                    ),
                ) { append(code) }
                italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
            }
            cursor = match.range.last + 1
        }
        if (cursor < plain.length) append(plain.substring(cursor))
    }
}

private fun parseMarkdown(markdown: String): List<MdBlock> {
    val lines = markdown.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MdBlock>()
    var index = 0
    while (index < lines.size) {
        val raw = lines[index]
        val line = raw.trimEnd()
        val trimmed = line.trim()
        when {
            trimmed.startsWith("```") -> {
                val language = trimmed.removePrefix("```").trim()
                val body = StringBuilder()
                index++
                while (index < lines.size && !lines[index].trim().startsWith("```")) {
                    body.appendLine(lines[index])
                    index++
                }
                blocks.add(MdBlock.Code(body.toString(), language))
                index++
            }
            trimmed.isEmpty() -> index++
            trimmed.startsWith("#") -> {
                val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 6)
                blocks.add(MdBlock.Heading(level, trimmed.drop(level).trim()))
                index++
            }
            trimmed.matches(Regex("^!\\[[^\\]]*\\]\\([^)]+\\)$")) -> {
                val match = Regex("^!\\[([^\\]]*)\\]\\(([^)]+)\\)$").find(trimmed)
                val url = match?.groupValues?.get(2)
                val alt = match?.groupValues?.get(1).orEmpty()
                if (url != null && !isBadge(url)) blocks.add(MdBlock.Image(url, alt))
                index++
            }
            trimmed.startsWith("<img") -> {
                val match = Regex("""src=["']([^"']+)["']""").find(trimmed)
                val url = match?.groupValues?.get(1)
                if (url != null && !isBadge(url)) blocks.add(MdBlock.Image(url, ""))
                index++
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") -> {
                blocks.add(MdBlock.Bullet(trimmed.drop(2).trim(), false, 0))
                index++
            }
            Regex("^\\d+[.)]\\s+.*").matches(trimmed) -> {
                val number = trimmed.takeWhile { it.isDigit() }.toIntOrNull() ?: 1
                blocks.add(MdBlock.Bullet(trimmed.dropWhile { it.isDigit() }.drop(1).trim(), true, number))
                index++
            }
            trimmed.startsWith(">") -> {
                blocks.add(MdBlock.Quote(trimmed.removePrefix(">").trim()))
                index++
            }
            trimmed.matches(Regex("^[-*_]{3,}$")) -> {
                blocks.add(MdBlock.Rule)
                index++
            }
            trimmed.startsWith("|") -> {
                val rows = mutableListOf<List<String>>()
                while (index < lines.size && lines[index].trim().startsWith("|")) {
                    val cells = lines[index].trim().trim('|').split("|").map { it.trim() }
                    if (cells.none { cell -> cell.matches(Regex("^:?-{2,}:?$")) }) rows.add(cells)
                    index++
                }
                if (rows.isNotEmpty()) blocks.add(MdBlock.Table(rows))
            }
            else -> {
                val paragraph = StringBuilder(trimmed)
                index++
                while (index < lines.size) {
                    val next = lines[index].trim()
                    if (next.isEmpty() || next.startsWith("#") || next.startsWith("```") ||
                        next.startsWith("- ") || next.startsWith("* ") || next.startsWith(">") ||
                        next.startsWith("|") || next.startsWith("![") || next.startsWith("<img")
                    ) break
                    paragraph.append(' ').append(next)
                    index++
                }
                blocks.add(MdBlock.Paragraph(stripTags(paragraph.toString())))
            }
        }
    }
    return blocks
}

private fun stripTags(text: String): String = text
    .replace(Regex("<[^>]+>"), "")
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .trim()

private fun isBadge(url: String): Boolean =
    url.contains("shields.io") || url.contains("badgen") || url.contains("badge") ||
        url.endsWith(".svg") || url.contains("trendshift") || url.contains("contrib.rocks")

private fun resolveUrl(url: String, baseUrl: String): String {
    if (url.startsWith("http://") || url.startsWith("https://")) return url
    if (url.startsWith("//")) return "https:$url"
    if (url.startsWith("/")) return "https://raw.githubusercontent.com$url"
    return if (baseUrl.isNotBlank()) baseUrl.trimEnd('/') + "/" + url.removePrefix("./") else url
}