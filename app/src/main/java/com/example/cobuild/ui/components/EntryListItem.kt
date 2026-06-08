package com.example.cobuild.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cobuild.DictEntry

@Composable
fun EntryListItem(
    entry: DictEntry,
    isPlaying: Boolean,
    audioReady: Boolean,
    onClick: () -> Unit,
    onPlayAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Frequency dot
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(frequencyColor(entry.frequency))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.headword,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                entry.pronunciation?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        it,
                        style = com.example.cobuild.ui.theme.IpaTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val firstDef = entry.senses.firstOrNull { !it.definition.isNullOrBlank() }?.definition
            if (firstDef != null) {
                Text(
                    firstDef,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
        if (entry.has_sound) {
            Spacer(Modifier.width(8.dp))
            AudioButton(
                playing = isPlaying,
                ready = audioReady,
                onClick = onPlayAudio
            )
        }
    }
}

@Composable
fun AudioButton(playing: Boolean, ready: Boolean, onClick: () -> Unit) {
    val tint = when {
        !ready -> MaterialTheme.colorScheme.outline
        playing -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    }
    val pulse = if (playing) {
        val transition = rememberInfiniteTransition(label = "audio-pulse")
        val a by transition.animateFloat(
            initialValue = 0.55f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
            label = "alpha"
        )
        a
    } else 1f
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (playing) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(enabled = ready, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Play pronunciation",
            tint = tint,
            modifier = Modifier
                .size(20.dp)
                .alpha(pulse)
        )
    }
}

private fun frequencyColor(freq: Int?): Color = when {
    freq == null || freq <= 0 -> Color(0xFFCBD2DC)
    freq >= 4 -> Color(0xFFEF4444) // hot — top frequency
    freq >= 3 -> Color(0xFFF59E0B)
    freq >= 2 -> Color(0xFF10B981)
    else -> Color(0xFF60A5FA)
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun PillBadge(text: String, color: Color = MaterialTheme.colorScheme.tertiary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}
