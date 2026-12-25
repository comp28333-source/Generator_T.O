package com.blik.generatorto

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

@Serializable
data class GenModel(
    val mainTab: String = "hours",
    val toDate: String = LocalDate.now().toString(),
    val workHours: String = "",
    val workMins: String = "",
    val toInterval: String = "50",
    val fuelDate: String = LocalDate.now().toString(),
    val fuelVolume: String = "",
    val fuelRate: String = "",
    val lastRefuelNote: String = "",
    val themeStyle: String = "relief",
    val isDarkTheme: Boolean = true,
    val fontScale: Float = 1.0f,
    val toNotifyDays: String = "2",
    val fuelNotifyDays: String = "2"
)

enum class AlertLevel { SOON, TODAY, OVERDUE }

data class AppAlert(val level: AlertLevel, val title: String, val body: String)

enum class ToRemainStatus { NONE, OK, SOON, WARN, DANGER }

data class HoursResult(
    val toDateRu: String,
    val daysPassed: Long,
    val totalH: Long,
    val totalM: Long,
    val decimalHours: Double,
    val contDays: Long,
    val contH: Long,
    val contM: Long,
    val intervalHours: Double,
    val remainText: String?,
    val remainStatus: ToRemainStatus,
    val nextToStr: String,
    val alert: AppAlert?
)

data class FuelRow(
    val index: Int,
    val dateIso: String,
    val dateRu: String,
    val isToday: Boolean,
    val startVol: Double,
    val spend: Double,
    val endVol: Double
)

data class FuelResult(
    val isValid: Boolean,
    val daysLabel: String,
    val endDateRu: String,
    val todayLabel: String,
    val todayRemaining: Double,
    val rate: Double,
    val warnDays: Int,
    val rows: List<FuelRow>,
    val totalRows: Int,
    val todayRowIndex: Int,
    val alert: AppAlert?
)

data class FuelSnapshot(
    val todayIso: String,
    val volume: Double,
    val rate: Double,
    val todayStart: Double,
    val todayEnd: Double
)

enum class RefuelMode { BEFORE, AFTER }

object GenCalc {
    private val ruFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    val MONTHS_FULL = listOf(
        "Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень",
        "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень"
    )

    fun parseIso(iso: String): LocalDate = try { LocalDate.parse(iso) } catch (_: Exception) { LocalDate.now() }
    fun formatRu(iso: String): String = try { LocalDate.parse(iso).format(ruFmt) } catch (_: Exception) { "--.--.----" }
    fun formatRu(date: LocalDate): String = date.format(ruFmt)
    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    fun fmtNum(n: Double): String {
        if (!n.isFinite()) return "0"
        val r = round2(n)
        return if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
    }

    fun parseDoubleSafe(s: String): Double = s.trim().replace(',', '.').toDoubleOrNull() ?: Double.NaN
    fun parseNotifyDays(raw: String, fallback: Int = 2): Int = (raw.trim().toIntOrNull() ?: fallback).coerceIn(0, 365)

