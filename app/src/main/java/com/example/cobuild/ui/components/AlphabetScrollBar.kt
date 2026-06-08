package com.example.cobuild.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cobuild.DictEntry

/**
 * Right-edge A–Z (+ `#` for non-letters) jump bar.
 *
 * @param entries the sorted list currently shown in the list
 * @param headerOffset extra fixed items above the entry rows (e.g. the section header).
 *                    The returned index is `1 + entryIndex` if there's 1 header item.
 * @param onJump invoked with the LazyColumn index to scroll to.
 */
@Composable
fun AlphabetScrollBar(
    entries: List<DictEntry>,
    headerOffset: Int,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val indexByLetter = remember(entries) {
        val map = LinkedHashMap<Char, Int>()
        entries.forEachIndexed { i, e ->
            val first = e.headword.firstOrNull()?.uppercaseChar() ?: '#'
            val letter = if (first.isLetter()) first else '#'
            if (!map.containsKey(letter)) map[letter] = i + headerOffset
        }
        map
    }
    val alphabet = remember { listOf('#') + ('A'..'Z').toList() }

    val haptic = LocalHapticFeedback.current
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        // Floating "currently dragging" letter bubble.
        if (activeLetter != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 6.dp,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Text(
                        activeLetter.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            tonalElevation = 0.dp,
            modifier = Modifier.padding(end = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                    .pointerInput(indexByLetter) {
                        // Tap: jump to that letter (if present)
                        detectTapGestures { offset ->
                            val height = size.height.toFloat()
                            val idx = (offset.y / height * alphabet.size).toInt().coerceIn(0, alphabet.size - 1)
                            val letter = alphabet[idx]
                            val target = nearestPresent(letter, alphabet, indexByLetter) ?: return@detectTapGestures
                            onJump(target.second)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                    .pointerInput(indexByLetter) {
                        // Drag: continuously update active letter
                        detectVerticalDragGestures(
                            onDragStart = { /* start */ },
                            onDragEnd = { activeLetter = null },
                            onDragCancel = { activeLetter = null }
                        ) { change, _ ->
                            val height = size.height.toFloat()
                            val y = change.position.y.coerceIn(0f, height)
                            val idx = (y / height * alphabet.size).toInt().coerceIn(0, alphabet.size - 1)
                            val letter = alphabet[idx]
                            val target = nearestPresent(letter, alphabet, indexByLetter)
                            if (target != null && target.first != activeLetter) {
                                activeLetter = target.first
                                onJump(target.second)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                alphabet.forEach { letter ->
                    val present = indexByLetter.containsKey(letter)
                    val isActive = activeLetter == letter
                    Text(
                        text = letter.toString(),
                        fontSize = 10.sp,
                        fontWeight = if (isActive || present) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isActive -> MaterialTheme.colorScheme.primary
                            present -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        },
                        modifier = Modifier
                            .padding(horizontal = 2.dp, vertical = 0.dp)
                            .alpha(if (present) 1f else 0.5f)
                    )
                }
            }
        }
    }
}

/** Find the nearest letter (forward, then backward) that has a target index. */
private fun nearestPresent(
    target: Char,
    alphabet: List<Char>,
    map: Map<Char, Int>,
): Pair<Char, Int>? {
    if (map.containsKey(target)) return target to map.getValue(target)
    val idx = alphabet.indexOf(target).takeIf { it >= 0 } ?: return null
    // search outward
    var off = 1
    while (off < alphabet.size) {
        val fwd = alphabet.getOrNull(idx + off)
        if (fwd != null && map.containsKey(fwd)) return fwd to map.getValue(fwd)
        val back = alphabet.getOrNull(idx - off)
        if (back != null && map.containsKey(back)) return back to map.getValue(back)
        off++
    }
    return null
}
