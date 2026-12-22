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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
    var showSettingsDialog by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val hoursRes = remember(model, today) { GenCalc.computeHours(model, today) }
    val fuelRes = remember(model, today) { GenCalc.computeFuel(model, today) }

    fun updateModel(newModel: GenModel) {
        model = newModel
        GenStorage.saveModel(context, newModel)
        NotificationHelper.checkAndNotify(context, force = false)
    }

    val topAlertsCount = (if (hoursRes.alert != null) 1 else 0) + (if (fuelRes.alert != null) 1 else 0)

    WithGenTheme(model) {
        val pal = LocalGenPalette.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.bgBrush)
                .drawBehind {
                    if (pal.style == ThemeStyle.GLASS) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(pal.accent.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.15f, size.height * 0.14f),
                                radius = size.width * 0.65f
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.14f),
                            radius = size.width * 0.65f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(pal.soon.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.72f),
                                radius = size.width * 0.6f
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.72f),
                            radius = size.width * 0.6f
                        )
                    }
                },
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ГЕНЕРАТОР, Т.О",
                                    color = pal.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = "${ThemeStyle.fromId(model.themeStyle).label} • ${if (model.isDarkTheme) "ТЕМНА" else "СВІТЛА"}",
                                    color = pal.textMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuButton(
                                    text = if (model.isDarkTheme) "☀️" else "🌙",
                                    onClick = { updateModel(model.copy(isDarkTheme = !model.isDarkTheme)) },
                                    fontSize = 15.sp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                                )
                                NeuButton(
                                    text = "⚙️",
                                    onClick = { showSettingsDialog = true },
                                    textColor = pal.accent,
                                    fontSize = 15.sp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeuButton(
                                text = "МОТОГОДИНИ, Т/О",
                                onClick = { updateModel(model.copy(mainTab = "hours")) },
                                isActive = model.mainTab == "hours",
                                modifier = Modifier.weight(1f)
                            )
                            NeuButton(
                                text = "ВИТРАТА ПАЛИВА",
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
                                    text = "Введіть об'єм палива та добову витрату для розрахунку",
                                    color = pal.textMuted,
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
                                    text = "Показано перші ${fuelRes.rows.size} днів із ${fuelRes.totalRows}",
                                    color = pal.textMuted,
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
    }

    calendarTarget?.let { target ->
        val initialIso = if (target == "toDate") model.toDate else model.fuelDate
        CalendarPickerDialog(
            model = model,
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
                        note = "+${GenCalc.fmtNum(added)} л (до обіду до ПОЧ. ${GenCalc.fmtNum(snap.todayStart)} л) → ПОТ. ${GenCalc.fmtNum(newVolume)} л, ЗАЛ. ${GenCalc.fmtNum(targetEnd)} л"
                    } else {
                        val targetEnd = GenCalc.round2(snap.todayEnd + added)
                        newVolume = GenCalc.round2(targetEnd + snap.rate)
                        note = "+${GenCalc.fmtNum(added)} л (після обіду до ЗАЛ. ${GenCalc.fmtNum(snap.todayEnd)} л) → ЗАЛ. ${GenCalc.fmtNum(targetEnd)} л, ПОТ. ${GenCalc.fmtNum(newVolume)} л (+витрата ${GenCalc.fmtNum(snap.rate)} л)"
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

    if (showSettingsDialog) {
        SettingsDialog(
            model = model,
            onUpdateTheme = { styleId, isDark, fontScale ->
                updateModel(
                    model.copy(
                        themeStyle = styleId,
                        isDarkTheme = isDark,
                        fontScale = fontScale
                    )
                )
            },
            onDismiss = { showSettingsDialog = false }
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
    val pal = LocalGenPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ДАТА ОСТАННЬОГО ТО:")
            NeuDateTrigger(
                dateRu = GenCalc.formatRu(model.toDate),
                onClick = onOpenToDate
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ЧАС РОБОТИ НА ДЕНЬ:")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeuNumericField(
                    value = model.workHours,
                    onValueChange = onWorkHoursChange,
                    placeholder = "0",
                    unitTag = "Г",
                    allowDecimal = false,
                    modifier = Modifier.weight(1f)
                )
                NeuNumericField(
                    value = model.workMins,
                    onValueChange = onWorkMinsChange,
                    placeholder = "0",
                    unitTag = "ХВ",
                    allowDecimal = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("КІЛЬКІСТЬ М/Г ДО НАСТ. ТО:")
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
                    text = if (hasNotifPerm) "ШТОРКА ANDROID: УВІМКНЕНО" else "ШТОРКА ANDROID: ПОТРІБЕН ДОЗВІЛ",
                    color = pal.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                NeuButton(
                    text = if (hasNotifPerm) "🔔 ТЕСТ ШТОРКИ" else "🔔 УВІМК. СПОВІЩЕННЯ",
                    onClick = onEnableNotif,
                    textColor = pal.accent,
                    fontSize = 11.sp,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                )
            }
        }

        NeuButton(
            text = "ОЧИСТИТИ",
            onClick = onClear,
            textColor = pal.danger,
            modifier = Modifier.fillMaxWidth()
        )

        NeuInsetBox(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "РЕЗУЛЬТАТ:",
                    color = pal.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                ResultLine("ДАТА ОСТАННЬОГО Т/О: ", hoursRes.toDateRu)
                ResultLine("МИНУЛО ДНІВ: ", "${hoursRes.daysPassed} ДН.")
                ResultLine("ЗАГАЛЬНЕ НАПРАЦЮВАННЯ: ", "${hoursRes.totalH} Г ${hoursRes.totalM} ХВ")
                ResultLine(
                    "У ДЕСЯТКОВОМУ ВИГЛЯДІ: ",
                    "${String.format(Locale.US, "%.2f", hoursRes.decimalHours)} МОТОГОДИН"
                )
                ResultLine(
                    "БЕЗПЕРЕРВНА РОБОТА: ",
                    "${hoursRes.contDays} ДН. ${hoursRes.contH} Г ${hoursRes.contM} ХВ"
                )

                val statusColor = when (hoursRes.remainStatus) {
                    ToRemainStatus.OK -> pal.ok
                    ToRemainStatus.SOON -> pal.soon
                    ToRemainStatus.WARN -> pal.warn
                    ToRemainStatus.DANGER -> pal.danger
                    ToRemainStatus.NONE -> pal.accent
                }

                hoursRes.remainText?.let { rText ->
                    ResultLine("ЗАЛИШОК ДО Т/О: ", rText, statusColor)
                }

                if (hoursRes.intervalHours > 0.0) {
                    ResultLine(
                        "НАСТУПНЕ Т/О (${GenCalc.fmtNum(hoursRes.intervalHours)} Г): ",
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
    valueColor: Color? = null
) {
    val pal = LocalGenPalette.current
    val resolvedColor = valueColor ?: pal.accent
    Text(
        text = buildAnnotatedString {
            append(label)
            withStyle(SpanStyle(color = resolvedColor, fontWeight = FontWeight.Bold)) {
                append(value)
            }
        },
        color = pal.text,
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
    val pal = LocalGenPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ПОЧ. ДАТА:")
            NeuDateTrigger(
                dateRu = GenCalc.formatRu(model.fuelDate),
                onClick = onOpenFuelDate
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ПОТ. ОБ'ЄМ (Л):")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeuNumericField(
                    value = model.fuelVolume,
                    onValueChange = onVolumeChange,
                    placeholder = "Наприклад: 69",
                    allowDecimal = true,
                    modifier = Modifier.weight(1f)
                )
                NeuButton(
                    text = "➕",
                    onClick = onOpenRefuel,
                    textColor = pal.accent,
                    fontSize = 18.sp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
                )
            }
            if (model.lastRefuelNote.isNotEmpty()) {
                val shape = RoundedCornerShape(8.dp)
                Text(
                    text = model.lastRefuelNote,
                    color = pal.ok,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(pal.ok.copy(alpha = 0.12f))
                        .border(1.dp, pal.ok.copy(alpha = 0.35f), shape)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldLabel("ВИТРАТА НА ДЕНЬ (Л/Д):")
            NeuNumericField(
                value = model.fuelRate,
                onValueChange = onRateChange,
                placeholder = "Наприклад: 5",
                allowDecimal = true
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                text = "РОЗРАХУВАТИ",
                onClick = onCalcClick,
                textColor = pal.accent,
                modifier = Modifier.weight(1f)
            )
            NeuButton(
                text = "СКИНУТИ",
                onClick = onResetClick,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard("НА ДНІВ", fuelRes.daysLabel, Modifier.weight(1f))
            SummaryCard("ЗАКІНЧЕННЯ", fuelRes.endDateRu, Modifier.weight(1f))
            SummaryCard("НА СЬОГОДНІ", fuelRes.todayLabel, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val pal = LocalGenPalette.current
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
                color = pal.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                color = pal.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FuelTableHeaderRow() {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.inset)
            .border(1.dp, pal.borderSubtle, shape)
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
    Text(
        text = text,
        color = pal.textMuted,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(weight)
    )
}

@Composable
private fun FuelTableDataRow(row: FuelRow, rate: Double) {
    val pal = LocalGenPalette.current
    val shape = RoundedCornerShape(8.dp)
    val bg = if (row.isToday) pal.accent.copy(alpha = 0.14f) else pal.surface
    val border = if (row.isToday) pal.accent else pal.borderSubtle
    val borderWidth = if (row.isToday) 1.5.dp else 1.dp

    val remColor = when {
        row.endVol <= 0.0 -> pal.danger
        row.endVol < rate -> pal.warn
        else -> pal.ok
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
            color = pal.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.55f)
        )
        Text(
            text = if (row.isToday) "${row.dateRu} 📍" else row.dateRu,
            color = pal.text,
            fontSize = 12.sp,
            fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1.35f)
        )
        Text(
            text = GenCalc.fmtNum(row.startVol),
            color = pal.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = GenCalc.fmtNum(row.spend),
            color = pal.text,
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
