package io.nexusclone.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object HudColors {
    val BgDeep = Color(0xFF06080E)
    val SurfaceCard = Color(0xFF0E1422)
    val SurfaceElevated = Color(0xFF161F33)
    val BorderSubtle = Color(0xFF24314D)
    val Cyan = Color(0xFF00F0FF)
    val Violet = Color(0xFFA855F7)
    val Emerald = Color(0xFF10B981)
    val Amber = Color(0xFFF59E0B)
    val Crimson = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextMuted = Color(0xFF94A3B8)
}

private val NexusDarkScheme = darkColorScheme(
    primary = HudColors.Cyan,
    onPrimary = Color(0xFF04121A),
    secondary = HudColors.Violet,
    onSecondary = Color.White,
    tertiary = HudColors.Emerald,
    background = HudColors.BgDeep,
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
        colorScheme = NexusDarkScheme,
        content = content
    )
}

@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    accentColor: Color = HudColors.BorderSubtle,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = HudColors.SurfaceCard),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        content()
    }
}

@Composable
fun HudStatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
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
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
