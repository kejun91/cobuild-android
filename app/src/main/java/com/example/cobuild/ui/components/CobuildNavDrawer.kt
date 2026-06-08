package com.example.cobuild.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cobuild.TabId

data class WordbankRegion(val headword: String, val label: String, val icon: String)

val WORDBANK_REGIONS = listOf(
    WordbankRegion("UK Written", "UK Written", "🇬🇧"),
    WordbankRegion("US Written", "US Written", "🇺🇸"),
    WordbankRegion("UK Spoken",  "UK Spoken",  "🇬🇧"),
    WordbankRegion("US Spoken",  "US Spoken",  "🇺🇸"),
)

@Composable
fun CobuildNavDrawerContent(
    selected: TabId,
    audioReady: Boolean,
    onSelect: (TabId) -> Unit,
    onSelectWordbankRegion: (String) -> Unit,
) {
    ModalDrawerSheet(
        drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text("C", color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("COBUILD",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("English Dictionary",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

        Spacer(Modifier.height(8.dp))

        Text("RESOURCES",
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold)

        TabId.values().forEach { tab ->
            val isSelected = tab == selected
            NavigationDrawerItem(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                shape = RoundedCornerShape(28.dp),
                selected = isSelected,
                onClick = { onSelect(tab) },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(tab.colorHex).copy(alpha = if (isSelected) 1f else 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            tab.icon,
                            color = if (isSelected) Color.White else Color(tab.colorHex)
                        )
                    }
                },
                label = {
                    Text(
                        tab.label,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = Color(tab.colorHex).copy(alpha = 0.12f),
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                )
            )

            // Nested Wordbank regions
            if (tab == TabId.WORDBANK) {
                Column(modifier = Modifier.padding(start = 48.dp, end = 12.dp, top = 2.dp, bottom = 6.dp)) {
                    WORDBANK_REGIONS.forEach { region ->
                        WordbankSubItem(region = region, onClick = { onSelectWordbankRegion(region.headword) })
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("33,000+ entries",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (audioReady) "71,000+ pronunciations  •  offline" else "Preparing audio library…",
                style = MaterialTheme.typography.bodySmall,
                color = if (audioReady) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WordbankSubItem(region: WordbankRegion, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(region.icon, modifier = Modifier.padding(end = 10.dp))
        Text(
            region.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}
