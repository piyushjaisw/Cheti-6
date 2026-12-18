package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChetiTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String, val isStreamingOpen: Boolean) : MdBlock
    data class BulletItem(val indentLevel: Int, val text: String) : MdBlock
    data class OrderedItem(val number: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun ChetiMarkdown(
    markdown: String,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown, isStreaming) {
        parseMarkdownBlocks(markdown, isStreaming)
    }

    val cursorAlpha = if (isStreaming) {
        val transition = rememberInfiniteTransition(label = "stream_cursor")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cursor_alpha"
        )
        anim
    } else 0f

    val bodyFontSize = ChetiTheme.extended.messageFontSizeSp.sp
    val bodyLineHeight = (ChetiTheme.extended.messageFontSizeSp * 1.52f).sp
    val scaledBodyStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = bodyFontSize,
        lineHeight = bodyLineHeight
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            val isLast = index == blocks.lastIndex
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    InlineMarkdownText(
                        text = block.text,
                        style = style.copy(color = MaterialTheme.colorScheme.onBackground),
                        showCursor = isStreaming && isLast,
                        cursorAlpha = cursorAlpha,
                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 6.dp)
                    )
                }

                is MdBlock.Paragraph -> {
                    InlineMarkdownText(
                        text = block.text,
                        style = scaledBodyStyle,
                        showCursor = isStreaming && isLast,
                        cursorAlpha = cursorAlpha
                    )
                }

                is MdBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        isStreamingOpen = block.isStreamingOpen,
                        showCursor = isStreaming && isLast,
                        cursorAlpha = cursorAlpha
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 14).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = if (block.indentLevel == 0) "•" else "◦",
                            style = scaledBodyStyle.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        InlineMarkdownText(
                            text = block.text,
                            style = scaledBodyStyle,
                            showCursor = isStreaming && isLast,
                            cursorAlpha = cursorAlpha,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.OrderedItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        InlineMarkdownText(
                            text = block.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            showCursor = isStreaming && isLast,
                            cursorAlpha = cursorAlpha,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        InlineMarkdownText(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontStyle = FontStyle.Italic
                            ),
                            showCursor = isStreaming && isLast,
                            cursorAlpha = cursorAlpha,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                is MdBlock.Table -> {
                    MarkdownTable(headers = block.headers, rows = block.rows)
                }

                MdBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = ChetiTheme.extended.subtleBorder
                    )
                }
            }
        }

        if (isStreaming && blocks.isEmpty()) {
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(18.dp)
                    .alpha(cursorAlpha)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    isStreamingOpen: Boolean,
    showCursor: Boolean,
    cursorAlpha: Float
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    val extended = ChetiTheme.extended
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = extended.codeBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extended.codeHeaderBg)
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = language.ifBlank { "code" }.lowercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = Color(0xFFC8BEFF)
                        )
                    )
                    if (isStreamingOpen) {
                        Text(
                            text = "likh raha hoon...",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    }
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Code copy karo",
                        tint = if (copied) extended.success else Color(0xFFD6CEFA),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                val annotated = remember(code, language, showCursor, extended.codeText) {
                    CodeSyntaxHighlighter.highlight(
                        code = code,
                        language = language,
                        baseColor = extended.codeText,
                        showCursor = showCursor
                    )
                }
                Text(
                    text = annotated,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (extended.messageFontSizeSp - 1.5f).coerceAtLeast(11.5f).sp,
                        lineHeight = (extended.messageFontSizeSp * 1.32f).sp
                    )
                )
            }
        }
    }
}

