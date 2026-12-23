package com.shark.kty

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManualMarkdownTest {
    @Test
    fun parseManualMarkdown_parsesBundledManual() {
        val manual = File("src/main/assets/manual.md")
        assertTrue(manual.isFile)
        val blocks = parseManualMarkdown(manual.readText())
        assertTrue(blocks.any { it is MdBlock.Heading && it.level == 1 })
        assertTrue(blocks.any { it is MdBlock.Heading && it.level == 2 })
        assertTrue(blocks.any { it is MdBlock.ListItem })
        assertTrue(blocks.any { it is MdBlock.Callout })
        assertTrue(blocks.any { it is MdBlock.Code })
        assertTrue(blocks.any { it is MdBlock.Table && it.headers.isNotEmpty() && it.rows.isNotEmpty() })
    }

    @Test
    fun markdownInline_appliesBoldAndCodeSpans() {
        val bg = Color(0x22000000)
        val annotated = markdownInline("Use **Stellar** with `com.shark.kty`.", bg)
        assertEquals("Use Stellar with com.shark.kty.", annotated.text)
        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.SemiBold })
        assertTrue(
            annotated.spanStyles.any {
                it.item.fontFamily == FontFamily.Monospace && it.item.background == bg
            },
        )
    }
}
