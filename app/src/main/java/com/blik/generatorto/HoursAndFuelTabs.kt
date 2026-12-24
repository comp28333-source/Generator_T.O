package com.blik.generatorto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun HoursTabContent(
    model: GenModel,
    hoursRes: HoursResult,
    onOpenToDate: () -> Unit,
    onWorkHoursChange: (String) -> Unit,
    onWorkMinsChange: (String) -> Unit,
    onIntervalChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val pal = LocalGenPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ДАТА ОСТАННЬОГО ТО:")
            NeuDateTrigger(dateRu = GenCalc.formatRu(model.toDate), onClick = onOpenToDate)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ЧАС РОБОТИ НА ДЕНЬ:")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuNumericField(model.workHours, onWorkHoursChange, "0", Modifier.weight(1f), "Г", false)
                NeuNumericField(model.workMins, onWorkMinsChange, "0", Modifier.weight(1f), "ХВ", false)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("КІЛЬКІСТЬ М/Г ДО НАСТ. ТО:")
            NeuNumericField(model.toInterval, onIntervalChange, "50", allowDecimal = true)
        }

        NeuButton("ОЧИСТИТИ", onClear, Modifier.fillMaxWidth(), textColor = pal.danger)

        NeuInsetBox(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("РЕЗУЛЬТАТ:", color = pal.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                ResultLine("ДАТА ОСТАННЬОГО Т/О: ", hoursRes.toDateRu)
                ResultLine("МИНУЛО ДНІВ: ", "${hoursRes.daysPassed} ДН.")
                ResultLine("ЗАГАЛЬНЕ НАПРАЦЮВАННЯ: ", "${hoursRes.totalH} Г ${hoursRes.totalM} ХВ")
                ResultLine("У ДЕСЯТКОВОМУ ВИГЛЯДІ: ", "${String.format(Locale.US, "%.2f", hoursRes.decimalHours)} МОТОГОДИН")
                ResultLine("БЕЗПЕРЕРВНА РОБОТА: ", "${hoursRes.contDays} ДН. ${hoursRes.contH} Г ${hoursRes.contM} ХВ")

                val statusColor = when (hoursRes.remainStatus) {
                    ToRemainStatus.OK -> pal.ok
                    ToRemainStatus.SOON -> pal.soon
                    ToRemainStatus.WARN -> pal.warn
                    ToRemainStatus.DANGER -> pal.danger
                    ToRemainStatus.NONE -> pal.accent
                }

                hoursRes.remainText?.let { ResultLine("ЗАЛИШОК ДО Т/О: ", it, statusColor) }
                if (hoursRes.intervalHours > 0.0) {
                    ResultLine("НАСТУПНЕ Т/О (${GenCalc.fmtNum(hoursRes.intervalHours)} Г): ", hoursRes.nextToStr, statusColor)
                }
            }
        }
    }
}

@Composable
private fun ResultLine(label: String, value: String, valueColor: Color? = null) {
    val pal = LocalGenPalette.current
    val resolvedColor = valueColor ?: pal.accent
    Text(
        text = buildAnnotatedString {
            append(label)
            withStyle(SpanStyle(color = resolvedColor, fontWeight = FontWeight.Bold)) { append(value) }
        },
        color = pal.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp
    )
}

@Composable
fun FuelTabTopContent(
    model: GenModel,
    fuelRes: FuelResult,
    onOpenFuelDate: () -> Unit,
    onVolumeChange: (String) -> Unit,
    onRateChange: (String) -> Unit,
    onOpenRefuel: () -> Unit,
    onCalcClick: () -> Unit,
    onResetClick: () -> Unit
) {
    val pal = LocalGenPalette.current
    val todayColor = when {
        !fuelRes.isValid -> pal.accent
        fuelRes.todayRemaining <= 0.0 || fuelRes.todayRemaining <= fuelRes.rate -> pal.danger
        fuelRes.warnDays > 0 && fuelRes.todayRemaining <= fuelRes.rate * fuelRes.warnDays -> pal.warn
        else -> pal.ok
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ПОЧ. ДАТА:")
            NeuDateTrigger(dateRu = GenCalc.formatRu(model.fuelDate), onClick = onOpenFuelDate)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ПОТ. ОБ'ЄМ (Л):")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NeuNumericField(model.fuelVolume, onVolumeChange, "Наприклад: 69", Modifier.weight(1f), allowDecimal = true)
                NeuButton("➕", onOpenRefuel, textColor = pal.accent, fontSize = 18.sp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp))
            }
            if (model.lastRefuelNote.isNotEmpty()) {
                val shape = RoundedCornerShape(8.dp)
                Text(
                    text = model.lastRefuelNote, color = pal.ok, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().clip(shape).background(pal.ok.copy(alpha = 0.12f))
                        .border(1.dp, pal.ok.copy(alpha = 0.35f), shape).padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ВИТРАТА НА ДЕНЬ (Л/Д):")
            NeuNumericField(model.fuelRate, onRateChange, "Наприклад: 5", allowDecimal = true)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeuButton("РОЗРАХУВАТИ", onCalcClick, Modifier.weight(1f), textColor = pal.accent)
            NeuButton("СКИНУТИ", onResetClick, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard("НА ДНІВ", fuelRes.daysLabel, pal.accent, Modifier.weight(1f))
            SummaryCard("ЗАКІНЧЕННЯ", fuelRes.endDateRu, pal.accent, Modifier.weight(1f))
            SummaryCard("НА СЬОГОДНІ", fuelRes.todayLabel, todayColor, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val pal = LocalGenPalette.current
    NeuInsetBox(modifier = modifier, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = pal.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun FuelTableHeaderRow() {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape).background(pal.inset).border(1.dp, pal.borderSubtle, shape)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableHeaderCell("№", 0.55f)
        TableHeaderCell("ДАТА", 1.35f)
        TableHeaderCell("ПОЧ. (Л)", 0.9f)
        TableHeaderCell("ВИТР. (Л)", 0.9f)
        TableHeaderCell("ЗАЛ. (Л)", 0.9f)
    }
}

@Composable
private fun RowScope.TableHeaderCell(text: String, weight: Float) {
    val pal = LocalGenPalette.current
    Text(text, color = pal.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(weight))
}

@Composable
fun FuelTableDataRow(row: FuelRow, rate: Double, warnDays: Int) {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(8.dp)
    val bg = if (row.isToday) pal.accent.copy(alpha = 0.14f) else pal.surface
    val border = if (row.isToday) pal.accent else pal.borderSubtle
    val remColor = when {
        row.endVol <= 0.0 || row.endVol <= rate -> pal.danger
        warnDays > 0 && row.endVol <= rate * warnDays -> pal.warn
        else -> pal.ok
    }

    Row(
        modifier = Modifier.fillMaxWidth().clip(shape).background(bg)
            .border(if (row.isToday) 1.5.dp else 1.dp, border, shape).padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(row.index.toString(), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.55f))
        Text(
            if (row.isToday) "${row.dateRu} 📍" else row.dateRu, color = pal.text, fontSize = 12.sp,
            fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1.35f)
        )
        Text(GenCalc.fmtNum(row.startVol), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
        Text(GenCalc.fmtNum(row.spend), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
        Text(GenCalc.fmtNum(row.endVol), color = remColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
    }
}
