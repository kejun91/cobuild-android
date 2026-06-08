package com.example.cobuild.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SkeletonRow(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skel-alpha"
    )
    val color = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier
                .alpha(alpha)
                .height(18.dp).width(140.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(color))
            Box(modifier = Modifier
                .alpha(alpha)
                .height(14.dp).width(60.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(color))
        }
        Box(modifier = Modifier
            .alpha(alpha)
            .height(13.dp).fillMaxWidth(0.95f)
            .clip(RoundedCornerShape(6.dp))
            .background(color))
        Box(modifier = Modifier
            .alpha(alpha)
            .height(13.dp).fillMaxWidth(0.7f)
            .clip(RoundedCornerShape(6.dp))
            .background(color))
    }
}

@Composable
fun SkeletonList(rows: Int = 8, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(rows) { SkeletonRow() }
    }
}
