package io.nexusclone.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.ThemeMode
import io.nexusclone.data.ThemePalette

data class NexusColorTokens(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val artTop: Color,
    val artBottom: Color,
    val btnTop: Color,
    val btnMid: Color,
    val btnBottom: Color,
    val ghostBg: Color,
    val ghostText: Color,
    val ghostBorder: Color,
    val navBg: Color,
    val navPillActive: Color,
    val dialogBg: Color,
    val textPrimary: Color,
    val headingInk: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val accentPrimary: Color,
    val accentSecondary: Color
)

fun resolveTokens(mode: ThemeMode, palette: ThemePalette): NexusColorTokens {
    val accent = when (palette) {
        ThemePalette.FISHY_SLATE -> Triple(Color(0xFF2A3A55), Color(0xFF16233A), Color(0xFF4F5775))
        ThemePalette.MIDNIGHT_INDIGO -> Triple(Color(0xFF5B6BFF), Color(0xFF3E4CE0), Color(0xFF7B8CFF))
        ThemePalette.CATPPUCCIN -> Triple(Color(0xFF9B72F2), Color(0xFF7B52D3), Color(0xFFCBA6F7))
        ThemePalette.EMERALD_FROST -> Triple(Color(0xFF1E8E5A), Color(0xFF136842), Color(0xFF3BA55D))
        ThemePalette.CRIMSON_OBSIDIAN -> Triple(Color(0xFFD62849), Color(0xFF9E1734), Color(0xFFFB7185))
    }

    return when (mode) {
        ThemeMode.LIGHT -> NexusColorTokens(
            isDark = false,
            bgTop = when (palette) {
                ThemePalette.FISHY_SLATE -> Color(0xFFC3CAD5)
                ThemePalette.MIDNIGHT_INDIGO -> Color(0xFFC6CCE4)
                ThemePalette.CATPPUCCIN -> Color(0xFFD5CDE6)
                ThemePalette.EMERALD_FROST -> Color(0xFFC1D4CE)
                ThemePalette.CRIMSON_OBSIDIAN -> Color(0xFFDCC9CE)
            },
            bgMid = when (palette) {
                ThemePalette.FISHY_SLATE -> Color(0xFFB3BCCA)
                ThemePalette.MIDNIGHT_INDIGO -> Color(0xFFB4BCD8)
                ThemePalette.CATPPUCCIN -> Color(0xFFC5BBD9)
                ThemePalette.EMERALD_FROST -> Color(0xFFAEC6BF)
                ThemePalette.CRIMSON_OBSIDIAN -> Color(0xFFCEB7BE)
            },
            bgBottom = when (palette) {
                ThemePalette.FISHY_SLATE -> Color(0xFF96A1B4)
                ThemePalette.MIDNIGHT_INDIGO -> Color(0xFF98A3C7)
                ThemePalette.CATPPUCCIN -> Color(0xFFA89CC4)
                ThemePalette.EMERALD_FROST -> Color(0xFF8FAEA4)
                ThemePalette.CRIMSON_OBSIDIAN -> Color(0xFFB59AA3)
            },
            cardTop = Color(0xCCE2E6EC),
            cardBottom = Color(0x9ED6DBE3),
            cardBorder = Color(0x2223253A),
            artTop = accent.first,
            artBottom = accent.second,
            btnTop = accent.first,
            btnMid = accent.second,
            btnBottom = Color(0xFF0D1626),
            ghostBg = Color(0x9CE4E8EE),
            ghostText = Color(0xFF1B2A40),
            ghostBorder = Color(0x1F0F1B2D),
            navBg = Color(0xE8E2E6EC),
            navPillActive = Color(0xF5FFFFFF),
            dialogBg = Color(0xFFF0F3F7),
            textPrimary = Color(0xFF0F1B2D),
            headingInk = Color(0xFF23253A),
            textMuted = Color(0xFF3C4361),
            textSubtle = Color(0xFF6B7392),
            accentPrimary = accent.first,
            accentSecondary = accent.third
        )

        ThemeMode.DARK -> NexusColorTokens(
            isDark = true,
            bgTop = when (palette) {
                ThemePalette.CATPPUCCIN -> Color(0xFF1E1E2E)
                ThemePalette.MIDNIGHT_INDIGO -> Color(0xFF131729)
                else -> Color(0xFF141824)
            },
            bgMid = when (palette) {
                ThemePalette.CATPPUCCIN -> Color(0xFF181825)
                ThemePalette.MIDNIGHT_INDIGO -> Color(0xFF0E1220)
                else -> Color(0xFF0F131D)
            },
            bgBottom = Color(0xFF0A0D14),
            cardTop = Color(0xCC1E2436),
            cardBottom = Color(0xB3161B29),
            cardBorder = Color(0x33FFFFFF),
            artTop = accent.first,
            artBottom = accent.second,
            btnTop = accent.first,
            btnMid = accent.second,
            btnBottom = accent.second,
            ghostBg = Color(0x33FFFFFF),
            ghostText = Color(0xFFE2E8F0),
            ghostBorder = Color(0x26FFFFFF),
            navBg = Color(0xEB1A2030),
            navPillActive = accent.first.copy(alpha = 0.28f),
            dialogBg = Color(0xFF191F2E),
            textPrimary = Color(0xFFF1F5F9),
            headingInk = Color(0xFFF8FAFC),
            textMuted = Color(0xFFB4BED2),
            textSubtle = Color(0xFF8A96B0),
            accentPrimary = accent.third,
            accentSecondary = accent.first
        )

        ThemeMode.OLED -> NexusColorTokens(
            isDark = true,
            bgTop = Color(0xFF000000),
            bgMid = Color(0xFF000000),
            bgBottom = Color(0xFF050608),
            cardTop = Color(0xFF12141C),
            cardBottom = Color(0xFF0C0E14),
            cardBorder = Color(0x28FFFFFF),
            artTop = accent.first,
            artBottom = accent.second,
            btnTop = accent.first,
            btnMid = accent.second,
            btnBottom = accent.second,
            ghostBg = Color(0x1FFFFFFF),
            ghostText = Color(0xFFE2E8F0),
            ghostBorder = Color(0x22FFFFFF),
            navBg = Color(0xF0101218),
            navPillActive = accent.first.copy(alpha = 0.30f),
            dialogBg = Color(0xFF11131A),
            textPrimary = Color(0xFFF8FAFC),
            headingInk = Color(0xFFFFFFFF),
            textMuted = Color(0xFFA8B3C7),
            textSubtle = Color(0xFF7B879E),
            accentPrimary = accent.third,
            accentSecondary = accent.first
        )
    }
}

