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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.ThemeMode
import io.nexusclone.data.ThemePalette

/**
 * Axiom-inspired ultra-crisp neutral design system with strict surface elevation hierarchy:
 * canvas -> surface -> panel (cards) -> raised (inputs/secondary controls) -> selected.
 */
data class NexusColorTokens(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val strongBorder: Color,
    val inputBg: Color,
    val selectedBg: Color,
    val artTop: Color,
    val artBottom: Color,
    val btnTop: Color,
    val btnMid: Color,
    val btnBottom: Color,
    val onPrimary: Color,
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
    val accentSecondary: Color,
    val metricOnline: Color,
    val metricAccounts: Color,
    val metricHolding: Color,
    val metricStopped: Color,
    val danger: Color
)

fun resolveTokens(mode: ThemeMode, palette: ThemePalette): NexusColorTokens {
    val isLight = mode == ThemeMode.LIGHT

    // Axiom's 7 signature themes (Axiom, Deep Sea, Honeycomb, Moss, Cherry Cola, Frost, Sorbet)
    val (primaryFill, primarySecondary, onPrimaryColor) = when (palette) {
        ThemePalette.AXIOM -> if (isLight) {
            Triple(Color(0xFF171717), Color(0xFF343434), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFFF5F5F5), Color(0xFFDEDEDE), Color(0xFF151515))
        }
        ThemePalette.DEEP_SEA -> if (isLight) {
            Triple(Color(0xFF0369A1), Color(0xFF075985), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF041A27))
        }
        ThemePalette.HONEYCOMB -> if (isLight) {
            Triple(Color(0xFFB45309), Color(0xFF92400E), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFFFBBF24), Color(0xFFD97706), Color(0xFF1C1302))
        }
        ThemePalette.MOSS -> if (isLight) {
            Triple(Color(0xFF15803D), Color(0xFF166534), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFF4ADE80), Color(0xFF22C55E), Color(0xFF052010))
        }
        ThemePalette.CHERRY_COLA -> if (isLight) {
            Triple(Color(0xFFBE123C), Color(0xFF9F1239), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF24060D))
        }
        ThemePalette.FROST -> if (isLight) {
            Triple(Color(0xFF475569), Color(0xFF334155), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFFBAE6FD), Color(0xFF7DD3FC), Color(0xFF082032))
        }
        ThemePalette.SORBET -> if (isLight) {
            Triple(Color(0xFF9333EA), Color(0xFF7E22CE), Color(0xFFFFFFFF))
        } else {
            Triple(Color(0xFFC084FC), Color(0xFFA855F7), Color(0xFF1B0829))
        }
    }

    return when (mode) {
        ThemeMode.LIGHT -> NexusColorTokens(
            isDark = false,
            bgTop = Color(0xFFF6F6F6),
            bgMid = Color(0xFFF6F6F6),
            bgBottom = Color(0xFFF2F2F2),
            cardTop = Color(0xFFFFFFFF),
            cardBottom = Color(0xFFFBFBFB),
            cardBorder = Color(0xFFDCDCDC),
            strongBorder = Color(0xFFC4C4C4),
            inputBg = Color(0xFFFFFFFF),
            selectedBg = Color(0xFFE5E5E5),
            artTop = primaryFill,
            artBottom = primarySecondary,
            btnTop = primaryFill,
            btnMid = primaryFill,
            btnBottom = primarySecondary,
            onPrimary = onPrimaryColor,
            ghostBg = Color(0xFFFFFFFF),
            ghostText = Color(0xFF171717),
            ghostBorder = Color(0xFFC4C4C4),
            navBg = Color(0xFFFBFBFB),
            navPillActive = Color(0xFFE8E8E8),
            dialogBg = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF171717),
            headingInk = Color(0xFF111111),
            textMuted = Color(0xFF525252),
            textSubtle = Color(0xFF737373),
            accentPrimary = primaryFill,
            accentSecondary = primarySecondary,
            metricOnline = Color(0xFF076D4A),
            metricAccounts = Color(0xFF236199),
            metricHolding = Color(0xFF7A5900),
            metricStopped = Color(0xFF944B1C),
            danger = Color(0xFFB3372F)
        )

        ThemeMode.DARK -> NexusColorTokens(
            isDark = true,
            bgTop = Color(0xFF0A0A0A),
            bgMid = Color(0xFF0A0A0A),
            bgBottom = Color(0xFF0D0D0D),
            cardTop = Color(0xFF151515),
            cardBottom = Color(0xFF111111),
            cardBorder = Color(0xFF292929),
            strongBorder = Color(0xFF393939),
            inputBg = Color(0xFF1C1C1C),
            selectedBg = Color(0xFF262626),
            artTop = primaryFill,
            artBottom = primarySecondary,
            btnTop = primaryFill,
            btnMid = primaryFill,
            btnBottom = primarySecondary,
            onPrimary = onPrimaryColor,
            ghostBg = Color(0xFF1C1C1C),
            ghostText = Color(0xFFF5F5F5),
            ghostBorder = Color(0xFF393939),
            navBg = Color(0xFF101010),
            navPillActive = Color(0xFF242424),
            dialogBg = Color(0xFF151515),
            textPrimary = Color(0xFFF5F5F5),
            headingInk = Color(0xFFFFFFFF),
            textMuted = Color(0xFFA7A7A7),
            textSubtle = Color(0xFF7A7A7A),
            accentPrimary = primaryFill,
            accentSecondary = primarySecondary,
            metricOnline = Color(0xFF58D7A1),
            metricAccounts = Color(0xFF75BAF5),
            metricHolding = Color(0xFFE6CA75),
            metricStopped = Color(0xFFF0AB77),
            danger = Color(0xFFC9453D)
        )

        ThemeMode.OLED -> NexusColorTokens(
            isDark = true,
            bgTop = Color(0xFF000000),
            bgMid = Color(0xFF000000),
            bgBottom = Color(0xFF000000),
            cardTop = Color(0xFF0E0E0E),
            cardBottom = Color(0xFF0A0A0A),
            cardBorder = Color(0xFF242424),
            strongBorder = Color(0xFF363636),
            inputBg = Color(0xFF161616),
            selectedBg = Color(0xFF222222),
            artTop = primaryFill,
            artBottom = primarySecondary,
            btnTop = primaryFill,
            btnMid = primaryFill,
            btnBottom = primarySecondary,
            onPrimary = onPrimaryColor,
            ghostBg = Color(0xFF141414),
            ghostText = Color(0xFFF5F5F5),
            ghostBorder = Color(0xFF303030),
            navBg = Color(0xFF080808),
            navPillActive = Color(0xFF1F1F1F),
            dialogBg = Color(0xFF101010),
            textPrimary = Color(0xFFF5F5F5),
            headingInk = Color(0xFFFFFFFF),
            textMuted = Color(0xFFA3A3A3),
            textSubtle = Color(0xFF737373),
            accentPrimary = primaryFill,
            accentSecondary = primarySecondary,
            metricOnline = Color(0xFF58D7A1),
            metricAccounts = Color(0xFF75BAF5),
            metricHolding = Color(0xFFE6CA75),
            metricStopped = Color(0xFFF0AB77),
            danger = Color(0xFFC9453D)
        )
    }
}

