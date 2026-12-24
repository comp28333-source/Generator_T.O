package com.blik.generatorto

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate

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
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                hoursRes.alert?.let { alert ->
                    item(key = "alert_to") { AlertBannerCard(alert = alert) }
                }
                fuelRes.alert?.let { alert ->
                    item(key = "alert_fuel") { AlertBannerCard(alert = alert) }
                }

                item(key = "main_controls") {
                    NeuCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ГЕНЕРАТОР, Т.О", color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                                Text(
                                    "${ThemeStyle.fromId(model.themeStyle).label} • ${if (model.isDarkTheme) "ТЕМНА" else "СВІТЛА"}",
                                    color = pal.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuButton(
                                    if (model.isDarkTheme) "☀️" else "🌙",
                                    { updateModel(model.copy(isDarkTheme = !model.isDarkTheme)) },
                                    fontSize = 15.sp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                                )
                                NeuButton(
                                    "⚙️",
                                    { showSettingsDialog = true },
                                    textColor = pal.accent,
                                    fontSize = 15.sp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeuButton("МОТОГОДИНИ, Т/О", { updateModel(model.copy(mainTab = "hours")) }, Modifier.weight(1f), isActive = model.mainTab == "hours")
                            NeuButton("ВИТРАТА ПАЛИВА", { updateModel(model.copy(mainTab = "fuel")) }, Modifier.weight(1f), isActive = model.mainTab == "fuel")
                        }

                        if (model.mainTab == "hours") {
                            HoursTabContent(
                                model = model,
                                hoursRes = hoursRes,
                                onOpenToDate = { calendarTarget = "toDate" },
                                onWorkHoursChange = { v ->
                                    val num = v.toIntOrNull()
                                    updateModel(model.copy(workHours = if (num != null && num > 24) "24" else v))
                                },
                                onWorkMinsChange = { v ->
                                    val num = v.toIntOrNull()
                                    updateModel(model.copy(workMins = if (num != null && num > 59) "59" else v))
                                },
                                onIntervalChange = { v -> updateModel(model.copy(toInterval = v)) },
                                onClear = {
                                    updateModel(model.copy(toDate = LocalDate.now().toString(), workHours = "", workMins = "", toInterval = "50"))
                                }
                            )
                        } else {
                            FuelTabTopContent(
                                model = model,
                                fuelRes = fuelRes,
                                onOpenFuelDate = { calendarTarget = "fuelDate" },
                                onVolumeChange = { v -> updateModel(model.copy(fuelVolume = v, lastRefuelNote = "")) },
                                onRateChange = { v -> updateModel(model.copy(fuelRate = v)) },
                                onOpenRefuel = { showRefuelDialog = true },
                                onCalcClick = {
                                    GenStorage.saveModel(context, model)
                                    NotificationHelper.checkAndNotify(context, force = false)
                                    if (fuelRes.todayRowIndex >= 0) {
                                        scope.launch { listState.animateScrollToItem(topAlertsCount + 2 + fuelRes.todayRowIndex) }
                                    }
                                },
                                onResetClick = {
                                    updateModel(model.copy(fuelDate = LocalDate.now().toString(), fuelVolume = "", fuelRate = "", lastRefuelNote = ""))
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
                                    "Введіть об'єм палива та добову витрату для розрахунку",
                                    color = pal.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                                )
                            }
                        }
                    } else {
                        item(key = "fuel_table_header") { FuelTableHeaderRow() }
                        items(items = fuelRes.rows, key = { it.index }) { row ->
                            FuelTableDataRow(row = row, rate = fuelRes.rate, warnDays = fuelRes.warnDays)
                        }
                        if (fuelRes.totalRows > fuelRes.rows.size) {
                            item(key = "fuel_more") {
                                Text(
                                    "Показано перші ${fuelRes.rows.size} днів із ${fuelRes.totalRows}",
                                    color = pal.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    calendarTarget?.let { target ->
        val initialIso = if (target == "toDate") model.toDate else model.fuelDate
        CalendarPickerDialog(
            model = model,
            initialIso = initialIso,
            onSelectIso = { iso ->
                updateModel(if (target == "toDate") model.copy(toDate = iso) else model.copy(fuelDate = iso, lastRefuelNote = ""))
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
                    val updated = model.copy(fuelDate = snap.todayIso, fuelVolume = GenCalc.fmtNum(newVolume), lastRefuelNote = note)
                    updateModel(updated)
                    val refreshed = GenCalc.computeFuel(updated)
                    if (refreshed.todayRowIndex >= 0) {
                        val alerts = (if (hoursRes.alert != null) 1 else 0) + (if (refreshed.alert != null) 1 else 0)
                        scope.launch { listState.animateScrollToItem(alerts + 2 + refreshed.todayRowIndex) }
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
            hasNotifPerm = hasNotifPerm,
            onEnableNotif = {
                if (hasNotifPerm) NotificationHelper.sendTestOrCurrentNotifications(context)
                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) onRequestNotifPerm()
                else onOpenNotifSettings()
            },
            onUpdateSettings = { updated -> updateModel(updated) },
            onDismiss = { showSettingsDialog = false }
        )
    }
}
