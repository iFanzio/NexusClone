package io.nexusclone.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 32dp rounded-square tinted icon container used on every setting card & dashboard header.
 */
@Composable
fun NexusIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

/**
 * Small crisp pill badge (`Experimental`, `Next start`, `Limited`, `Changed`, `#1 Recommended`).
 */
@Composable
fun NexusTagBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/**
 * Segmented radio group with a crisp 1px bright border around the selected option
 * (e.g. `Standard | Advanced`, `100% | 75% | 50% | 25%`).
 */
@Composable
fun NexusSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = HudColors.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(t.inputBg)
            .border(1.dp, t.cardBorder, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) t.selectedBg else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) t.accentPrimary.copy(alpha = 0.75f) else Color.Transparent,
                        shape = RoundedCornerShape(7.dp)
                    )
                    .clickable { onSelect(idx) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) t.headingInk else t.textMuted,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Compact numeric input with right-aligned unit suffix (`FPS`, `MB`, `%`, `s`) inside the box.
 */
@Composable
fun NexusUnitNumberInput(
    value: String,
    unit: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = HudColors.tokens
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(t.inputBg)
            .border(1.dp, t.strongBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.filter(Char::isDigit)) },
            singleLine = true,
            textStyle = TextStyle(
                color = t.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(t.accentPrimary),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = unit,
            color = t.textSubtle,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Dashed-border card strictly for empty `Free slot` and `Upload APK` dropzones.
 */
@Composable
fun NexusDashedSlotCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val strokeColor = HudColors.BorderStrong
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HudColors.CardBottom.copy(alpha = 0.55f))
            .drawBehind {
                drawRoundRect(
                    color = strokeColor,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp)
    ) {
        content()
    }
}

/**
 * Rich Axiom-grade setting card:
 * - 34dp tinted icon container left
 * - Title + optional tag badge + optional `Changed` + circular reset button + toggle switch
 * - Optional status line with colored dot (`Limit in use · 15 FPS` / `Active`)
 * - Expandable body controls
 */
@Composable
fun NexusRichSettingCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    badge: String? = null,
    badgeColor: Color = HudColors.Amber,
    statusText: String? = null,
    statusColor: Color = HudColors.Emerald,
    isChanged: Boolean = false,
    onReset: (() -> Unit)? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    body: (@Composable () -> Unit)? = null
) {
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NexusIconBadge(icon = icon, tint = iconTint)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(title, color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        if (badge != null) {
                            NexusTagBadge(badge, badgeColor)
                        }
                    }
                    Text(description, color = HudColors.TextMuted, fontSize = 11.sp, lineHeight = 15.sp)
                }
                if (isChanged && onReset != null) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(HudColors.Cyan.copy(alpha = 0.16f))
                            .clickable(onClick = onReset),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Refresh, "Reset", tint = HudColors.Cyan, modifier = Modifier.size(14.dp))
                    }
                }
                if (checked != null && onCheckedChange != null) {
                    NexusToggle(checked = checked, onCheckedChange = onCheckedChange)
                }
            }

            if (statusText != null) {
                HudStatusPill(text = statusText, color = statusColor)
            }

            if (body != null) {
                body()
            }
        }
    }
}

/**
 * Floating sticky bottom unsaved-changes bar (slides up when staged changes > 0).
 */
@Composable
fun NexusUnsavedChangesBar(
    changedCount: Int,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = changedCount > 0,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier
    ) {
        Surface(
            color = HudColors.NavBg,
            border = BorderStroke(1.dp, HudColors.BorderStrong),
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.History, null, tint = HudColors.Amber, modifier = Modifier.size(15.dp))
                    Text(
                        "Unsaved changes · $changedCount",
                        color = HudColors.HeadingInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FishyGhostPillButton(
                        text = "Discard changes",
                        onClick = onDiscard,
                        modifier = Modifier.weight(1f)
                    )
                    FishyPrimaryPillButton(
                        text = "Save settings",
                        onClick = onSave,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