object HudColors {
    var tokens by mutableStateOf(resolveTokens(ThemeMode.DARK, ThemePalette.AXIOM))

    val BgTop: Color get() = tokens.bgTop
    val BgMid: Color get() = tokens.bgMid
    val BgBottom: Color get() = tokens.bgBottom
    val BgDeep: Color get() = tokens.bgMid
    val CardTop: Color get() = tokens.cardTop
    val CardBottom: Color get() = tokens.cardBottom
    val SurfaceCard: Color get() = tokens.cardTop
    val SurfaceElevated: Color get() = tokens.inputBg
    val BorderSubtle: Color get() = tokens.cardBorder
    val BorderStrong: Color get() = tokens.strongBorder
    val ArtTop: Color get() = tokens.artTop
    val ArtBottom: Color get() = tokens.artBottom
    val BtnPrimaryTop: Color get() = tokens.btnTop
    val BtnPrimaryMid: Color get() = tokens.btnMid
    val BtnPrimaryBottom: Color get() = tokens.btnBottom
    val OnPrimary: Color get() = tokens.onPrimary
    val DialogBg: Color get() = tokens.dialogBg
    val NavBg: Color get() = tokens.navBg
    val NavPillActive: Color get() = tokens.navPillActive
    val TextPrimary: Color get() = tokens.textPrimary
    val HeadingInk: Color get() = tokens.headingInk
    val TextMuted: Color get() = tokens.textMuted
    val TextSubtle: Color get() = tokens.textSubtle
    val Cyan: Color get() = tokens.metricAccounts
    val Violet: Color get() = tokens.accentPrimary
    val Emerald: Color get() = tokens.metricOnline
    val Amber: Color get() = tokens.metricHolding
    val Peach: Color get() = tokens.metricStopped
    val Crimson: Color get() = tokens.danger
    val DotIdle: Color get() = tokens.textSubtle
}