    fun computeHours(model: GenModel, today: LocalDate = LocalDate.now()): HoursResult {
        val toDate = parseIso(model.toDate)
        val h = (model.workHours.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
        val m = (model.workMins.trim().toIntOrNull() ?: 0).coerceIn(0, 59)
        val dailyMins = (h * 60 + m).toLong()
        val intervalRaw = parseDoubleSafe(model.toInterval)
        val intervalHours = if (intervalRaw.isFinite() && intervalRaw > 0.0) intervalRaw else 0.0
        val notifyDays = parseNotifyDays(model.toNotifyDays, 2).toLong()

        val daysPassed = ChronoUnit.DAYS.between(toDate, today).coerceAtLeast(0L)
        val totalMins = daysPassed * dailyMins
        val decimalHours = totalMins / 60.0
        val contDays = totalMins / 1440L
        val contRem = totalMins % 1440L

        var nextToStr = "—"
        var remainText: String? = null
        var remainStatus = ToRemainStatus.NONE
        var alert: AppAlert? = null

        if (intervalHours > 0.0) {
            val leftHours = intervalHours - decimalHours
            var daysLeft: Long? = null
            if (dailyMins > 0L) {
                val daysForTo = ceil(intervalHours / (dailyMins / 60.0)).toLong()
                val nextToDate = toDate.plusDays(daysForTo)
                nextToStr = formatRu(nextToDate)
                daysLeft = ChronoUnit.DAYS.between(today, nextToDate)
                alert = computeToAlert(daysLeft, leftHours, decimalHours, nextToDate, notifyDays)
            }
            when {
                daysLeft != null && daysLeft < 0L -> {
                    remainStatus = ToRemainStatus.DANGER
                    remainText = "ПРОПУЩЕНО Т/О! (ПЕРЕВИЩЕННЯ ${fmtNum(abs(leftHours))} Г)"
                }
                daysLeft == 0L || (daysLeft == null && leftHours <= 0.0) -> {
                    remainStatus = ToRemainStatus.WARN
                    remainText = "СЬОГОДНІ Т/О, НЕ ЗАБУДЬТЕ!"
                }
                daysLeft != null && daysLeft <= notifyDays -> {
                    remainStatus = ToRemainStatus.WARN
                    remainText = "${fmtNum(maxOf(0.0, leftHours))} МОТОГОДИН (ЗАЛИШИЛОСЬ $daysLeft ДН.)"
                }
                else -> {
                    remainStatus = ToRemainStatus.OK
                    remainText = "${fmtNum(leftHours)} МОТОГОДИН"
                }
            }
        }
        return HoursResult(
            formatRu(toDate), daysPassed, totalMins / 60L, totalMins % 60L,
            decimalHours, contDays, contRem / 60L, contRem % 60L,
            intervalHours, remainText, remainStatus, nextToStr, alert
        )
    }

    private fun computeToAlert(daysLeft: Long, leftHours: Double, decimalHours: Double, nextToDate: LocalDate, notifyDays: Long): AppAlert? {
        val dateStr = formatRu(nextToDate)
        return when {
            daysLeft < 0L -> AppAlert(
                AlertLevel.OVERDUE,
                "🔴 ПРОПУЩЕНО Т/О! (ПРОСТРОЧЕННЯ ${abs(daysLeft)} ДН.)",
                "Т/О потрібно було зробити $dateStr. Перевищення ресурсу: ${fmtNum(abs(leftHours))} м/г."
            )
            daysLeft == 0L -> AppAlert(
                AlertLevel.TODAY,
                "🟠 СЬОГОДНІ Т/О, НЕ ЗАБУДЬТЕ!",
                "Настав день проведення Т/О ($dateStr). Загальне напрацювання: ${String.format(Locale.US, "%.2f", decimalHours)} м/г."
            )
            daysLeft <= notifyDays -> AppAlert(
                AlertLevel.TODAY,
                "🟠 НА ПІДХОДІ Т/О (${if (daysLeft == 1L) "ЗАВТРА" else "ЗА $daysLeft ДН."})",
                "До Т/О залишилось $daysLeft дн. (залишок ${fmtNum(maxOf(0.0, leftHours))} м/г). Планова дата: $dateStr."
            )
            else -> null
        }
    }

    fun computeFuel(model: GenModel, today: LocalDate = LocalDate.now()): FuelResult {
        val volume = parseDoubleSafe(model.fuelVolume)
        val rate = parseDoubleSafe(model.fuelRate)
        val warnDays = parseNotifyDays(model.fuelNotifyDays, 2)
        if (!volume.isFinite() || volume <= 0.0 || !rate.isFinite() || rate <= 0.0) {
            return FuelResult(false, "—", "—", "—", 0.0, 0.0, warnDays, emptyList(), 0, -1, null)
        }
        val startDate = parseIso(model.fuelDate)
        val fullDays = floor(volume / rate).toInt()
        val hasRem = round2(volume - fullDays * rate) > 0.001
        val daysLabel = if (hasRem) "$fullDays ДН. (+ЗАЛ.)" else "$fullDays ДН."
        val endDateRu = formatRu(startDate.plusDays(fullDays.toLong()))
        val totalRows = if (hasRem) fullDays + 1 else fullDays
        val maxRows = minOf(totalRows, 730)

        val diffFromStart = ChronoUnit.DAYS.between(startDate, today)
        val todayStart = if (diffFromStart < 0L) volume else maxOf(0.0, round2(volume - diffFromStart * rate))
        val todayRemaining = if (diffFromStart < 0L) volume else maxOf(0.0, round2(volume - (diffFromStart + 1) * rate))
        val rows = ArrayList<FuelRow>(maxRows)
        var cur = volume
        var todayIdx = -1
        for (i in 0 until maxRows) {
            val rowDate = startDate.plusDays(i.toLong())
            val isToday = rowDate == today
            if (isToday) todayIdx = i
            val startVol = round2(cur)
            val spend = minOf(startVol, rate)
            val endVol = maxOf(0.0, round2(startVol - spend))
            cur = endVol
            rows.add(FuelRow(i + 1, rowDate.toString(), formatRu(rowDate), isToday, startVol, spend, endVol))
        }

        val daysLeftApprox = ceil(todayRemaining / rate).toInt()
        val fuelAlert = when {
            diffFromStart >= 0L && todayStart <= 0.0 -> AppAlert(
                AlertLevel.OVERDUE,
                "🔴 ПАЛИВО ЗАКІНЧИЛОСЬ!",
                "Запас палива вичерпано ще $endDateRu. Потрібна термінова дозаправка!"
            )
            todayRemaining <= 0.0 -> AppAlert(
                AlertLevel.TODAY,
                "🟠 СЬОГОДНІ ЗАКІНЧУЄТЬСЯ ПАЛИВО, НЕ ЗАБУДЬТЕ ДОЗАПРАВИТИ!",
                "Залишок на початок дня: ${fmtNum(todayStart)} л (витрата ${fmtNum(rate)} л/добу). На кінець дня палива не залишиться."
            )
            warnDays > 0 && todayRemaining <= rate * warnDays -> AppAlert(
                AlertLevel.TODAY,
                "🟠 ЗАКІНЧУЄТЬСЯ ПАЛИВО (НА $daysLeftApprox ДН.)",
                "Залишок на сьогодні: ${fmtNum(todayRemaining)} л (при витраті ${fmtNum(rate)} л/добу). Закінчення: $endDateRu."
            )
            else -> null
        }
        return FuelResult(true, daysLabel, endDateRu, "${fmtNum(todayRemaining)} Л", todayRemaining, rate, warnDays, rows, totalRows, todayIdx, fuelAlert)
    }

    fun getTodayFuelSnapshot(model: GenModel, today: LocalDate = LocalDate.now()): FuelSnapshot {
        val volRaw = parseDoubleSafe(model.fuelVolume)
        val rateRaw = parseDoubleSafe(model.fuelRate)
        val volume = if (volRaw.isFinite() && volRaw > 0.0) volRaw else 0.0
        val rate = if (rateRaw.isFinite() && rateRaw > 0.0) rateRaw else 0.0
        val diffDays = ChronoUnit.DAYS.between(parseIso(model.fuelDate), today)
        return if (diffDays < 0L) {
            FuelSnapshot(today.toString(), volume, rate, volume, volume)
        } else {
            val todayStart = maxOf(0.0, round2(volume - diffDays * rate))
            val todaySpend = if (rate > 0.0) minOf(todayStart, rate) else 0.0
            FuelSnapshot(today.toString(), volume, rate, todayStart, maxOf(0.0, round2(todayStart - todaySpend)))
        }
    }
}
