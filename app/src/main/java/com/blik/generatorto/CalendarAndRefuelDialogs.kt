package com.blik.generatorto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
fun CalendarPickerDialog(
    initialIso: String,
    onSelectIso: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedDate = remember(initialIso) { GenCalc.parseIso(initialIso) }
    val today = remember { LocalDate.now() }
    var viewMonth by remember(initialIso) {
        mutableStateOf(YearMonth.of(selectedDate.year, selectedDate.monthValue))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 360.dp),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NeuButton(
                    text = "◀",
                    onClick = { viewMonth = viewMonth.minusMonths(1) },
                    modifier = Modifier.size(38.dp),
                    contentPadding = PaddingValues(0.dp)
                )
                Text(
                    text = "${GenCalc.MONTHS_FULL[viewMonth.monthValue - 1].uppercase()} ${viewMonth.year}",
                    color = GenColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                NeuButton(
                    text = "▶",
                    onClick = { viewMonth = viewMonth.plusMonths(1) },
                    modifier = Modifier.size(38.dp),
                    contentPadding = PaddingValues(0.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС").forEach { wd ->
                    Text(
                        text = wd,
                        color = GenColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val firstOfMonth = viewMonth.atDay(1)
            val startOffset = (firstOfMonth.dayOfWeek.value - 1) // 0=Mon..6=Sun
            val daysInMonth = viewMonth.lengthOfMonth()
            val prevMonth = viewMonth.minusMonths(1)
            val prevMonthDays = prevMonth.lengthOfMonth()
            val nextMonth = viewMonth.plusMonths(1)

            val cells = buildList {
                for (i in startOffset - 1 downTo 0) {
                    add(prevMonth.atDay(prevMonthDays - i) to true)
                }
                for (d in 1..daysInMonth) {
                    add(viewMonth.atDay(d) to false)
                }
                val rem = (7 - (size % 7)) % 7
                for (d in 1..rem) {
                    add(nextMonth.atDay(d) to true)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        week.forEach { (date, isMuted) ->
                            val isToday = date == today
                            val isSelected = date == selectedDate
                            val shape = RoundedCornerShape(8.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .alpha(if (isMuted) 0.32f else 1f)
                                    .clip(shape)
                                    .background(if (isSelected) GenColors.Accent else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (isToday && !isSelected) GenColors.Accent else Color.Transparent,
                                        shape = shape
                                    )
                                    .clickable {
                                        onSelectIso(date.toString())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    color = when {
                                        isSelected -> Color.White
                                        isToday -> GenColors.Accent
                                        else -> GenColors.Text
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeuButton(
                    text = "СЕГОДНЯ",
                    onClick = { onSelectIso(LocalDate.now().toString()) },
                    textColor = GenColors.Accent,
                    modifier = Modifier.weight(1f)
                )
                NeuButton(
                    text = "ЗАКРЫТЬ",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun RefuelDialog(
    model: GenModel,
    onConfirm: (addedLiters: Double, mode: RefuelMode) -> Unit,
    onDismiss: () -> Unit
) {
    val now = remember { LocalTime.now() }
    var refuelMode by remember {
        mutableStateOf(if (now.hour < 13) RefuelMode.BEFORE else RefuelMode.AFTER)
    }
    var amountText by remember { mutableStateOf("") }
    val snap = remember(model) { GenCalc.getTodayFuelSnapshot(model) }
    val added = GenCalc.parseDoubleSafe(amountText).let { if (it.isFinite() && it > 0.0) it else 0.0 }

    val (newStart, newEnd) = remember(snap, added, refuelMode) {
        if (refuelMode == RefuelMode.BEFORE) {
            val ns = GenCalc.round2(snap.todayStart + added)
            val spend = if (snap.rate > 0.0) minOf(ns, snap.rate) else 0.0
            val ne = maxOf(0.0, GenCalc.round2(ns - spend))
            ns to ne
        } else {
            val ne = GenCalc.round2(snap.todayEnd + added)
            val ns = GenCalc.round2(ne + snap.rate)
            ns to ne
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 380.dp),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = "ПОСТУПЛЕНИЕ ТОПЛИВА (+)",
                color = GenColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("ДОБАВИТЬ ТОПЛИВА (Л):")
                NeuNumericField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    placeholder = "Например: 20",
                    allowDecimal = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val hh = now.hour.toString().padStart(2, '0')
                val mm = now.minute.toString().padStart(2, '0')
                FieldLabel("ТЕКУЩЕЕ ВРЕМЯ ($hh:$mm) — ${if (refuelMode == RefuelMode.BEFORE) "ДО ОБЕДА" else "ПОСЛЕ ОБЕДА"}:")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeuButton(
                        text = "ДО ОБЕДА (К НАЧ.)",
                        onClick = { refuelMode = RefuelMode.BEFORE },
                        isActive = refuelMode == RefuelMode.BEFORE,
                        fontSize = 11.sp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    )
                    NeuButton(
                        text = "ПОСЛЕ ОБЕДА (К ОСТ.)",
                        onClick = { refuelMode = RefuelMode.AFTER },
                        isActive = refuelMode == RefuelMode.AFTER,
                        fontSize = 11.sp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            NeuInsetBox(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "СЕГОДНЯ (${GenCalc.formatRu(snap.todayIso)}): БЫЛО НАЧ. ${GenCalc.fmtNum(snap.todayStart)} л / ОСТ. ${GenCalc.fmtNum(snap.todayEnd)} л",
                        color = GenColors.Text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = "ПОСЛЕ +${GenCalc.fmtNum(added)} л (${if (refuelMode == RefuelMode.BEFORE) "ДО ОБЕДА" else "ПОСЛЕ ОБЕДА"}):",
                        color = GenColors.Text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "НОВЫЙ ТЕК. ОБЪЕМ (НАЧ. СЕГОДНЯ): ${GenCalc.fmtNum(newStart)} л → ОСТ. СЕГОДНЯ: ${GenCalc.fmtNum(newEnd)} л",
                        color = GenColors.Ok,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp
                    )
                    if (refuelMode == RefuelMode.AFTER && snap.rate > 0.0) {
                        Text(
                            text = "Учтена разница на суточный расход (+${GenCalc.fmtNum(snap.rate)} л в ТЕК. ОБЪЕМ), чтобы ОСТ. на конец дня остался ${GenCalc.fmtNum(newEnd)} л.",
                            color = GenColors.TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeuButton(
                    text = "ДОБАВИТЬ",
                    onClick = { onConfirm(added, refuelMode) },
                    textColor = GenColors.Accent,
                    modifier = Modifier.weight(1f)
                )
                NeuButton(
                    text = "ОТМЕНА",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
