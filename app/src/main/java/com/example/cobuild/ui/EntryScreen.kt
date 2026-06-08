package com.example.cobuild.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cobuild.DictEntry
import com.example.cobuild.Sense
import com.example.cobuild.ui.components.AudioButton
import com.example.cobuild.ui.components.PillBadge
import com.example.cobuild.ui.theme.IpaTextStyle

@Composable
fun EntryScreen(
    entry: DictEntry,
    playing: String?,
    audioReady: Boolean,
    onClose: () -> Unit,
    onPlay: () -> Unit,
) {
    BackHandler(onBack = onClose)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                EntryHeader(
                    entry = entry,
                    playing = playing == entry.headword,
                    audioReady = audioReady && entry.has_sound,
                    onClose = onClose,
                    onPlay = onPlay,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    entry.partsOfSpeech?.values?.takeIf { it.isNotEmpty() }?.let { pos ->
                        item("pos") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pos.forEach { PillBadge(it) }
                            }
                        }
                    }
                    itemsIndexed(
                        items = entry.senses,
                        key = { i, _ -> "sense_$i" }
                    ) { i, sense ->
                        SenseCard(index = i + 1, sense = sense)
                    }
                    if (!entry.comment.isNullOrBlank()) {
                        item("comment") {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "Note: ${entry.comment}",
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item("footer-spacer") { Spacer(Modifier.height(60.dp)) }
                }
            }
        }
    }
}

@Composable
private fun EntryHeader(
    entry: DictEntry,
    playing: Boolean,
    audioReady: Boolean,
    onClose: () -> Unit,
    onPlay: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text("Entry", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        entry.headword,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    entry.pronunciation?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            style = IpaTextStyle.copy(fontSize = 16.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (entry.has_sound) {
                    AudioButton(
                        playing = playing,
                        ready = audioReady,
                        onClick = onPlay
                    )
                }
            }
        }
    }
}

@Composable
fun SenseCard(index: Int, sense: Sense) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    sense.num?.takeIf { it.isNotBlank() } ?: index.toString(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sense.parts_of_speech?.takeIf { it.isNotBlank() }?.let {
                        PillBadge(it, color = MaterialTheme.colorScheme.tertiary)
                    }
                    sense.style?.takeIf { it.isNotBlank() }?.let {
                        PillBadge(it, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                sense.derived_forms?.takeIf { it.isNotBlank() }?.let {
                    Text(it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary)
                }
                sense.definition?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
                if (sense.examples.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        sense.examples.forEach { ex ->
                            Row {
                                Text("•  ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(ex,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (sense.synonyms.isNotEmpty() || !sense.synonym.isNullOrBlank()) {
                    val syns = (sense.synonym?.let { listOf(it) } ?: emptyList()) +
                        sense.synonyms.map { it.word }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Syn: ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold)
                        Text(syns.joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (!sense.antonym.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ant: ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold)
                        Text(sense.antonym,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
                sense.xref?.values?.takeIf { it.isNotEmpty() }?.let { xs ->
                    Text(xs.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = FontStyle.Italic)
                }
            }
        }
    }
}
