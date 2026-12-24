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
    model: GenModel,
    initialIso: String,
    onSelectIso: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedDate = remember(initialIso) { GenCalc.parseIso(initialIso) }
    val today = remember { LocalDate.now() }
    var viewMonth by remember(initialIso) {
        mutableStateOf(YearMonth.of(selectedDate.year, selectedDate.monthValue))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        WithGenTheme(model) {
            val pal = LocalGenPalette.current
            NeuCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).widthIn(max = 360.dp),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NeuButton("◀", { viewMonth = viewMonth.minusMonths(1) }, Modifier.size(38.dp), contentPadding = PaddingValues(0.dp))
                    Text(
                        text = "${GenCalc.MONTHS_FULL[viewMonth.monthValue - 1].uppercase()} ${viewMonth.year}",
                        color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp
                    )
                    NeuButton("▶", { viewMonth = viewMonth.plusMonths(1) }, Modifier.size(38.dp), contentPadding = PaddingValues(0.dp))
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "НД").forEach { wd ->
                        Text(wd, color = pal.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }

                val firstOfMonth = viewMonth.atDay(1)
                val startOffset = firstOfMonth.dayOfWeek.value - 1
                val daysInMonth = viewMonth.lengthOfMonth()
                val prevMonth = viewMonth.minusMonths(1)
                val prevMonthDays = prevMonth.lengthOfMonth()
                val nextMonth = viewMonth.plusMonths(1)

                val cells = buildList {
                    for (i in startOffset - 1 downTo 0) add(prevMonth.atDay(prevMonthDays - i) to true)
                    for (d in 1..daysInMonth) add(viewMonth.atDay(d) to false)
                    val rem = (7 - (size % 7)) % 7
                    for (d in 1..rem) add(nextMonth.atDay(d) to true)
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            week.forEach { (date, isMuted) ->
                                val isToday = date == today
                                val isSelected = date == selectedDate
                                val shape = RoundedCornerShape(8.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f).height(38.dp)
                                        .alpha(if (isMuted) 0.32f else 1f)
                                        .clip(shape)
                                        .background(if (isSelected) pal.accent else Color.Transparent)
                                        .border(1.dp, if (isToday && !isSelected) pal.accent else Color.Transparent, shape)
                                        .clickable { onSelectIso(date.toString()) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> pal.accent
                                            else -> pal.text
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuButton("СЬОГОДНІ", { onSelectIso(LocalDate.now().toString()) }, Modifier.weight(1f), textColor = pal.accent)
                    NeuButton("ЗАКРИТИ", onDismiss, Modifier.weight(1f))
                }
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
    var refuelMode by remember { mutableStateOf(if (now.hour < 13) RefuelMode.BEFORE else RefuelMode.AFTER) }
    var amountText by remember { mutableStateOf("") }
    val snap = remember(model) { GenCalc.getTodayFuelSnapshot(model) }
    val added = GenCalc.parseDoubleSafe(amountText).let { if (it.isFinite() && it > 0.0) it else 0.0 }

    val (newStart, newEnd) = remember(snap, added, refuelMode) {
        if (refuelMode == RefuelMode.BEFORE) {
            val ns = GenCalc.round2(snap.todayStart + added)
            val spend = if (snap.rate > 0.0) minOf(ns, snap.rate) else 0.0
            ns to maxOf(0.0, GenCalc.round2(ns - spend))
        } else {
            val ne = GenCalc.round2(snap.todayEnd + added)
            GenCalc.round2(ne + snap.rate) to ne
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        WithGenTheme(model) {
            val pal = LocalGenPalette.current
            NeuCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).widthIn(max = 380.dp),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text("НАДХОДЖЕННЯ ПАЛИВА (+)", color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldLabel("ДОДАТИ ПАЛИВА (Л):")
                    NeuNumericField(amountText, { amountText = it }, "Наприклад: 20", allowDecimal = true)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val hh = now.hour.toString().padStart(2, '0')
                    val mm = now.minute.toString().padStart(2, '0')
                    FieldLabel("ПОТОЧНИЙ ЧАС ($hh:$mm) — ${if (refuelMode == RefuelMode.BEFORE) "ДО ОБІДУ" else "ПІСЛЯ ОБІДУ"}:")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuButton(
                            "ДО ОБІДУ (ДО ПОЧ.)", { refuelMode = RefuelMode.BEFORE },
                            Modifier.weight(1f), isActive = refuelMode == RefuelMode.BEFORE,
                            fontSize = 11.sp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp)
                        )
                        NeuButton(
                            "ПІСЛЯ ОБІДУ (ДО ЗАЛ.)", { refuelMode = RefuelMode.AFTER },
                            Modifier.weight(1f), isActive = refuelMode == RefuelMode.AFTER,
                            fontSize = 11.sp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp)
                        )
                    }
                }

                NeuInsetBox(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "СЬОГОДНІ (${GenCalc.formatRu(snap.todayIso)}): БУЛО ПОЧ. ${GenCalc.fmtNum(snap.todayStart)} л / ЗАЛ. ${GenCalc.fmtNum(snap.todayEnd)} л",
                            color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp
                        )
                        Text(
                            "ПІСЛЯ +${GenCalc.fmtNum(added)} л (${if (refuelMode == RefuelMode.BEFORE) "ДО ОБІДУ" else "ПІСЛЯ ОБІДУ"}):",
                            color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "НОВИЙ ПОТ. ОБ'ЄМ (ПОЧ. СЬОГОДНІ): ${GenCalc.fmtNum(newStart)} л → ЗАЛ. СЬОГОДНІ: ${GenCalc.fmtNum(newEnd)} л",
                            color = pal.ok, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp
                        )
                        if (refuelMode == RefuelMode.AFTER && snap.rate > 0.0) {
                            Text(
                                "Враховано різницю на добову витрату (+${GenCalc.fmtNum(snap.rate)} л у ПОТ. ОБ'ЄМ), щоб ЗАЛ. на кінець дня залишився ${GenCalc.fmtNum(newEnd)} л.",
                                color = pal.textMuted, fontSize = 11.sp, lineHeight = 15.sp
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuButton("ДОДАТИ", { onConfirm(added, refuelMode) }, Modifier.weight(1f), textColor = pal.accent)
                    NeuButton("СКАСУВАТИ", onDismiss, Modifier.weight(1f))
                }
            }
        }
    }
}