object HudColors {
    var tokens by mutableStateOf(resolveTokens(ThemeMode.LIGHT, ThemePalette.FISHY_SLATE))

    val BgTop: Color get() = tokens.bgTop
    val BgMid: Color get() = tokens.bgMid
    val BgBottom: Color get() = tokens.bgBottom
    val BgDeep: Color get() = tokens.bgMid
    val CardTop: Color get() = tokens.cardTop
    val CardBottom: Color get() = tokens.cardBottom
    val SurfaceCard: Color get() = tokens.cardTop
    val SurfaceElevated: Color get() = tokens.ghostBg
    val BorderSubtle: Color get() = tokens.cardBorder
    val ArtTop: Color get() = tokens.artTop
    val ArtBottom: Color get() = tokens.artBottom
    val BtnPrimaryTop: Color get() = tokens.btnTop
    val BtnPrimaryMid: Color get() = tokens.btnMid
    val BtnPrimaryBottom: Color get() = tokens.btnBottom
    val DialogBg: Color get() = tokens.dialogBg
    val NavBg: Color get() = tokens.navBg
    val NavPillActive: Color get() = tokens.navPillActive
    val TextPrimary: Color get() = tokens.textPrimary
    val HeadingInk: Color get() = tokens.headingInk
    val TextMuted: Color get() = tokens.textMuted
    val TextSubtle: Color get() = tokens.textSubtle
    val Cyan: Color get() = tokens.accentPrimary
    val Violet: Color get() = tokens.accentSecondary
    val Emerald = Color(0xFF3BA55D)
    val Amber = Color(0xFFC9852C)
    val Crimson = Color(0xFFD93848)
    val DotIdle = Color(0xFF6B7593)
}

@Composable
fun NexusTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    palette: ThemePalette = ThemePalette.FISHY_SLATE,
    content: @Composable () -> Unit
) {
    val t = resolveTokens(mode, palette)
    HudColors.tokens = t

    val scheme = if (t.isDark) {
        darkColorScheme(
            primary = t.accentPrimary,
            onPrimary = Color.White,
            secondary = t.accentSecondary,
            onSecondary = Color.White,
            tertiary = HudColors.Emerald,
            background = t.bgMid,
            onBackground = t.textPrimary,
            surface = t.cardTop,
            onSurface = t.textPrimary,
            surfaceVariant = t.cardBottom,
            onSurfaceVariant = t.textMuted,
            outline = t.cardBorder,
            error = HudColors.Crimson
        )
    } else {
        lightColorScheme(
            primary = t.accentPrimary,
            onPrimary = Color.White,
            secondary = t.accentSecondary,
            onSecondary = Color.White,
            tertiary = HudColors.Emerald,
            background = t.bgMid,
            onBackground = t.textPrimary,
            surface = t.cardTop,
            onSurface = t.textPrimary,
            surfaceVariant = t.cardBottom,
            onSurfaceVariant = t.textMuted,
            outline = t.cardBorder,
            error = HudColors.Crimson
        )
    }

    MaterialTheme(colorScheme = scheme, content = content)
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
    val shape = RoundedCornerShape(14.dp)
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
                color = if (accentColor == HudColors.BorderSubtle) HudColors.BorderSubtle else accentColor.copy(alpha = 0.55f),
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
    val shape = RoundedCornerShape(10.dp)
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
            .border(1.dp, Color(0x30FFFFFF), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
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
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun FishyGhostPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = HudColors.tokens.ghostText,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = HudColors.tokens.ghostBg,
        border = BorderStroke(1.dp, HudColors.tokens.ghostBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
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
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
