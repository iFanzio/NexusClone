package io.nexusclone.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Event-driven, zero-idle-overhead micro-interactions inspired by transitions.dev.
 * Every animation uses Compose springs that settle to 0 FPS when idle so farming
 * performance is never affected.
 */

// 1. tabs-sliding: Smooth spring-sliding segmented tab bar
@Composable
fun NexusSlidingTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = HudColors.tokens.ghostBg,
        border = BorderStroke(1.dp, HudColors.tokens.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .height(34.dp)
        ) {
            val tabWidth = maxWidth / tabs.size.coerceAtLeast(1)
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * safeIndex,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "sliding_tab_offset"
            )

            // Sliding active indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HudColors.tokens.btnMid)
            )

            // Tab labels
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, label ->
                    val isSelected = idx == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) HudColors.OnPrimary else HudColors.TextMuted,
                        animationSpec = tween(160),
                        label = "tab_text_color"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// 2. toggle: Axiom-exact crisp pill toggle (solid white/primary track when ON, dark outlined track when OFF)
@Composable
fun NexusToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = HudColors.tokens
    val trackColor by animateColorAsState(
        targetValue = if (checked) t.accentPrimary else t.inputBg,
        animationSpec = tween(160),
        label = "toggle_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) t.accentPrimary else t.strongBorder,
        animationSpec = tween(160),
        label = "toggle_border"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) t.onPrimary else t.textMuted,
        animationSpec = tween(160),
        label = "toggle_thumb_color"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "toggle_thumb"
    )

    Box(
        modifier = modifier
            .width(42.dp)
            .height(24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.2.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

// 3. checkbox-check: Spring-animated checkbox with smooth checkmark draw-in
@Composable
fun NexusCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (checked) HudColors.tokens.btnMid else Color.Transparent,
        animationSpec = tween(150),
        label = "cb_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) HudColors.tokens.btnMid else HudColors.tokens.cardBorder,
        animationSpec = tween(150),
        label = "cb_border"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "cb_progress"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "cb_scale"
    )

    Box(
        modifier = modifier
            .size(22.dp)
            .scale(scale)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        if (checkProgress > 0.02f) {
            val strokeColor = HudColors.OnPrimary
            Canvas(modifier = Modifier.size(13.dp)) {
                val p1 = Offset(size.width * 0.14f, size.height * 0.54f)
                val p2 = Offset(size.width * 0.42f, size.height * 0.82f)
                val p3 = Offset(size.width * 0.88f, size.height * 0.22f)
                val seg1 = (checkProgress * 2f).coerceIn(0f, 1f)
                val seg2 = ((checkProgress - 0.5f) * 2f).coerceIn(0f, 1f)
                if (seg1 > 0f) {
                    val mid = Offset(
                        p1.x + (p2.x - p1.x) * seg1,
                        p1.y + (p2.y - p1.y) * seg1
                    )
                    drawLine(strokeColor, p1, mid, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                }
                if (seg2 > 0f) {
                    val end = Offset(
                        p2.x + (p3.x - p2.x) * seg2,
                        p2.y + (p3.y - p2.y) * seg2
                    )
                    drawLine(strokeColor, p2, end, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}

// 4. button-loading: Smooth morphing primary button with inline spinner
@Composable
fun NexusLoadingButton(
    text: String,
    loadingText: String = "Working...",
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    val fg = HudColors.OnPrimary
    Box(
        modifier = modifier
            .clip(shape)
            .background(HudColors.BtnPrimaryMid)
            .border(1.dp, HudColors.BtnPrimaryMid, shape)
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isLoading,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
            label = "btn_loading_content"
        ) { loading ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = fg,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(loadingText, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                } else {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

// 5. accordion: Smooth spring expandable card
@Composable
fun NexusAccordion(
    title: String,
    subtitle: String = "",
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "accordion_chevron"
    )

    HudCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = HudColors.TextMuted, fontSize = 11.sp)
                    }
                }
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = HudColors.TextMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )
            }
            if (expanded) {
                Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    content()
                }
            }
        }
    }
}

// 6. notification-badge: Spring-pop numeric badge for nav items & counts
@Composable
fun NexusBadge(
    count: Int,
    color: Color = HudColors.Emerald,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = count > 0,
        enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(120)),
        exit = scaleOut(tween(120)) + fadeOut(tween(120)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(color)
                .padding(horizontal = 5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 11.sp
            )
        }
    }
}

// 7. focus-ring: Animated spring focus halo for inputs & highlighted containers
@Composable
fun NexusFocusRing(
    focused: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val ringColor by animateColorAsState(
        targetValue = if (focused) HudColors.tokens.accentPrimary else Color.Transparent,
        animationSpec = tween(160),
        label = "focus_ring_color"
    )
    val ringWidth by animateDpAsState(
        targetValue = if (focused) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "focus_ring_width"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(ringWidth, ringColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(if (focused) 2.dp else 0.dp)
    ) {
        content()
    }
}