@Composable
private fun MarkdownTable(
    headers: List<String>,
    rows: List<List<String>>
) {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (colCount == 0) return

    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
    ) {
        Column {
            Row(
                modifier = Modifier.background(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            ) {
                for (c in 0 until colCount) {
                    val cell = headers.getOrNull(c).orEmpty()
                    Text(
                        text = cell,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 220.dp)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
            HorizontalDivider(color = borderColor)
            rows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier.background(
                        if (rIdx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else Color.Transparent
                    )
                ) {
                    for (c in 0 until colCount) {
                        val cell = row.getOrNull(c).orEmpty()
                        InlineMarkdownText(
                            text = cell,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            showCursor = false,
                            cursorAlpha = 0f,
                            modifier = Modifier
                                .widthIn(min = 96.dp, max = 220.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                if (rIdx != rows.lastIndex) {
                    HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun InlineMarkdownText(
    text: String,
    style: TextStyle,
    showCursor: Boolean,
    cursorAlpha: Float,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val codeFg = MaterialTheme.colorScheme.primary
    val uriHandler = LocalUriHandler.current

    val annotated = remember(text, showCursor, cursorAlpha, primaryColor, codeBg, codeFg) {
        buildAnnotatedString {
            appendInlineMarkdown(
                input = text,
                linkColor = primaryColor,
                inlineCodeBg = codeBg,
                inlineCodeColor = codeFg,
                onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
            )
            if (showCursor) {
                withStyle(
                    SpanStyle(
                        color = primaryColor.copy(alpha = cursorAlpha),
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(" ▌")
                }
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        modifier = modifier
    )
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    input: String,
    linkColor: Color,
    inlineCodeBg: Color,
    inlineCodeColor: Color,
    onOpenUrl: (String) -> Unit
) {
    var i = 0
    val len = input.length
    while (i < len) {
        // Inline code: `...`
        if (input[i] == '`') {
            val end = input.indexOf('`', i + 1)
            if (end > i) {
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        background = inlineCodeBg,
                        color = inlineCodeColor
                    )
                ) {
                    append(" ")
                    append(input.substring(i + 1, end))
                    append(" ")
                }
                i = end + 1
                continue
            }
        }

        // Link: [text](url)
        if (input[i] == '[') {
            val closeBracket = input.indexOf(']', i + 1)
            if (closeBracket > i && closeBracket + 1 < len && input[closeBracket + 1] == '(') {
                val closeParen = input.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 1) {
                    val label = input.substring(i + 1, closeBracket)
                    val url = input.substring(closeBracket + 2, closeParen).trim()
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        val linkStyle = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        pushLink(
                            LinkAnnotation.Url(
                                url = url,
                                styles = linkStyle,
                                linkInteractionListener = { onOpenUrl(url) }
                            )
                        )
                        append(label)
                        pop()
                        i = closeParen + 1
                        continue
                    }
                }
            }
        }

        // Bold + Italic: ***...***
        if (input.startsWith("***", i)) {
            val end = input.indexOf("***", i + 3)
            if (end > i + 3) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    appendInlineMarkdown(
                        input.substring(i + 3, end),
                        linkColor,
                        inlineCodeBg,
                        inlineCodeColor,
                        onOpenUrl
                    )
                }
                i = end + 3
                continue
            }
        }

        // Bold: **...**
        if (input.startsWith("**", i)) {
            val end = input.indexOf("**", i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendInlineMarkdown(
                        input.substring(i + 2, end),
                        linkColor,
                        inlineCodeBg,
                        inlineCodeColor,
                        onOpenUrl
                    )
                }
                i = end + 2
                continue
            }
        }

        // Strikethrough: ~~...~~
        if (input.startsWith("~~", i)) {
            val end = input.indexOf("~~", i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    appendInlineMarkdown(
                        input.substring(i + 2, end),
                        linkColor,
                        inlineCodeBg,
                        inlineCodeColor,
                        onOpenUrl
                    )
                }
                i = end + 2
                continue
            }
        }

        // Italic: *...*
        if (input[i] == '*' && (i + 1 < len && input[i + 1] != ' ')) {
            val end = input.indexOf('*', i + 1)
            if (end > i + 1 && input[end - 1] != ' ') {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendInlineMarkdown(
                        input.substring(i + 1, end),
                        linkColor,
                        inlineCodeBg,
                        inlineCodeColor,
                        onOpenUrl
                    )
                }
                i = end + 1
                continue
            }
        }

        append(input[i])
        i++
    }
}

private fun parseMarkdownBlocks(raw: String, isStreaming: Boolean): List<MdBlock> {
    if (raw.isEmpty()) return emptyList()
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MdBlock>()
    val paragraphBuffer = StringBuilder()

    fun flushParagraph() {
        val text = paragraphBuffer.toString().trim()
        if (text.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(text))
        }
        paragraphBuffer.clear()
    }

    var idx = 0
    while (idx < lines.size) {
        val line = lines[idx]
        val trimmed = line.trim()

        // Fenced code block (handles unfinished streaming blocks too)
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            idx++
            var closed = false
            while (idx < lines.size) {
                if (lines[idx].trim().startsWith("```")) {
                    closed = true
                    idx++
                    break
                }
                codeLines.add(lines[idx])
                idx++
            }
            blocks.add(
                MdBlock.CodeBlock(
                    language = lang,
                    code = codeLines.joinToString("\n"),
                    isStreamingOpen = !closed && isStreaming
                )
            )
            continue
        }

        // Blank line
        if (trimmed.isEmpty()) {
            flushParagraph()
            idx++
            continue
        }

        // Horizontal rule
        if (trimmed.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))) {
            flushParagraph()
            blocks.add(MdBlock.Divider)
            idx++
            continue
        }

        // Heading
        val headingMatch = Regex("^(#{1,4})\\s+(.*)$").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            blocks.add(
                MdBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = headingMatch.groupValues[2].trim()
                )
            )
            idx++
            continue
        }

        // Markdown table (header + separator)
        if (trimmed.contains('|') && idx + 1 < lines.size) {
            val sep = lines[idx + 1].trim()
            if (sep.matches(Regex("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?$"))) {
                flushParagraph()
                val headers = parseTableRow(trimmed)
                idx += 2
                val rows = mutableListOf<List<String>>()
                while (idx < lines.size && lines[idx].trim().contains('|') && lines[idx].isNotBlank()) {
                    rows.add(parseTableRow(lines[idx].trim()))
                    idx++
                }
                blocks.add(MdBlock.Table(headers, rows))
                continue
            }
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (idx < lines.size && lines[idx].trim().startsWith(">")) {
                quoteLines.add(lines[idx].trim().removePrefix(">").trimStart())
                idx++
            }
            blocks.add(MdBlock.Quote(quoteLines.joinToString("\n")))
            continue
        }

        // Unordered list
        val bulletMatch = Regex("^(\\s*)[-*+]\\s+(.*)$").find(line)
        if (bulletMatch != null) {
            flushParagraph()
            val indentSpaces = bulletMatch.groupValues[1].length
            blocks.add(
                MdBlock.BulletItem(
                    indentLevel = if (indentSpaces >= 2) 1 else 0,
                    text = bulletMatch.groupValues[2].trim()
                )
            )
            idx++
            continue
        }

        // Ordered list
        val orderedMatch = Regex("^\\s*(\\d+)[.)]\\s+(.*)$").find(line)
        if (orderedMatch != null) {
            flushParagraph()
            blocks.add(
                MdBlock.OrderedItem(
                    number = orderedMatch.groupValues[1],
                    text = orderedMatch.groupValues[2].trim()
                )
            )
            idx++
            continue
        }

        // Regular paragraph line
        if (paragraphBuffer.isNotEmpty()) paragraphBuffer.append("\n")
        paragraphBuffer.append(line)
        idx++
    }

    flushParagraph()
    return blocks
}

private fun parseTableRow(line: String): List<String> {
    return line
        .trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split("|")
        .map { it.trim() }
}
