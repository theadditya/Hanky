package com.theadditya.hanky.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theadditya.hanky.domain.badges.BadgeCategory
import com.theadditya.hanky.domain.badges.BadgeEvaluator
import com.theadditya.hanky.domain.badges.BadgeStatus
import com.theadditya.hanky.domain.badges.WeeklyImprovementSummary
import com.theadditya.hanky.ui.theme.DividerColor
import com.theadditya.hanky.ui.theme.HankyIconTint
import com.theadditya.hanky.ui.theme.LocalHankyColors
import com.theadditya.hanky.ui.theme.NeoInset
import com.theadditya.hanky.ui.theme.SurfaceDark
import com.theadditya.hanky.ui.theme.TextMuted
import com.theadditya.hanky.ui.theme.TextPrimary
import com.theadditya.hanky.ui.theme.TextSecondary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class BadgeFilterTab(val label: String) {
    ALL("All"),
    IMPROVEMENT("Improvement"),
    MILESTONE("Milestones")
}

private val badgeShortDateFormatter = DateTimeFormatter.ofPattern("MMM d")

@Composable
fun ProfileBadgesPreviewCard(
    badges: List<BadgeStatus>,
    unseenCount: Int,
    onOpenGallery: (initialBadgeId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalHankyColors.current
    val orderedBadges = remember(badges) { BadgeEvaluator.sortForRecentRow(badges) }
    val earnedCount = remember(badges) { badges.count { it.isUnlocked } }

    HankyCard(
        cornerRadius = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val accent = Path().apply {
                        moveTo(size.width * 0.68f, 0f)
                        cubicTo(
                            size.width * 0.82f, size.height * 0.16f,
                            size.width * 0.92f, size.height * 0.24f,
                            size.width, size.height * 0.46f
                        )
                        lineTo(size.width, 0f)
                        close()
                    }
                    drawPath(
                        path = accent,
                        brush = colors.brandGradient,
                        alpha = if (colors.isDark) 0.055f else 0.038f
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGallery(null) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = HankyIconTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Badges",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.primary.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = "$earnedCount/${badges.size}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                    if (unseenCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.successTone.copy(alpha = if (colors.isDark) 0.20f else 0.13f))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = "$unseenCount new",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.successTone
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "View all",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View all badges",
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (orderedBadges.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = orderedBadges,
                        key = { it.definition.id }
                    ) { badge ->
                        CompactBadgeChipItem(
                            badge = badge,
                            onClick = { onOpenGallery(badge.definition.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactBadgeChipItem(
    badge: BadgeStatus,
    onClick: () -> Unit
) {
    val colors = LocalHankyColors.current
    val tierTint = resolveBadgeTierTint(badge.definition.tier, colors)
    val tileShape = RoundedCornerShape(11.dp)
    val tileBg = if (badge.isUnlocked) {
        tierTint.copy(alpha = if (colors.isDark) 0.11f else 0.06f)
    } else {
        NeoInset.copy(alpha = if (colors.isDark) 0.65f else 0.72f)
    }
    val tileBorder = if (badge.isUnlocked) {
        BorderStroke(0.75.dp, tierTint.copy(alpha = if (colors.isDark) 0.35f else 0.28f))
    } else {
        BorderStroke(0.5.dp, colors.divider.copy(alpha = 0.5f))
    }

    val microStatus = remember(badge.isUnlocked, badge.isSeen, badge.unlockedAt, badge.progressFraction) {
        when {
            badge.isUnlocked && !badge.isSeen -> "New"
            badge.isUnlocked && badge.unlockedAt != null -> {
                Instant.ofEpochMilli(badge.unlockedAt)
                    .atZone(ZoneId.systemDefault())
                    .format(badgeShortDateFormatter)
            }
            badge.isUnlocked -> "Earned"
            else -> "${(badge.progressFraction * 100f).roundToInt()}%"
        }
    }

    Row(
        modifier = Modifier
            .widthIn(min = 104.dp, max = 132.dp)
            .clip(tileShape)
            .background(tileBg)
            .border(tileBorder, tileShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            BadgeMedalEmblem(
                iconKey = badge.definition.iconKey,
                tier = badge.definition.tier,
                isUnlocked = badge.isUnlocked,
                progressFraction = badge.progressFraction,
                size = 28.dp
            )
            if (badge.isUnlocked && !badge.isSeen) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.successTone)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = badge.definition.shortTitle,
                fontSize = 11.sp,
                fontWeight = if (badge.isUnlocked) FontWeight.SemiBold else FontWeight.Medium,
                color = if (badge.isUnlocked) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = microStatus,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = when {
                    badge.isUnlocked && !badge.isSeen -> colors.successTone
                    badge.isUnlocked -> tierTint
                    else -> TextMuted
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesGallerySheet(
    badges: List<BadgeStatus>,
    weeklySummary: WeeklyImprovementSummary,
    initialSelectedBadgeId: String?,
    onMarkAllSeen: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalHankyColors.current
    var activeFilter by remember { mutableStateOf(BadgeFilterTab.ALL) }
    var selectedBadgeId by remember(initialSelectedBadgeId) { mutableStateOf(initialSelectedBadgeId) }

    LaunchedEffect(Unit) {
        onMarkAllSeen()
    }

    val earnedCount = remember(badges) { badges.count { it.isUnlocked } }
    val filteredBadges = remember(badges, activeFilter) {
        val base = when (activeFilter) {
            BadgeFilterTab.ALL -> badges
            BadgeFilterTab.IMPROVEMENT -> badges.filter { it.definition.category == BadgeCategory.IMPROVEMENT }
            BadgeFilterTab.MILESTONE -> badges.filter { it.definition.category == BadgeCategory.MILESTONE }
        }
        BadgeEvaluator.sortForRecentRow(base)
    }
    val selectedBadge = remember(badges, selectedBadgeId) {
        badges.firstOrNull { it.definition.id == selectedBadgeId }
    }
    val badgeRows = remember(filteredBadges) { filteredBadges.chunked(2) }

    HankyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DividerColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            HankySheetHeader(
                title = "Badges",
                subtitle = "$earnedCount of ${badges.size} earned",
                onDismiss = onDismiss
            )

            HorizontalDivider(color = DividerColor.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(12.dp))

            // Weekly Improvement Strip
            val current7dHours = weeklySummary.current7dSeconds / 3600.0
            val delta = weeklySummary.deltaPercent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeoInset.copy(alpha = 0.65f))
                    .border(0.6.dp, colors.divider.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = if ((delta ?: 0) >= 0) colors.successTone else HankyIconTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = String.format("Last 7 days: %.1fh focused", current7dHours),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }
                if (delta != null) {
                    val sign = if (delta > 0) "+" else ""
                    Text(
                        text = "${sign}${delta}% vs prior 7d",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (delta > 0) colors.successTone else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Borderless Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BadgeFilterTab.entries.forEach { tab ->
                    val isSelected = activeFilter == tab
                    val pillShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .background(
                                if (isSelected) {
                                    colors.primary.copy(alpha = if (colors.isDark) 0.22f else 0.12f)
                                } else {
                                    NeoInset.copy(alpha = 0.55f)
                                }
                            )
                            .clickable { activeFilter = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.primary else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Selected badge detail panel
            AnimatedVisibility(
                visible = selectedBadge != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                selectedBadge?.let { badge ->
                    BadgeDetailBanner(
                        badge = badge,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = badgeRows,
                    key = { row -> row.joinToString("_") { it.definition.id } }
                ) { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowBadges.forEach { badge ->
                            BadgeGridPlaqueCard(
                                badge = badge,
                                isSelected = selectedBadgeId == badge.definition.id,
                                onClick = {
                                    selectedBadgeId = if (selectedBadgeId == badge.definition.id) {
                                        null
                                    } else {
                                        badge.definition.id
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowBadges.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeDetailBanner(
    badge: BadgeStatus,
    modifier: Modifier = Modifier
) {
    val colors = LocalHankyColors.current
    val tierTint = resolveBadgeTierTint(badge.definition.tier, colors)
    val earnedDate = remember(badge.unlockedAt) {
        badge.unlockedAt?.let {
            Instant.ofEpochMilli(it)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
        }
    }

    HankyCard(
        cornerRadius = 14.dp,
        borderColor = tierTint.copy(alpha = 0.45f),
        elevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BadgeMedalEmblem(
                iconKey = badge.definition.iconKey,
                tier = badge.definition.tier,
                isUnlocked = badge.isUnlocked,
                progressFraction = badge.progressFraction,
                size = 44.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = badge.definition.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = badge.definition.tier.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tierTint
                    )
                }
                Text(
                    text = badge.definition.criteriaText,
                    fontSize = 11.5.sp,
                    color = TextSecondary,
                    lineHeight = 15.sp
                )
                Text(
                    text = if (badge.isUnlocked) {
                        val prefix = earnedDate?.let { "Earned $it • " } ?: "Earned • "
                        prefix + badge.snapshotText
                    } else {
                        "Progress: ${badge.progressLabel}"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (badge.isUnlocked) colors.successTone else colors.primary
                )
            }
        }
    }
}

@Composable
private fun BadgeGridPlaqueCard(
    badge: BadgeStatus,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalHankyColors.current
    val tierTint = resolveBadgeTierTint(badge.definition.tier, colors)
    val earnedLabel = remember(badge.unlockedAt, badge.isUnlocked) {
        if (!badge.isUnlocked) null
        else badge.unlockedAt?.let {
            "Earned • " + Instant.ofEpochMilli(it)
                .atZone(ZoneId.systemDefault())
                .format(badgeShortDateFormatter)
        } ?: "Earned"
    }

    HankyCard(
        cornerRadius = 14.dp,
        borderColor = when {
            isSelected -> colors.primary.copy(alpha = 0.72f)
            badge.isUnlocked -> tierTint.copy(alpha = if (colors.isDark) 0.36f else 0.28f)
            else -> null
        },
        elevation = if (badge.isUnlocked) 6.dp else 3.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (badge.isUnlocked) {
                        drawCircle(
                            color = tierTint.copy(alpha = if (colors.isDark) 0.08f else 0.05f),
                            radius = size.width * 0.45f,
                            center = Offset(size.width * 0.88f, size.height * 0.14f)
                        )
                    }
                }
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BadgeMedalEmblem(
                    iconKey = badge.definition.iconKey,
                    tier = badge.definition.tier,
                    isUnlocked = badge.isUnlocked,
                    progressFraction = badge.progressFraction,
                    size = 40.dp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (badge.isUnlocked) {
                                tierTint.copy(alpha = if (colors.isDark) 0.18f else 0.11f)
                            } else {
                                NeoInset.copy(alpha = 0.75f)
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge.definition.category.label,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (badge.isUnlocked) tierTint else TextMuted
                    )
                }
            }

            Text(
                text = badge.definition.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (badge.isUnlocked) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = badge.definition.subtitle,
                fontSize = 11.sp,
                color = TextMuted,
                maxLines = 2,
                lineHeight = 14.sp,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (badge.isUnlocked) {
                Text(
                    text = earnedLabel ?: "Earned",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.successTone,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.divider.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(badge.progressFraction.coerceIn(0.04f, 0.99f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(tierTint.copy(alpha = 0.80f))
                        )
                    }
                    Text(
                        text = badge.progressLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
