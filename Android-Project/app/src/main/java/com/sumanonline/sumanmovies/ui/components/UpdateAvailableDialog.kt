package com.sumanonline.sumanmovies.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.data.remote.update.AppUpdateInfo
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

private sealed interface ReleaseNoteBlock {
    data class Heading(val text: String, val level: Int) : ReleaseNoteBlock
    data class Bullet(val text: String, val indentLevel: Int) : ReleaseNoteBlock
    data class Paragraph(val text: String) : ReleaseNoteBlock
    data object Divider : ReleaseNoteBlock
}

private fun parseReleaseNotesBlocks(raw: String): List<ReleaseNoteBlock> {
    val blocks = mutableListOf<ReleaseNoteBlock>()
    val lines = raw.replace("\r\n", "\n").split("\n")
    val tableAlignRegex = Regex("""^\|?(\s*:?-{2,}:?\s*\|)+\s*$""")

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) continue

        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            if (blocks.isNotEmpty() && blocks.last() !is ReleaseNoteBlock.Divider) {
                blocks.add(ReleaseNoteBlock.Divider)
            }
            continue
        }

        if (tableAlignRegex.matches(trimmed)) {
            continue
        }

        if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
            val cells = trimmed.trim('|').split("|").map { it.trim() }.filter { it.isNotEmpty() }
            if (cells.isNotEmpty()) {
                val formatted = cells.joinToString(" • ")
                blocks.add(ReleaseNoteBlock.Bullet(formatted, indentLevel = 0))
            }
            continue
        }

        val headingMatch = Regex("""^(#{1,4})\s+(.+)$""").find(trimmed)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length
            val headingText = headingMatch.groupValues[2].trim()
            blocks.add(ReleaseNoteBlock.Heading(headingText, level))
            continue
        }

        val leadingSpaces = rawLine.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
        val bulletMatch = Regex("""^(?:[-*]|\d+\.)\s+(.+)$""").find(trimmed)
        if (bulletMatch != null) {
            val indentLevel = if (leadingSpaces >= 2) 1 else 0
            blocks.add(ReleaseNoteBlock.Bullet(bulletMatch.groupValues[1].trim(), indentLevel))
            continue
        }

        blocks.add(ReleaseNoteBlock.Paragraph(trimmed))
    }

    while (blocks.isNotEmpty() && blocks.first() is ReleaseNoteBlock.Divider) {
        blocks.removeAt(0)
    }
    while (blocks.isNotEmpty() && blocks.last() is ReleaseNoteBlock.Divider) {
        blocks.removeAt(blocks.size - 1)
    }

    return blocks
}

private fun formatInlineMarkdown(
    text: String,
    boldColor: Color,
    codeColor: Color
): AnnotatedString {
    val cleanedLinks = text.replace(Regex("""\[([^\]]+)\]\([^)]+\)"""), "$1")
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|`[^`]+`)""")

    return buildAnnotatedString {
        var lastIndex = 0
        for (match in tokenRegex.findAll(cleanedLinks)) {
            if (match.range.first > lastIndex) {
                append(cleanedLinks.substring(lastIndex, match.range.first))
            }
            val token = match.value
            if (token.startsWith("**") && token.endsWith("**") && token.length > 4) {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor))
                append(token.substring(2, token.length - 2))
                pop()
            } else if (token.startsWith("`") && token.endsWith("`") && token.length > 2) {
                pushStyle(SpanStyle(fontWeight = FontWeight.Medium, color = codeColor))
                append(token.substring(1, token.length - 1))
                pop()
            } else {
                append(token)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < cleanedLinks.length) {
            append(cleanedLinks.substring(lastIndex))
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    info: AppUpdateInfo,
    accent: Color,
    onDismiss: () -> Unit,
    onDownloadNow: () -> Unit
) {
    val blocks = remember(info.releaseNotes) {
        parseReleaseNotesBlocks(info.releaseNotes)
    }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Update Available!",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "A new release of SumanMovies is available on GitHub.",
                    color = TextSecondary,
                    fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Latest: v${info.latestVersion}  (Current: v${info.currentVersion})",
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )

                if (blocks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgDark.copy(alpha = 0.55f))
                            .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            blocks.forEach { block ->
                                when (block) {
                                    is ReleaseNoteBlock.Heading -> {
                                        Text(
                                            text = formatInlineMarkdown(block.text, TextPrimary, accent),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (block.level <= 2) 13.sp else 12.5.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                    is ReleaseNoteBlock.Bullet -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = if (block.indentLevel > 0) 12.dp else 0.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = if (block.indentLevel > 0) "◦" else "•",
                                                color = accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = formatInlineMarkdown(block.text, TextPrimary, accent),
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    is ReleaseNoteBlock.Paragraph -> {
                                        Text(
                                            text = formatInlineMarkdown(block.text, TextPrimary, accent),
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                    ReleaseNoteBlock.Divider -> {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 2.dp),
                                            color = BorderDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadNow,
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text("Download now", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, BorderDark)
            ) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = CardElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary
    )
}
