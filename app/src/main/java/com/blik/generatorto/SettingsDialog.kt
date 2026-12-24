package com.blik.generatorto

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    model: GenModel,
    hasNotifPerm: Boolean,
    onEnableNotif: () -> Unit,
    onUpdateSettings: (GenModel) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        WithGenTheme(model) {
            val pal = LocalGenPalette.current
            val scalePct = (model.fontScale * 100f).roundToInt()
            NeuCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 400.dp),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "НАЛАШТУВАННЯ",
                        color = pal.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FieldLabel("РЕЖИМ ТЕМИ:")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeuButton(
                                "🌙 ТЕМНА",
                                { onUpdateSettings(model.copy(isDarkTheme = true)) },
                                Modifier.weight(1f), isActive = model.isDarkTheme, fontSize = 12.sp
                            )
                            NeuButton(
                                "☀️ СВІТЛА",
                                { onUpdateSettings(model.copy(isDarkTheme = false)) },
                                Modifier.weight(1f), isActive = !model.isDarkTheme, fontSize = 12.sp
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FieldLabel("СТИЛЬ ТЕМИ:")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeStyle.entries.forEach { st ->
                                NeuButton(
                                    st.label,
                                    { onUpdateSettings(model.copy(themeStyle = st.id)) },
                                    Modifier.weight(1f),
                                    isActive = model.themeStyle == st.id,
                                    fontSize = 11.sp,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FieldLabel("РОЗМІР ШРИФТУ ($scalePct%):")
                        NeuInsetBox(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Slider(
                                value = model.fontScale.coerceIn(0.85f, 1.35f),
                                onValueChange = { raw ->
                                    val snapped = (raw * 20f).roundToInt() / 20f
                                    onUpdateSettings(model.copy(fontScale = snapped))
                                },
                                valueRange = 0.85f..1.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = pal.accent,
                                    activeTrackColor = pal.accent,
                                    inactiveTrackColor = pal.textMuted.copy(alpha = 0.3f)
                                )
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.85f to "85%", 1.0f to "100%", 1.15f to "115%", 1.30f to "130%").forEach { (sc, lbl) ->
                                NeuButton(
                                    lbl,
                                    { onUpdateSettings(model.copy(fontScale = sc)) },
                                    Modifier.weight(1f),
                                    isActive = abs(model.fontScale - sc) < 0.03f,
                                    fontSize = 11.sp,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FieldLabel("СПОВІЩЕННЯ ПРО Т/О ТА ПАЛИВО:")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FieldLabel("Т/О ЗА (ДНІВ):")
                                NeuNumericField(
                                    value = model.toNotifyDays,
                                    onValueChange = { v -> onUpdateSettings(model.copy(toNotifyDays = v)) },
                                    placeholder = "2",
                                    unitTag = "ДН.",
                                    allowDecimal = false
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FieldLabel("ПАЛИВО ЗА (ДНІВ):")
                                NeuNumericField(
                                    value = model.fuelNotifyDays,
                                    onValueChange = { v -> onUpdateSettings(model.copy(fuelNotifyDays = v)) },
                                    placeholder = "2",
                                    unitTag = "ДН.",
                                    allowDecimal = false
                                )
                            }
                        }
                        Text(
                            text = "Помаранчевий — на підході Т/О або закінчується паливо; Червоний — пропущено Т/О або палива залишилось ≤ 1 дня.",
                            color = pal.textMuted,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }

                    NeuInsetBox(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (hasNotifPerm) "ШТОРКА ANDROID: УВІМКНЕНО" else "ШТОРКА ANDROID: ПОТРІБЕН ДОЗВІЛ",
                                color = pal.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            NeuButton(
                                text = if (hasNotifPerm) "🔔 ТЕСТ" else "🔔 УВІМК.",
                                onClick = onEnableNotif,
                                textColor = pal.accent,
                                fontSize = 11.sp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuButton(
                            "СКИНУТИ",
                            {
                                onUpdateSettings(
                                    model.copy(
                                        themeStyle = "relief",
                                        isDarkTheme = true,
                                        fontScale = 1.0f,
                                        toNotifyDays = "2",
                                        fuelNotifyDays = "2"
                                    )
                                )
                            },
                            Modifier.weight(1f),
                            textColor = pal.danger
                        )
                        NeuButton("ГОТОВО", onDismiss, Modifier.weight(1f), textColor = pal.accent)
                    }
                }
            }
        }
    }
}
