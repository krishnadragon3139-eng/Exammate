package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private sealed class TutorBlock {
    data class TextBlock(val text: String) : TutorBlock()
    data class CodeBlock(val language: String, val code: String) : TutorBlock()
}

/**
 * Lightweight Compose renderer for tutor explanations:
 * - Renders fenced ```code``` blocks inside clean rounded monospace cards
 * - Renders **bold**, *italic*, and inline `code` cleanly without raw markdown symbols
 * - Converts markdown table dividers cleanly into readable aligned rows
 */
@Composable
fun FormattedTutorText(
    markdown: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    codeBgColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseBlocks(markdown) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is TutorBlock.CodeBlock -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = block.code,
                            fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is TutorBlock.TextBlock -> {
                    val annotated = remember(block.text, textColor, codeBgColor) {
                        buildFormattedLineBlock(block.text, textColor, codeBgColor)
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

private fun parseBlocks(raw: String): List<TutorBlock> {
    val lines = raw.lines()
    val result = mutableListOf<TutorBlock>()
    val textBuf = mutableListOf<String>()
    val codeBuf = mutableListOf<String>()
    var inCode = false
    var lang = ""

    fun flushText() {
        val joined = textBuf.joinToString("\n").trimEnd()
        if (joined.isNotBlank()) result.add(TutorBlock.TextBlock(joined))
        textBuf.clear()
    }

    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                flushText()
                inCode = true
                lang = trimmed.removePrefix("```").trim()
                codeBuf.clear()
            } else {
                result.add(TutorBlock.CodeBlock(lang, codeBuf.joinToString("\n").trimEnd()))
                codeBuf.clear()
                inCode = false
                lang = ""
            }
        } else if (inCode) {
            codeBuf.add(line)
        } else {
            // Skip pure markdown table separator lines like |---|---|---|
            if (trimmed.startsWith("|") && trimmed.replace("|", "").replace("-", "").replace(":", "").isBlank()) {
                continue
            }
            val cleaned = if (trimmed.startsWith("#")) {
                "**${trimmed.trimStart('#', ' ')}**"
            } else if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                trimmed.trim('|').split("|").joinToString("  •  ") { it.trim() }
            } else {
                line
            }
            textBuf.add(cleaned)
        }
    }
    if (inCode && codeBuf.isNotEmpty()) {
        result.add(TutorBlock.CodeBlock(lang, codeBuf.joinToString("\n").trimEnd()))
    } else {
        flushText()
    }
    return result
}

private fun buildFormattedLineBlock(
    text: String,
    textColor: Color,
    codeBgColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textColor))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append('*')
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBgColor,
                            fontSize = 12.5.sp
                        )
                    )
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ') -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1 && !text.substring(i + 1, end).contains('\n')) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}