@Composable
fun nexusTextFieldColors(): TextFieldColors {
    val t = HudColors.tokens
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = t.textPrimary,
        unfocusedTextColor = t.textPrimary,
        disabledTextColor = t.textSubtle,
        cursorColor = t.accentPrimary,
        focusedContainerColor = t.inputBg,
        unfocusedContainerColor = t.inputBg,
        disabledContainerColor = t.cardBottom,
        focusedBorderColor = t.accentPrimary,
        unfocusedBorderColor = t.strongBorder,
        disabledBorderColor = t.cardBorder,
        focusedLabelColor = t.textPrimary,
        unfocusedLabelColor = t.textMuted,
        focusedPlaceholderColor = t.textSubtle,
        unfocusedPlaceholderColor = t.textSubtle,
        focusedLeadingIconColor = t.textPrimary,
        unfocusedLeadingIconColor = t.textMuted,
        focusedTrailingIconColor = t.textPrimary,
        unfocusedTrailingIconColor = t.textMuted
    )
}

@Composable
fun nexusChipColors(): SelectableChipColors {
    val t = HudColors.tokens
    return FilterChipDefaults.filterChipColors(
        containerColor = t.inputBg,
        labelColor = t.textMuted,
        iconColor = t.textMuted,
        selectedContainerColor = t.selectedBg,
        selectedLabelColor = t.headingInk,
        selectedLeadingIconColor = t.headingInk
    )
}

@Composable
fun NexusTheme(
    mode: ThemeMode = ThemeMode.DARK,
    palette: ThemePalette = ThemePalette.AXIOM,
    content: @Composable () -> Unit
) {
    val t = resolveTokens(mode, palette)
    HudColors.tokens = t

    val scheme = if (t.isDark) {
        darkColorScheme(
            primary = t.accentPrimary,
            onPrimary = t.onPrimary,
            primaryContainer = t.selectedBg,
            onPrimaryContainer = t.headingInk,
            secondary = t.accentSecondary,
            onSecondary = t.onPrimary,
            secondaryContainer = t.selectedBg,
            onSecondaryContainer = t.headingInk,
            tertiary = t.metricOnline,
            onTertiary = Color.Black,
            background = t.bgMid,
            onBackground = t.textPrimary,
            surface = t.cardTop,
            onSurface = t.textPrimary,
            surfaceVariant = t.inputBg,
            onSurfaceVariant = t.textMuted,
            surfaceContainerLowest = t.bgTop,
            surfaceContainerLow = t.cardBottom,
            surfaceContainer = t.cardTop,
            surfaceContainerHigh = t.inputBg,
            surfaceContainerHighest = t.selectedBg,
            outline = t.strongBorder,
            outlineVariant = t.cardBorder,
            error = t.danger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = t.accentPrimary,
            onPrimary = t.onPrimary,
            primaryContainer = t.selectedBg,
            onPrimaryContainer = t.headingInk,
            secondary = t.accentSecondary,
            onSecondary = t.onPrimary,
            secondaryContainer = t.selectedBg,
            onSecondaryContainer = t.headingInk,
            tertiary = t.metricOnline,
            onTertiary = Color.White,
            background = t.bgMid,
            onBackground = t.textPrimary,
            surface = t.cardTop,
            onSurface = t.textPrimary,
            surfaceVariant = t.inputBg,
            onSurfaceVariant = t.textMuted,
            surfaceContainerLowest = t.cardTop,
            surfaceContainerLow = t.cardBottom,
            surfaceContainer = t.cardTop,
            surfaceContainerHigh = t.inputBg,
            surfaceContainerHighest = t.selectedBg,
            outline = t.strongBorder,
            outlineVariant = t.cardBorder,
            error = t.danger,
            onError = Color.White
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
            .background(HudColors.BgMid),
        content = content
    )
}

@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    accentColor: Color = HudColors.BorderSubtle,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(HudColors.CardTop)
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
    val fg = if (enabled) HudColors.OnPrimary else HudColors.TextMuted
    val bg = if (enabled) HudColors.BtnPrimaryMid else HudColors.tokens.selectedBg
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (enabled) HudColors.BtnPrimaryMid else HudColors.BorderSubtle, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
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
                    color = fg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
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
        CompositionLocalProvider(LocalContentColor provides textColor) {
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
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

/**
 * Razor-sharp Axiom selectable pill chip — replaces chunky Material3 FilterChips everywhere.
 */
@Composable
fun AxiomPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null
) {
    val t = HudColors.tokens
    val shape = RoundedCornerShape(8.dp)
    val bg = if (selected) t.selectedBg else t.inputBg
    val border = if (selected) t.accentPrimary.copy(alpha = 0.7f) else t.cardBorder
    val fg = if (selected) t.headingInk else t.textMuted
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}
