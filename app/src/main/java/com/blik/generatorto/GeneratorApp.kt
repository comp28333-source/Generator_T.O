package com.blik.generatorto

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

@Composable
fun GeneratorScreen(
    initialTabOverride: String?,
    hasNotifPerm: Boolean,
    onRequestNotifPerm: () -> Unit,
    onOpenNotifSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var model by remember {
        val loaded = GenStorage.loadModel(context)
        mutableStateOf(
            if (initialTabOverride == "hours" || initialTabOverride == "fuel") {
                loaded.copy(mainTab = initialTabOverride).also { GenStorage.saveModel(context, it) }
            } else {
                loaded
            }
        )
    }

    LaunchedEffect(initialTabOverride) {
        if (initialTabOverride == "hours" || initialTabOverride == "fuel") {
            model = model.copy(mainTab = initialTabOverride)
            GenStorage.saveModel(context, model)
        }
    }

    var calendarTarget by remember { mutableStateOf<String?>(null) }
    var showRefuelDialog by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val hoursRes = remember(model, today) { GenCalc.computeHours(model, today) }
    val fuelRes = remember(model, today) { GenCalc.computeFuel(model, today) }

    fun updateModel(newModel: GenModel) {
        model = newModel
        GenStorage.saveModel(context, newModel)
        NotificationHelper.checkAndNotify(context, force = false)
    }

    val topAlertsCount = (if (hoursRes.alert != null) 1 else 0) + (if (fuelRes.alert != null) 1 else 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GenColors.Bg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            hoursRes.alert?.let { alert ->
                item(key = "alert_to") {
                    AlertBannerCard(alert = alert)
                }
            }

            fuelRes.alert?.let { alert ->
                item(key = "alert_fuel") {
                    AlertBannerCard(alert = alert)
                }
            }

            item(key = "main_controls") {
                NeuCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeuButton(
                            text = "МОТОЧАСЫ, Т/О",
                            onClick = { updateModel(model.copy(mainTab = "hours")) },
                            isActive = model.mainTab == "hours",
                            modifier = Modifier.weight(1f)
                        )
                        NeuButton(
                            text = "РАСХОД ТОПЛИВА",
                            onClick = { updateModel(model.copy(mainTab = "fuel")) },
                            isActive = model.mainTab == "fuel",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (model.mainTab == "hours") {
                        HoursTabContent(
                            model = model,
                            hoursRes = hoursRes,
                            hasNotifPerm = hasNotifPerm,
                            onOpenToDate = { calendarTarget = "toDate" },
                            onWorkHoursChange = { v ->
                                val num = v.toIntOrNull()
                                val clamped = if (num != null && num > 24) "24" else v
                                updateModel(model.copy(workHours = clamped))
                            },
                            onWorkMinsChange = { v ->
                                val num = v.toIntOrNull()
                                val clamped = if (num != null && num > 59) "59" else v
                                updateModel(model.copy(workMins = clamped))
                            },
                            onIntervalChange = { v -> updateModel(model.copy(toInterval = v)) },
                            onEnableNotif = {
                                if (hasNotifPerm) {
                                    NotificationHelper.sendTestOrCurrentNotifications(context)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    onRequestNotifPerm()
                                } else {
                                    onOpenNotifSettings()
                                }
                            },
                            onClear = {
                                updateModel(
                                    model.copy(
                                        toDate = LocalDate.now().toString(),
                                        workHours = "",
                                        workMins = "",
                                        toInterval = "50"
                                    )
                                )
                            }
                        )
                    } else {
                        FuelTabTopContent(
                            model = model,
                            fuelRes = fuelRes,
                            onOpenFuelDate = { calendarTarget = "fuelDate" },
                            onVolumeChange = { v ->
                                updateModel(model.copy(fuelVolume = v, lastRefuelNote = ""))
                            },
                            onRateChange = { v ->
                                updateModel(model.copy(fuelRate = v))
                            },
                            onOpenRefuel = { showRefuelDialog = true },
                            onCalcClick = {
                                GenStorage.saveModel(context, model)
                                NotificationHelper.checkAndNotify(context, force = false)
                                if (fuelRes.todayRowIndex >= 0) {
                                    val targetItemIdx = topAlertsCount + 2 + fuelRes.todayRowIndex
                                    scope.launch {
                                        listState.animateScrollToItem(targetItemIdx)
                                    }
                                }
                            },
                            onResetClick = {
                                updateModel(
                                    model.copy(
                                        fuelDate = LocalDate.now().toString(),
                                        fuelVolume = "",
                                        fuelRate = "",
                                        lastRefuelNote = ""
                                    )
                                )
                            }
                        )
                    }
                }
            }

            if (model.mainTab == "fuel") {
                if (!fuelRes.isValid) {
                    item(key = "fuel_empty") {
                        NeuInsetBox(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Введите объём топлива и суточный расход для расчёта",
                                color = GenColors.TextMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                } else {
                    item(key = "fuel_table_header") {
                        FuelTableHeaderRow()
                    }
                    items(items = fuelRes.rows, key = { it.index }) { row ->
                        FuelTableDataRow(row = row, rate = fuelRes.rate)
                    }
                    if (fuelRes.totalRows > fuelRes.rows.size) {
                        item(key = "fuel_more") {
                            Text(
                                text = "Показаны первые ${fuelRes.rows.size} дней из ${fuelRes.totalRows}",
                                color = GenColors.TextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    calendarTarget?.let { target ->
        val initialIso = if (target == "toDate") model.toDate else model.fuelDate
        CalendarPickerDialog(
            initialIso = initialIso,
            onSelectIso = { iso ->
                val updated = if (target == "toDate") {
                    model.copy(toDate = iso)
                } else {
                    model.copy(fuelDate = iso, lastRefuelNote = "")
                }
                updateModel(updated)
                calendarTarget = null
            },
            onDismiss = { calendarTarget = null }
        )
    }

    if (showRefuelDialog) {
        RefuelDialog(
            model = model,
            onConfirm = { added, mode ->
                if (added > 0.0) {
                    val snap = GenCalc.getTodayFuelSnapshot(model)
                    val newVolume: Double
                    val note: String
                    if (mode == RefuelMode.BEFORE) {
                        newVolume = GenCalc.round2(snap.todayStart + added)
                        val spend = if (snap.rate > 0.0) minOf(newVolume, snap.rate) else 0.0
                        val targetEnd = maxOf(0.0, GenCalc.round2(newVolume - spend))
                        note = "+${GenCalc.fmtNum(added)} л (до обеда к НАЧ. ${GenCalc.fmtNum(snap.todayStart)} л) → ТЕК. ${GenCalc.fmtNum(newVolume)} л, ОСТ. ${GenCalc.fmtNum(targetEnd)} л"
                    } else {
                        val targetEnd = GenCalc.round2(snap.todayEnd + added)
                        newVolume = GenCalc.round2(targetEnd + snap.rate)
                        note = "+${GenCalc.fmtNum(added)} л (после обеда к ОСТ. ${GenCalc.fmtNum(snap.todayEnd)} л) → ОСТ. ${GenCalc.fmtNum(targetEnd)} л, ТЕК. ${GenCalc.fmtNum(newVolume)} л (+расход ${GenCalc.fmtNum(snap.rate)} л)"
                    }
                    val updated = model.copy(
                        fuelDate = snap.todayIso,
                        fuelVolume = GenCalc.fmtNum(newVolume),
                        lastRefuelNote = note
                    )
                    updateModel(updated)
                    val refreshed = GenCalc.computeFuel(updated)
                    if (refreshed.todayRowIndex >= 0) {
                        val alerts = (if (hoursRes.alert != null) 1 else 0) + (if (refreshed.alert != null) 1 else 0)
                        scope.launch {
                            listState.animateScrollToItem(alerts + 2 + refreshed.todayRowIndex)
                        }
                    }
                }
                showRefuelDialog = false
            },
            onDismiss = { showRefuelDialog = false }
        )
    }
}

@Composable
private fun HoursTabContent(
    model: GenModel,
    hoursRes: HoursResult,
    hasNotifPerm: Boolean,
    onOpenToDate: () -> Unit,
    onWorkHoursChange: (String) -> Unit,
    onWorkMinsChange: (String) -> Unit,
    onIntervalChange: (String) -> Unit,
    onEnableNotif: () -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ДАТА ПОСЛЕДНЕГО ТО:")
            NeuDateTrigger(
                dateRu = GenCalc.formatRu(model.toDate),
                onClick = onOpenToDate
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ВРЕМЯ РАБОТЫ В ДЕНЬ:")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeuNumericField(
                    value = model.workHours,
                    onValueChange = onWorkHoursChange,
                    placeholder = "0",
                    unitTag = "Ч",
                    allowDecimal = false,
                    modifier = Modifier.weight(1f)
                )
                NeuNumericField(
                    value = model.workMins,
                    onValueChange = onWorkMinsChange,
                    placeholder = "0",
                    unitTag = "МИН",
                    allowDecimal = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("КОЛ-ВО М/Ч ДО СЛЕД. ТО:")
            NeuNumericField(
                value = model.toInterval,
                onValueChange = onIntervalChange,
                placeholder = "50",
                allowDecimal = true
            )
        }

        NeuInsetBox(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (hasNotifPerm) "ШТОРКА ANDROID: ВКЛЮЧЕНО" else "ШТОРКА ANDROID: НУЖНО РАЗРЕШЕНИЕ",
                    color = GenColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                NeuButton(
                    text = if (hasNotifPerm) "🔔 ТЕСТ ШТОРКИ" else "🔔 ВКЛ. УВЕДОМЛЕНИЯ",
                    onClick = onEnableNotif,
                    textColor = GenColors.Accent,
                    fontSize = 11.sp,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                )
            }
        }

        NeuButton(
            text = "ОЧИСТИТЬ",
            onClick = onClear,
            textColor = GenColors.Danger,
            modifier = Modifier.fillMaxWidth()
        )

        NeuInsetBox(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "РЕЗУЛЬТАТ:",
                    color = GenColors.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                ResultLine("ДАТА ПОСЛЕДНЕГО Т/О: ", hoursRes.toDateRu)
                ResultLine("ПРОШЛО ДНЕЙ: ", "${hoursRes.daysPassed} ДН.")
                ResultLine("ОБЩАЯ НАРАБОТКА: ", "${hoursRes.totalH} Ч ${hoursRes.totalM} МИН")
                ResultLine(
                    "В ДЕСЯТИЧНОМ ВИДЕ: ",
                    "${String.format(Locale.US, "%.2f", hoursRes.decimalHours)} МОТОЧАСОВ"
                )
                ResultLine(
                    "НЕПРЕРЫВНАЯ РАБОТА: ",
                    "${hoursRes.contDays} ДН. ${hoursRes.contH} Ч ${hoursRes.contM} МИН"
                )

                val statusColor = when (hoursRes.remainStatus) {
                    ToRemainStatus.OK -> GenColors.Ok
                    ToRemainStatus.SOON -> GenColors.Soon
                    ToRemainStatus.WARN -> GenColors.Warn
                    ToRemainStatus.DANGER -> GenColors.Danger
                    ToRemainStatus.NONE -> GenColors.Accent
                }

                hoursRes.remainText?.let { rText ->
                    ResultLine("ОСТАТОК ДО Т/О: ", rText, statusColor)
                }

                if (hoursRes.intervalHours > 0.0) {
                    ResultLine(
                        "СЛЕДУЮЩЕЕ Т/О (${GenCalc.fmtNum(hoursRes.intervalHours)} Ч): ",
                        hoursRes.nextToStr,
                        statusColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultLine(
    label: String,
    value: String,
    valueColor: Color = GenColors.Accent
) {
    Text(
        text = buildAnnotatedString {
            append(label)
            withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.Bold)) {
                append(value)
            }
        },
        color = GenColors.Text,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 19.sp
    )
}

@Composable
private fun FuelTabTopContent(
    model: GenModel,
    fuelRes: FuelResult,
    onOpenFuelDate: () -> Unit,
    onVolumeChange: (String) -> Unit,
    onRateChange: (String) -> Unit,
    onOpenRefuel: () -> Unit,
    onCalcClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("НАЧ. ДАТА:")
            NeuDateTrigger(
                dateRu = GenCalc.formatRu(model.fuelDate),
                onClick = onOpenFuelDate
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ТЕК. ОБЪЕМ (Л):")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeuNumericField(
                    value = model.fuelVolume,
                    onValueChange = onVolumeChange,
                    placeholder = "Например: 69",
                    allowDecimal = true,
                    modifier = Modifier.weight(1f)
                )
                NeuButton(
                    text = "➕",
                    onClick = onOpenRefuel,
                    textColor = GenColors.Accent,
                    fontSize = 18.sp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
                )
            }
            if (model.lastRefuelNote.isNotEmpty()) {
                val shape = RoundedCornerShape(8.dp)
                Text(
                    text = model.lastRefuelNote,
                    color = GenColors.Ok,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0x1A22C55E))
                        .border(1.dp, Color(0x4D22C55E), shape)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("РАСХОД В ДЕНЬ (Л/С):")
            NeuNumericField(
                value = model.fuelRate,
                onValueChange = onRateChange,
                placeholder = "Например: 5",
                allowDecimal = true
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                text = "РАССЧИТАТЬ",
                onClick = onCalcClick,
                textColor = GenColors.Accent,
                modifier = Modifier.weight(1f)
            )
            NeuButton(
                text = "СБРОС",
                onClick = onResetClick,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard("НА ДНЕЙ", fuelRes.daysLabel, Modifier.weight(1f))
            SummaryCard("ОКОНЧАНИЕ", fuelRes.endDateRu, Modifier.weight(1f))
            SummaryCard("НА СЕГОДНЯ", fuelRes.todayLabel, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    NeuInsetBox(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = GenColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                color = GenColors.Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FuelTableHeaderRow() {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GenColors.Inset)
            .border(1.dp, GenColors.BorderSubtle, shape)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableHeaderCell("№", 0.55f)
        TableHeaderCell("ДАТА", 1.35f)
        TableHeaderCell("НАЧ. (Л)", 0.9f)
        TableHeaderCell("РАСХ. (Л)", 0.9f)
        TableHeaderCell("ОСТ. (Л)", 0.9f)
    }
}

@Composable
private fun RowScope.TableHeaderCell(text: String, weight: Float) {
    Text(
        text = text,
        color = GenColors.TextMuted,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(weight)
    )
}

@Composable
private fun FuelTableDataRow(row: FuelRow, rate: Double) {
    val shape = RoundedCornerShape(8.dp)
    val bg = if (row.isToday) GenColors.Accent.copy(alpha = 0.14f) else GenColors.Surface
    val border = if (row.isToday) GenColors.Accent else GenColors.BorderSubtle
    val borderWidth = if (row.isToday) 1.5.dp else 1.dp

    val remColor = when {
        row.endVol <= 0.0 -> GenColors.Danger
        row.endVol < rate -> GenColors.Warn
        else -> GenColors.Ok
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(borderWidth, border, shape)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.index.toString(),
            color = GenColors.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.55f)
        )
        Text(
            text = if (row.isToday) "${row.dateRu} 📍" else row.dateRu,
            color = GenColors.Text,
            fontSize = 12.sp,
            fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1.35f)
        )
        Text(
            text = GenCalc.fmtNum(row.startVol),
            color = GenColors.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = GenCalc.fmtNum(row.spend),
            color = GenColors.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = GenCalc.fmtNum(row.endVol),
            color = remColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
    }
}
