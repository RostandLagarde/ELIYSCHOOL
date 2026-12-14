package com.eliyschool.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Church
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.CycleGroup
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.theme.ThemePreference

fun subjectIconFor(iconKey: String): ImageVector = when (iconKey) {
    "math" -> Icons.Rounded.Calculate
    "english" -> Icons.Rounded.MenuBook
    "french" -> Icons.Rounded.Translate
    "science", "chem" -> Icons.Rounded.Science
    "phys" -> Icons.Rounded.Bolt
    "bio" -> Icons.Rounded.Eco
    "ict" -> Icons.Rounded.Computer
    "history" -> Icons.Rounded.AccountBalance
    "geo" -> Icons.Rounded.Public
    "econ" -> Icons.Rounded.TrendingUp
    "lit" -> Icons.Rounded.AutoStories
    "rel" -> Icons.Rounded.Church
    "civic" -> Icons.Rounded.Gavel
    "commerce" -> Icons.Rounded.Storefront
    "voc" -> Icons.Rounded.Handyman
    "art" -> Icons.Rounded.Palette
    "sport" -> Icons.Rounded.SportsSoccer
    "culture" -> Icons.Rounded.Language
    else -> Icons.Rounded.School
}

private val avatarIcons = listOf(
    Icons.Rounded.School,
    Icons.Rounded.RocketLaunch,
    Icons.Rounded.AutoAwesome,
    Icons.Rounded.EmojiEvents,
    Icons.Rounded.Science,
    Icons.Rounded.Explore,
    Icons.Rounded.Pets,
    Icons.Rounded.Star
)

private val avatarBgColors = listOf(
    Color(0xFF2F5AF6),
    Color(0xFF0CA678),
    Color(0xFFF59E0B),
    Color(0xFFE11D48),
    Color(0xFF8B5CF6),
    Color(0xFF0EA5E9),
    Color(0xFFF97316),
    Color(0xFF14B8A6)
)

@Composable
fun AvatarBadge(
    avatarIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val idx = avatarIndex.coerceIn(0, avatarIcons.lastIndex)
    val bg = avatarBgColors[idx]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(bg, bg.copy(alpha = 0.78f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = avatarIcons[idx],
            contentDescription = "Learner avatar",
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun AvatarPickerRow(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        avatarIcons.indices.take(6).forEach { idx ->
            val selected = idx == selectedIndex
            Surface(
                shape = CircleShape,
                border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelect(idx) }
                    .testTag("avatar_option_$idx")
            ) {
                AvatarBadge(avatarIndex = idx, size = 44.dp, modifier = Modifier.padding(2.dp))
            }
        }
    }
}

@Composable
fun OfflineStatusPill(modifier: Modifier = Modifier) {
    val extra = LocalKamerColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, extra.emeraldAccent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = "Offline Ready",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Offline Ready",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun ThemeCycleButton(
    themePreference: ThemePreference,
    onToggle: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier
) {
    val next = when (themePreference) {
        ThemePreference.SYSTEM -> ThemePreference.MILKY_LIGHT
        ThemePreference.MILKY_LIGHT -> ThemePreference.MIDNIGHT_DARK
        ThemePreference.MIDNIGHT_DARK -> ThemePreference.SYSTEM
    }
    val icon = when (themePreference) {
        ThemePreference.MILKY_LIGHT -> Icons.Rounded.LightMode
        ThemePreference.MIDNIGHT_DARK -> Icons.Rounded.DarkMode
        ThemePreference.SYSTEM -> Icons.Rounded.AutoAwesome
    }
    val label = when (themePreference) {
        ThemePreference.MILKY_LIGHT -> "Milky White theme"
        ThemePreference.MIDNIGHT_DARK -> "Midnight Dark theme"
        ThemePreference.SYSTEM -> "System theme"
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.testTag("theme_toggle_button")
    ) {
        IconButton(onClick = { onToggle(next) }) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClassLevelPickerSheet(
    currentLevel: ClassLevel,
    onSelect: (ClassLevel) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Choose Your Class Level",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Full Cameroon Anglophone syllabus from Class 1 to Upper Sixth, 100% offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CycleGroup.entries.forEach { cycle ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${cycle.displayName} • ${cycle.subtitle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClassLevel.entries.filter { it.cycle == cycle }.forEach { level ->
                            val selected = level == currentLevel
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onSelect(level)
                                    onDismiss()
                                },
                                label = {
                                    Text(
                                        text = level.displayName,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("class_chip_${level.name}")
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun VibrantCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = LocalKamerColors.current.cardBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val bg by animateColorAsState(containerColor, label = "cardBg")
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp,
        modifier = if (onClick != null) {
            modifier.clickable(onClick = onClick)
        } else {
            modifier
        }
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}
