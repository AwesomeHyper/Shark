package com.shark.kty

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
internal sealed interface MdBlock {
    @Immutable
    data class Heading(val level: Int, val text: String) : MdBlock

    @Immutable
    data class Paragraph(val text: String) : MdBlock

    @Immutable
    data class ListItem(val marker: String, val text: String) : MdBlock

    @Immutable
    data class Callout(val text: String) : MdBlock

    @Immutable
    data class Code(val text: String) : MdBlock

    @Immutable
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
}

internal object ManualRepository {
    @Volatile
    private var cachedBlocks: List<MdBlock>? = null

    fun peekCached(): List<MdBlock>? = cachedBlocks

    suspend fun load(context: Context): List<MdBlock> = cachedBlocks ?: withContext(Dispatchers.IO) {
        cachedBlocks ?: runCatching {
            context.assets.open("manual.md").bufferedReader().use { it.readText() }
        }.getOrElse { "# 使用手册\n\n手册内容读取失败。" }
            .let(::parseManualMarkdown)
            .also { cachedBlocks = it }
    }
}

private val orderedItem = Regex("""^(\d+)\.\s+(.*)$""")
private val tableSeparatorCell = Regex("""^:?-{3,}:?$""")

internal fun parseManualMarkdown(source: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val paragraph = StringBuilder()
    val lines = source.lines()

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paragraph.toString().trim())
            paragraph.clear()
        }
    }

    fun splitRow(line: String): List<String> =
        line.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

    fun isTableRow(line: String): Boolean = line.trimStart().startsWith("|")

    var index = 0
    while (index < lines.size) {
        val line = lines[index].trimEnd()
        val ordered = orderedItem.find(line)
        when {
            line.isBlank() -> {
                flushParagraph()
                index++
            }
            line.trimStart().startsWith("```") -> {
                flushParagraph()
                index++
                val code = StringBuilder()
                while (index < lines.size && !lines[index].trimStart().startsWith("```")) {
                    if (code.isNotEmpty()) code.append('\n')
                    code.append(lines[index].trimEnd())
                    index++
                }
                if (index < lines.size) index++
                blocks += MdBlock.Code(code.toString())
            }
            line.trimStart().startsWith(">") -> {
                flushParagraph()
                val quoted = mutableListOf<String>()
                while (index < lines.size && lines[index].trimStart().startsWith(">")) {
                    quoted += lines[index].trimStart().removePrefix(">").trim()
                    index++
                }
                blocks += MdBlock.Callout(quoted.joinToString("\n").trim())
            }
            isTableRow(line) -> {
                flushParagraph()
                val rows = mutableListOf<List<String>>()
                while (index < lines.size && isTableRow(lines[index])) {
                    rows += splitRow(lines[index])
                    index++
                }
                val hasHeader = rows.size >= 2 && rows[1].isNotEmpty() &&
                    rows[1].all { tableSeparatorCell.matches(it) }
                if (hasHeader) {
                    blocks += MdBlock.Table(rows.first(), rows.drop(2))
                } else {
                    blocks += MdBlock.Table(emptyList(), rows)
                }
            }
            line.startsWith("### ") -> {
                flushParagraph()
                blocks += MdBlock.Heading(3, line.removePrefix("### ").trim())
                index++
            }
            line.startsWith("## ") -> {
                flushParagraph()
                blocks += MdBlock.Heading(2, line.removePrefix("## ").trim())
                index++
            }
            line.startsWith("# ") -> {
                flushParagraph()
                blocks += MdBlock.Heading(1, line.removePrefix("# ").trim())
                index++
            }
            line.startsWith("- ") || line.startsWith("* ") -> {
                flushParagraph()
                blocks += MdBlock.ListItem("•", line.substring(2).trim())
                index++
            }
            ordered != null -> {
                flushParagraph()
                blocks += MdBlock.ListItem("${ordered.groupValues[1]}.", ordered.groupValues[2].trim())
                index++
            }
            else -> {
                if (paragraph.isNotEmpty()) paragraph.append(' ')
                paragraph.append(line.trim())
                index++
            }
        }
    }
    flushParagraph()
    return blocks
}

internal fun markdownInline(text: String, codeBackground: Color): AnnotatedString =
    buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                            append(text.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = codeBackground
                            )
                        ) {
                            append(text.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                else -> {
                    var j = i + 1
                    while (j < text.length && !text.startsWith("**", j) && text[j] != '`') j++
                    append(text.substring(i, j))
                    i = j
                }
            }
        }
    }

/* COUI Text 只接受纯文本；带 SpanStyle 的 Markdown 片段使用 Foundation BasicText，
 * 并复用 COUI 的排版角色与主题色。 */
@Composable
private fun MdText(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color)
    )
}

