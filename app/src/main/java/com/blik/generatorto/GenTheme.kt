package com.blik.generatorto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeStyle(val id: String, val label: String) {
    RELIEF("relief", "3D РЕЛЬЄФ"),
    AERO("aero", "AERO"),
    GLASS("glass", "GLASS");

    companion object {
        fun fromId(id: String): ThemeStyle = entries.firstOrNull { it.id == id } ?: RELIEF
    }
}

data class GenPalette(
    val style: ThemeStyle,
    val isDark: Boolean,
    val bg: Color,
    val bgBrush: Brush,
    val surface: Color,
    val cardBrush: Brush,
    val btnBrush: Brush,
    val inset: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val borderSubtle: Color,
    val topHighlight: Color,
    val shadowEdge: Color,
    val ok: Color,
    val soon: Color,
    val warn: Color,
    val danger: Color
)

fun resolveGenPalette(styleId: String, isDark: Boolean): GenPalette {
    val style = ThemeStyle.fromId(styleId)
    return when (style) {
        ThemeStyle.RELIEF -> if (isDark) {
            GenPalette(
                style = style,
                isDark = true,
                bg = Color(0xFF181C23),
                bgBrush = SolidColor(Color(0xFF181C23)),
                surface = Color(0xFF202630),
                cardBrush = SolidColor(Color(0xFF202630)),
                btnBrush = Brush.verticalGradient(listOf(Color(0xFF242B36), Color(0xFF1D222C))),
                inset = Color(0xFF191E26),
                text = Color(0xFFEEF2F7),
                textMuted = Color(0xFF8D99AB),
                accent = Color(0xFF007AFF),
                borderSubtle = Color(0x14FFFFFF),
                topHighlight = Color(0x14FFFFFF),
                shadowEdge = Color(0x99000000),
                ok = Color(0xFF22C55E),
                soon = Color(0xFF38BDF8),
                warn = Color(0xFFF59E0B),
                danger = Color(0xFFEF4444)
            )
        } else {
            GenPalette(
                style = style,
                isDark = false,
                bg = Color(0xFFE3E8F0),
                bgBrush = SolidColor(Color(0xFFE3E8F0)),
                surface = Color(0xFFEDF1F7),
                cardBrush = SolidColor(Color(0xFFEDF1F7)),
                btnBrush = Brush.verticalGradient(listOf(Color(0xFFF6F9FC), Color(0xFFE3E8F0))),
                inset = Color(0xFFD9E0EB),
                text = Color(0xFF1A2230),
                textMuted = Color(0xFF5A677A),
                accent = Color(0xFF007AFF),
                borderSubtle = Color(0x1F000000),
                topHighlight = Color(0xCCFFFFFF),
                shadowEdge = Color(0x38000000),
                ok = Color(0xFF16A34A),
                soon = Color(0xFF0284C7),
                warn = Color(0xFFD97706),
                danger = Color(0xFFDC2626)
            )
        }

        ThemeStyle.AERO -> if (isDark) {
            GenPalette(
                style = style,
                isDark = true,
                bg = Color(0xFF0D1726),
                bgBrush = Brush.verticalGradient(
                    listOf(Color(0xFF12233B), Color(0xFF0B1422), Color(0xFF0E1D31))
                ),
                surface = Color(0xFF182942),
                cardBrush = Brush.verticalGradient(
                    listOf(Color(0xFF233B5E), Color(0xFF142338))
                ),
                btnBrush = Brush.verticalGradient(
                    listOf(Color(0xFF2B4770), Color(0xFF182B47))
                ),
                inset = Color(0xCC0D1829),
                text = Color(0xFFF0F7FF),
                textMuted = Color(0xFF9BB6D4),
                accent = Color(0xFF38BDF8),
                borderSubtle = Color(0x4D7DD3FC),
                topHighlight = Color(0x38FFFFFF),
                shadowEdge = Color(0xAA040A14),
                ok = Color(0xFF34D399),
                soon = Color(0xFF38BDF8),
                warn = Color(0xFFFBBF24),
                danger = Color(0xFFF87171)
            )
        } else {
            GenPalette(
                style = style,
                isDark = false,
                bg = Color(0xFFD4E7FA),
                bgBrush = Brush.verticalGradient(
                    listOf(Color(0xFFC9E2FB), Color(0xFFEAF4FF), Color(0xFFD5E9FC))
                ),
                surface = Color(0xFFF2F8FF),
                cardBrush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFE2EFFC))
                ),
                btnBrush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFD7E8FA))
                ),
                inset = Color(0xFFD8E7F7),
                text = Color(0xFF0F243D),
                textMuted = Color(0xFF4A6685),
                accent = Color(0xFF0284C7),
                borderSubtle = Color(0x4D0284C7),
                topHighlight = Color(0xE6FFFFFF),
                shadowEdge = Color(0x330B3B66),
                ok = Color(0xFF15803D),
                soon = Color(0xFF0284C7),
                warn = Color(0xFFD97706),
                danger = Color(0xFFDC2626)
            )
        }

        ThemeStyle.GLASS -> if (isDark) {
            GenPalette(
                style = style,
                isDark = true,
                bg = Color(0xFF0F172A),
                bgBrush = Brush.linearGradient(
                    listOf(Color(0xFF13223F), Color(0xFF0E1526), Color(0xFF19213A))
                ),
                surface = Color(0x881E293B),
                cardBrush = Brush.linearGradient(
                    listOf(Color(0x99283750), Color(0x77162032))
                ),
                btnBrush = Brush.linearGradient(
                    listOf(Color(0xAA334663), Color(0x801D2A3E))
                ),
                inset = Color(0x880B1220),
                text = Color(0xFFF1F5F9),
                textMuted = Color(0xFFA5B4CB),
                accent = Color(0xFF60A5FA),
                borderSubtle = Color(0x38FFFFFF),
                topHighlight = Color(0x28FFFFFF),
                shadowEdge = Color(0x77000000),
                ok = Color(0xFF4ADE80),
                soon = Color(0xFF38BDF8),
                warn = Color(0xFFFBBF24),
                danger = Color(0xFFF87171)
            )
        } else {
            GenPalette(
                style = style,
                isDark = false,
                bg = Color(0xFFE6F0FA),
                bgBrush = Brush.linearGradient(
                    listOf(Color(0xFFD6E6FA), Color(0xFFF2F7FF), Color(0xFFD9F0F4))
                ),
                surface = Color(0xB8FFFFFF),
                cardBrush = Brush.linearGradient(
                    listOf(Color(0xCCFFFFFF), Color(0x99F1F6FC))
                ),
                btnBrush = Brush.linearGradient(
                    listOf(Color(0xDDFFFFFF), Color(0xA6E9F1FA))
                ),
                inset = Color(0x99DDE8F5),
                text = Color(0xFF142136),
                textMuted = Color(0xFF53657E),
                accent = Color(0xFF007AFF),
                borderSubtle = Color(0xAAFFFFFF),
                topHighlight = Color(0xDDFFFFFF),
                shadowEdge = Color(0x241B3A5C),
                ok = Color(0xFF16A34A),
                soon = Color(0xFF0284C7),
                warn = Color(0xFFD97706),
                danger = Color(0xFFDC2626)
            )
        }
    }
}

