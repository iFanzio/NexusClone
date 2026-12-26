package io.nexusclone.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Frosted slate-glass design system inspired by fishyhub.online/games.
 */
object HudColors {
    // Page cool slate-silver gradient
    val BgTop = Color(0xFFC3CAD5)
    val BgMid = Color(0xFFB3BCCA)
    val BgBottom = Color(0xFF96A1B4)
    val BgDeep = BgMid

    // Frosted glass card surfaces
    val CardTop = Color(0xCCE2E6EC)
    val CardBottom = Color(0x9ED6DBE3)
    val SurfaceCard = Color(0xDCE2E6EC)
    val SurfaceElevated = Color(0xCCE8ECF1)
    val BorderSubtle = Color(0x2423253A)
    val HighlightTop = Color(0x88FFFFFF)

    // Thumbnail / dark indigo-slate art backing
    val ArtTop = Color(0xFF34385A)
    val ArtBottom = Color(0xFF23253A)

    // Primary CTA navy gradient
    val BtnPrimaryTop = Color(0xFF2A3A55)
    val BtnPrimaryMid = Color(0xFF16233A)
    val BtnPrimaryBottom = Color(0xFF0D1626)

    // Ink & text hierarchy
    val TextPrimary = Color(0xFF0F1B2D)
    val HeadingInk = Color(0xFF23253A)
    val TextMuted = Color(0xFF3C4361)
    val TextSubtle = Color(0xFF6B7392)

    // Accents & status dots
    val Cyan = Color(0xFF2A3A55)       // Primary dark slate accent
    val Violet = Color(0xFF4F5775)     // Secondary steel-indigo
    val Emerald = Color(0xFF3BA55D)    // Working / Live dot
    val Amber = Color(0xFFC9852C)      // Warning / Fix dot
    val Crimson = Color(0xFFD93848)    // Destructive / Error
    val DotIdle = Color(0xFF6B7593)    // Idle / Beta dot
}

private val FishyLightSlateScheme = lightColorScheme(
    primary = HudColors.BtnPrimaryMid,
    onPrimary = Color.White,
    secondary = HudColors.Violet,
    onSecondary = Color.White,
    tertiary = HudColors.Emerald,
    background = HudColors.BgMid,
    onBackground = HudColors.TextPrimary,
    surface = HudColors.SurfaceCard,
    onSurface = HudColors.TextPrimary,
    surfaceVariant = HudColors.SurfaceElevated,
    onSurfaceVariant = HudColors.TextMuted,
    outline = HudColors.BorderSubtle,
    error = HudColors.Crimson
)

@Composable
fun NexusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FishyLightSlateScheme,
        content = content
    )
}

@Composable
fun FishyBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HudColors.BgTop, HudColors.BgMid, HudColors.BgBottom)
                )
            ),
        content = content
    )
}

@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    accentColor: Color = HudColors.BorderSubtle,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(HudColors.CardTop, HudColors.CardBottom)
                )
            )
            .border(
                width = 1.dp,
                color = if (accentColor == HudColors.BorderSubtle) Color(0x2223253A) else accentColor.copy(alpha = 0.55f),
                shape = shape
            )
    ) {
        content()
    }
}

@Composable
fun FishyPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (enabled) {
                        listOf(HudColors.BtnPrimaryTop, HudColors.BtnPrimaryMid, HudColors.BtnPrimaryBottom)
                    } else {
                        listOf(HudColors.DotIdle, HudColors.DotIdle)
                    }
                )
            )
            .border(1.dp, Color(0x38FFFFFF), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun FishyGhostPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = Color(0xFF1B2A40),
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = Color(0x9CE4E8EE),
        border = BorderStroke(1.dp, Color(0x1F0F1B2D))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun HudStatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    // Inline unboxed status row matching fishyhub.online/games (.game-status)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = HudColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