@Composable
private fun MdInlineText(
    raw: String,
    codeBackground: Color,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val annotated = remember(raw, codeBackground) { markdownInline(raw, codeBackground) }
    BasicText(
        text = annotated,
        modifier = modifier,
        style = style.copy(color = color)
    )
}

@Composable
private fun MdHeading(block: MdBlock.Heading, codeBackground: Color) {
    val scheme = CouiTheme.colorScheme
    val colors = CouiPageDefaults.themeColors()
    val body = CouiTheme.typography.body
    if (block.level == 1) {
        Column {
            MdInlineText(
                raw = block.text,
                codeBackground = codeBackground,
                style = body.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 38.sp
                ),
                color = scheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Divider(startIndent = 0.dp, endIndent = 0.dp, color = colors.divider)
        }
    } else {
        MdInlineText(
            raw = block.text,
            codeBackground = codeBackground,
            style = body.copy(
                fontSize = if (block.level == 2) 22.sp else 18.sp,
                lineHeight = if (block.level == 2) 30.sp else 26.sp,
                fontWeight = if (block.level == 2) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = scheme.onSurface,
            modifier = Modifier.padding(top = if (block.level == 2) 16.dp else 10.dp)
        )
    }
}

@Composable
private fun MdCallout(block: MdBlock.Callout, codeBackground: Color) {
    val scheme = CouiTheme.colorScheme
    val accent = scheme.accent
    val body = CouiTheme.typography.body
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(16.dp, 2f))
            .background(accent.copy(alpha = if (CouiTheme.isDark) 0.14f else 0.08f))
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )
        MdInlineText(
            raw = block.text,
            codeBackground = codeBackground,
            style = body.copy(lineHeight = 24.sp),
            color = scheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun MdCode(block: MdBlock.Code) {
    val scheme = CouiTheme.colorScheme
    val colors = CouiPageDefaults.themeColors()
    val codeStyle = CouiTheme.typography.body.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        color = scheme.onSurface
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(16.dp, 2f))
            .background(colors.card)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            BasicText(text = block.text, style = codeStyle)
        }
    }
}

@Composable
private fun MdTable(block: MdBlock.Table, codeBackground: Color) {
    val scheme = CouiTheme.colorScheme
    val colors = CouiPageDefaults.themeColors()
    val border = colors.divider
    val body = CouiTheme.typography.body
    val weights = remember(block) {
        val columnCount = maxOf(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0)
        (0 until columnCount).map { column ->
            val longest = (listOf(block.headers) + block.rows)
                .mapNotNull { it.getOrNull(column) }
                .maxOfOrNull { it.length } ?: 6
            longest.coerceIn(8, 40).toFloat()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(16.dp, 2f))
            .background(colors.card)
    ) {
        if (block.headers.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.onSurface.copy(alpha = 0.04f))
            ) {
                block.headers.forEachIndexed { column, header ->
                    MdInlineText(
                        raw = header,
                        codeBackground = codeBackground,
                        style = body.copy(
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = scheme.onSurface,
                        modifier = Modifier
                            .weight(weights.getOrElse(column) { 1f })
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
            Divider(startIndent = 0.dp, endIndent = 0.dp, color = border)
        }
        block.rows.forEachIndexed { rowIndex, row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEachIndexed { column, cell ->
                    MdInlineText(
                        raw = cell,
                        codeBackground = codeBackground,
                        style = body.copy(fontSize = 14.sp, lineHeight = 21.sp),
                        color = scheme.onSurface,
                        modifier = Modifier
                            .weight(weights.getOrElse(column) { 1f })
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
            if (rowIndex != block.rows.lastIndex) {
                Divider(startIndent = 0.dp, endIndent = 0.dp, color = border)
            }
        }
    }
}

@Composable
internal fun MdBlockView(block: MdBlock, codeBackground: Color) {
    val scheme = CouiTheme.colorScheme
    val body = CouiTheme.typography.body
    when (block) {
        is MdBlock.Heading -> MdHeading(block, codeBackground)
        is MdBlock.Paragraph -> MdInlineText(
            raw = block.text,
            codeBackground = codeBackground,
            style = body.copy(lineHeight = 24.sp),
            color = scheme.onSurface
        )
        is MdBlock.ListItem -> Row(modifier = Modifier.padding(start = 2.dp)) {
            MdText(
                text = AnnotatedString(block.marker),
                style = body.copy(lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
                color = scheme.accent,
                modifier = Modifier.width(24.dp)
            )
            MdInlineText(
                raw = block.text,
                codeBackground = codeBackground,
                style = body.copy(lineHeight = 24.sp),
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        is MdBlock.Callout -> MdCallout(block, codeBackground)
        is MdBlock.Code -> MdCode(block)
        is MdBlock.Table -> MdTable(block, codeBackground)
    }
}