val LocalGenPalette = staticCompositionLocalOf { resolveGenPalette("relief", true) }

@Composable
fun WithGenTheme(
    model: GenModel,
    content: @Composable () -> Unit
) {
    val palette = remember(model.themeStyle, model.isDarkTheme) {
        resolveGenPalette(model.themeStyle, model.isDarkTheme)
    }
    val baseDensity = LocalDensity.current
    val clampedScale = model.fontScale.coerceIn(0.85f, 1.35f)
    val scaledDensity = remember(baseDensity, clampedScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * clampedScale
        )
    }
    CompositionLocalProvider(
        LocalGenPalette provides palette,
        LocalDensity provides scaledDensity,
        content = content
    )
}

@Composable
fun NeuCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val elevation = when (pal.style) {
        ThemeStyle.RELIEF -> 8.dp
        ThemeStyle.AERO -> 7.dp
        ThemeStyle.GLASS -> 4.dp
    }
    Column(
        modifier = modifier
            .shadow(elevation, shape, ambientColor = pal.shadowEdge, spotColor = pal.shadowEdge)
            .clip(shape)
            .background(pal.cardBrush)
            .drawBehind {
                val r = cornerRadius.toPx()
                if (pal.style == ThemeStyle.AERO) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(pal.topHighlight.copy(alpha = 0.22f), Color.Transparent)
                        ),
                        cornerRadius = CornerRadius(r, r),
                        size = Size(size.width, size.height * 0.35f)
                    )
                }
            }
            .border(1.dp, pal.borderSubtle, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
fun NeuInsetBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(pal.inset)
            .drawBehind {
                val r = cornerRadius.toPx()
                val topShade = if (pal.isDark) Color(0x55000000) else Color(0x22000000)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topShade, Color.Transparent),
                        startY = 0f,
                        endY = 16f
                    ),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .border(1.dp, pal.borderSubtle, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun NeuButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    textColor: Color? = null,
    fontSize: TextUnit = 13.sp,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
) {
    val pal = LocalGenPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveTextColor = when {
        isActive -> pal.accent
        textColor != null -> textColor
        else -> pal.text
    }
    val borderColor = if (isActive) pal.accent.copy(alpha = 0.7f) else pal.borderSubtle

    Box(
        modifier = modifier
            .scale(if (pressed) 0.985f else 1f)
            .shadow(
                elevation = if (pressed) 1.dp else if (pal.style == ThemeStyle.GLASS) 3.dp else 5.dp,
                shape = shape,
                ambientColor = pal.shadowEdge,
                spotColor = pal.shadowEdge
            )
            .clip(shape)
            .background(if (pressed) SolidColor(pal.inset) else pal.btnBrush)
            .drawBehind {
                if (!pressed && pal.style == ThemeStyle.AERO) {
                    val r = cornerRadius.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(pal.topHighlight.copy(alpha = 0.32f), Color.Transparent)
                        ),
                        cornerRadius = CornerRadius(r, r),
                        size = Size(size.width, size.height * 0.52f)
                    )
                }
            }
            .border(if (isActive) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = effectiveTextColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeuNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    unitTag: String? = null,
    allowDecimal: Boolean = true
) {
    val pal = LocalGenPalette.current
    NeuInsetBox(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = pal.textMuted.copy(alpha = 0.65f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { raw ->
                        val filtered = if (allowDecimal) {
                            raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                        } else {
                            raw.filter { it.isDigit() }
                        }
                        onValueChange(filtered)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = pal.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(pal.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!unitTag.isNullOrEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = unitTag,
                    color = pal.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun NeuDateTrigger(
    dateRu: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.inset)
            .border(1.dp, pal.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = dateRu,
            color = pal.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = pal.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    val pal = LocalGenPalette.current
    Text(
        text = text,
        color = pal.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp
    )
}

@Composable
fun AlertBannerCard(
    alert: AppAlert,
    modifier: Modifier = Modifier
) {
    val pal = LocalGenPalette.current
    val (bg, border, titleColor, bodyColor) = when (alert.level) {
        AlertLevel.SOON -> listOf(
            Color(if (pal.isDark) 0x2438BDF8 else 0x220284C7),
            pal.soon,
            pal.soon,
            if (pal.isDark) Color(0xFFE0F2FE) else Color(0xFF0C4A6E)
        )
        AlertLevel.TODAY -> listOf(
            Color(if (pal.isDark) 0x29F59E0B else 0x22D97706),
            pal.warn,
            pal.warn,
            if (pal.isDark) Color(0xFFFEF3C7) else Color(0xFF78350F)
        )
        AlertLevel.OVERDUE -> listOf(
            Color(if (pal.isDark) 0x2EEF4444 else 0x22DC2626),
            pal.danger,
            pal.danger,
            if (pal.isDark) Color(0xFFFEE2E2) else Color(0xFF7F1D1D)
        )
    }
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = alert.title,
            color = titleColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
        Text(
            text = alert.body,
            color = bodyColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 17.sp
        )
    }
}
