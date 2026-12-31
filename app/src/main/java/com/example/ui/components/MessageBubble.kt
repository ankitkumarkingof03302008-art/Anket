package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private sealed interface MessageSegment {
    data class Plain(val text: String) : MessageSegment
    data class Code(val language: String, val code: String) : MessageSegment
}

private fun parseMessageSegments(raw: String): List<MessageSegment> {
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n?([\\s\\S]*?)```")
    val segments = mutableListOf<MessageSegment>()
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            val plain = raw.substring(cursor, match.range.first).trim()
            if (plain.isNotEmpty()) segments.add(MessageSegment.Plain(plain))
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd()
        segments.add(MessageSegment.Code(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim()
        if (tail.isNotEmpty()) segments.add(MessageSegment.Plain(tail))
    }
    return segments.ifEmpty { listOf(MessageSegment.Plain(raw)) }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    onSpeak: (String) -> Unit,
    onWebSearch: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val bubbleColor = when {
        message.isError -> StatusError.copy(alpha = 0.14f)
        message.isUser -> secondary.copy(alpha = 0.22f)
        else -> accent.copy(alpha = 0.09f)
    }
    val borderColor = when {
        message.isError -> StatusError.copy(alpha = 0.5f)
        message.isUser -> secondary.copy(alpha = 0.45f)
        else -> accent.copy(alpha = 0.35f)
    }
    val shape = if (message.isUser) {
        RoundedCornerShape(18.dp, 4.dp, 18.dp, 18.dp)
    } else {
        RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)
    }

    val segments = remember(message.text) { parseMessageSegments(message.text) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(shape)
                .background(bubbleColor)
                .border(BorderStroke(1.dp, borderColor), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (message.isUser) "YOU" else message.agentType.titleEn,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (message.isError) StatusError else if (message.isUser) secondary else accent
                    )
                )
                if (!message.actionTag.isNullOrBlank()) {
                    Text(
                        text = "• ${message.actionTag}",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                    )
                }
                if (message.isStreaming) {
                    Text(
                        text = "• STREAMING",
                        style = MaterialTheme.typography.labelSmall.copy(color = accent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            if (message.text.isBlank() && message.isStreaming) {
                Text(
                    text = "Neural core synthesizing…",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            } else {
                segments.forEach { segment ->
                    when (segment) {
                        is MessageSegment.Plain -> {
                            Text(
                                text = segment.text,
                                style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary)
                            )
                        }
                        is MessageSegment.Code -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.85f))
                                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(accent.copy(alpha = 0.1f))
                                        .padding(start = 10.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = segment.language.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(color = accent)
                                    )
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(segment.code)) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy code",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = segment.code,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!message.isUser && !message.isStreaming && message.text.isNotBlank()) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(onClick = { onSpeak(message.text) }) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Speak message aloud",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(message.text)) }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy response",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (onWebSearch != null) {
                        IconButton(onClick = { onWebSearch(message.text.take(80)) }) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = "Search web",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
