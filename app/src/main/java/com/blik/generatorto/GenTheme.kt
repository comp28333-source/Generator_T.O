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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GenColors {
    val Bg = Color(0xFF181C23)
    val Surface = Color(0xFF202630)
    val Inset = Color(0xFF191E26)
    val Text = Color(0xFFEEF2F7)
    val TextMuted = Color(0xFF8D99AB)
    val Accent = Color(0xFF007AFF)
    val BorderSubtle = Color(0x0FFFFFFF)
    val LightEdge = Color(0x0DFFFFFF)
    val DarkEdge = Color(0x8C000000)

    val Ok = Color(0xFF22C55E)
    val Soon = Color(0xFF38BDF8)
    val Warn = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
}

@Composable
fun NeuCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .shadow(8.dp, shape, ambientColor = GenColors.DarkEdge, spotColor = GenColors.DarkEdge)
            .clip(shape)
            .background(GenColors.Surface)
            .border(1.dp, GenColors.BorderSubtle, shape)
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
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(GenColors.Inset)
            .drawBehind {
                val r = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x55000000), Color.Transparent),
                        startY = 0f,
                        endY = 14f
                    ),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .border(1.dp, GenColors.BorderSubtle, shape)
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
    textColor: Color = GenColors.Text,
    fontSize: TextUnit = 13.sp,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveTextColor = if (isActive) GenColors.Accent else textColor
    val borderColor = if (isActive) GenColors.Accent.copy(alpha = 0.55f) else GenColors.BorderSubtle

    Box(
        modifier = modifier
            .scale(if (pressed) 0.985f else 1f)
            .shadow(
                elevation = if (pressed) 1.dp else 5.dp,
                shape = shape,
                ambientColor = GenColors.DarkEdge,
                spotColor = GenColors.DarkEdge
            )
            .clip(shape)
            .background(if (pressed) GenColors.Inset else GenColors.Surface)
            .border(1.dp, borderColor, shape)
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
                        color = GenColors.TextMuted.copy(alpha = 0.65f),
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
                        color = GenColors.Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(GenColors.Accent),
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
                    color = GenColors.TextMuted,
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
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GenColors.Inset)
            .border(1.dp, GenColors.BorderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = dateRu,
            color = GenColors.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = GenColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(
        text = text,
        color = GenColors.TextMuted,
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
    val (bg, border, titleColor, bodyColor) = when (alert.level) {
        AlertLevel.SOON -> listOf(
            Color(0x2438BDF8),
            GenColors.Soon,
            GenColors.Soon,
            Color(0xFFE0F2FE)
        )
        AlertLevel.TODAY -> listOf(
            Color(0x29F59E0B),
            GenColors.Warn,
            GenColors.Warn,
            Color(0xFFFEF3C7)
        )
        AlertLevel.OVERDUE -> listOf(
            Color(0x2EEF4444),
            GenColors.Danger,
            GenColors.Danger,
            Color(0xFFFEE2E2)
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
