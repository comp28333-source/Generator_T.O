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
    val fontScale: Float = 1.0f
)

enum class AlertLevel { SOON, TODAY, OVERDUE }

data class AppAlert(
    val level: AlertLevel,
    val title: String,
    val body: String
)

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

    fun parseIso(iso: String): LocalDate {
        return try {
            LocalDate.parse(iso)
        } catch (_: Exception) {
            LocalDate.now()
        }
    }

    fun formatRu(iso: String): String {
        return try {
            LocalDate.parse(iso).format(ruFmt)
        } catch (_: Exception) {
            "--.--.----"
        }
    }

    fun formatRu(date: LocalDate): String = date.format(ruFmt)

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    fun fmtNum(n: Double): String {
        if (!n.isFinite()) return "0"
        val r = round2(n)
        return if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
    }

    fun parseDoubleSafe(s: String): Double {
        return s.trim().replace(',', '.').toDoubleOrNull() ?: Double.NaN
    }

    fun computeHours(model: GenModel, today: LocalDate = LocalDate.now()): HoursResult {
        val toDate = parseIso(model.toDate)
        val h = (model.workHours.trim().toIntOrNull() ?: 0).coerceAtLeast(0)
        val m = (model.workMins.trim().toIntOrNull() ?: 0).coerceIn(0, 59)
        val dailyMins = (h * 60 + m).toLong()
        val intervalRaw = parseDoubleSafe(model.toInterval)
        val intervalHours = if (intervalRaw.isFinite() && intervalRaw > 0.0) intervalRaw else 0.0

        val daysPassed = ChronoUnit.DAYS.between(toDate, today).coerceAtLeast(0L)
        val totalMins = daysPassed * dailyMins
        val totalH = totalMins / 60L
        val totalM = totalMins % 60L
        val decimalHours = totalMins / 60.0

        val contDays = totalMins / 1440L
        val contRem = totalMins % 1440L
        val contH = contRem / 60L
        val contM = contRem % 60L

        var nextToStr = "—"
        var remainText: String? = null
        var remainStatus = ToRemainStatus.NONE
        var alert: AppAlert? = null

        if (intervalHours > 0.0) {
            val leftHours = intervalHours - decimalHours
            var daysLeft: Long? = null

            if (dailyMins > 0L) {
                val dailyHours = dailyMins / 60.0
                val daysForTo = ceil(intervalHours / dailyHours).toLong()
                val nextToDate = toDate.plusDays(daysForTo)
                nextToStr = formatRu(nextToDate)
                daysLeft = ChronoUnit.DAYS.between(today, nextToDate)
                alert = computeToAlert(daysLeft, leftHours, decimalHours, nextToDate)
            }

            when {
                daysLeft != null && daysLeft < 0L -> {
                    remainStatus = ToRemainStatus.DANGER
                    remainText = "ПРОПУЩЕНО Т/О! (ПЕРЕВИЩЕННЯ ${fmtNum(abs(leftHours))} Г)"
                }
                daysLeft == 0L || leftHours <= 0.0 -> {
                    remainStatus = ToRemainStatus.WARN
                    remainText = "СЬОГОДНІ ДЕНЬ Т/О!"
                }
                daysLeft != null && daysLeft <= 2L -> {
                    remainStatus = ToRemainStatus.SOON
                    remainText = "${fmtNum(leftHours)} МОТОГОДИН (ЗАЛИШИЛОСЬ $daysLeft ДН.)"
                }
                else -> {
                    remainStatus = if (leftHours <= 10.0) ToRemainStatus.WARN else ToRemainStatus.OK
                    remainText = "${fmtNum(leftHours)} МОТОГОДИН"
                }
            }
        }

        return HoursResult(
            toDateRu = formatRu(toDate),
            daysPassed = daysPassed,
            totalH = totalH,
            totalM = totalM,
            decimalHours = decimalHours,
            contDays = contDays,
            contH = contH,
            contM = contM,
            intervalHours = intervalHours,
            remainText = remainText,
            remainStatus = remainStatus,
            nextToStr = nextToStr,
            alert = alert
        )
    }

    private fun computeToAlert(
        daysLeft: Long,
        leftHours: Double,
        decimalHours: Double,
        nextToDate: LocalDate
    ): AppAlert? {
        val dateStr = formatRu(nextToDate)
        return when {
            daysLeft == 2L || daysLeft == 1L -> AppAlert(
                level = AlertLevel.SOON,
                title = "🔵 СКОРО Т/О (${if (daysLeft == 2L) "ЗА 2 ДНІ" else "ЗАВТРА"})",
                body = "До Т/О залишилось $daysLeft дн. (залишок ${fmtNum(maxOf(0.0, leftHours))} м/г). Планова дата: $dateStr."
            )
            daysLeft == 0L -> AppAlert(
                level = AlertLevel.TODAY,
                title = "🟠 СЬОГОДНІ ДЕНЬ Т/О!",
                body = "Настав строк проведення Т/О ($dateStr). Загальне напрацювання: ${String.format(Locale.US, "%.2f", decimalHours)} м/г."
            )
            daysLeft < 0L -> AppAlert(
                level = AlertLevel.OVERDUE,
                title = "🔴 ПРОПУЩЕНО Т/О! (ПРОСТРОЧЕННЯ ${abs(daysLeft)} ДН.)",
                body = "Т/О потрібно було зробити $dateStr. Перевищення ресурсу: ${fmtNum(abs(leftHours))} м/г."
            )
            else -> null
        }
    }

    fun computeFuel(model: GenModel, today: LocalDate = LocalDate.now()): FuelResult {
        val volume = parseDoubleSafe(model.fuelVolume)
        val rate = parseDoubleSafe(model.fuelRate)
        if (!volume.isFinite() || volume <= 0.0 || !rate.isFinite() || rate <= 0.0) {
            return FuelResult(
                isValid = false,
                daysLabel = "—",
                endDateRu = "—",
                todayLabel = "—",
                todayRemaining = 0.0,
                rate = 0.0,
                rows = emptyList(),
                totalRows = 0,
                todayRowIndex = -1,
                alert = null
            )
        }

        val startDate = parseIso(model.fuelDate)
        val fullDays = floor(volume / rate).toInt()
        val rem = round2(volume - fullDays * rate)
        val hasRem = rem > 0.001

        val daysLabel = if (hasRem) "$fullDays ДН. (+ЗАЛ.)" else "$fullDays ДН."
        val endDate = startDate.plusDays(fullDays.toLong())
        val endDateRu = formatRu(endDate)

        val totalRows = if (hasRem) fullDays + 1 else fullDays
        val maxRows = minOf(totalRows, 730)

        val diffFromStart = ChronoUnit.DAYS.between(startDate, today)
        val todayRemaining = if (diffFromStart < 0L) {
            volume
        } else {
            maxOf(0.0, round2(volume - (diffFromStart + 1) * rate))
        }
        val todayLabel = "${fmtNum(todayRemaining)} Л"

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
            rows.add(
                FuelRow(
                    index = i + 1,
                    dateIso = rowDate.toString(),
                    dateRu = formatRu(rowDate),
                    isToday = isToday,
                    startVol = startVol,
                    spend = spend,
                    endVol = endVol
                )
            )
        }

        val daysUntilEnd = ChronoUnit.DAYS.between(today, endDate)
        val fuelAlert = when {
            todayRemaining <= 0.0 -> AppAlert(
                level = AlertLevel.OVERDUE,
                title = "🔴 ПАЛИВО ЗАКІНЧИЛОСЬ!",
                body = "Розрахунковий запас палива вичерпано ($endDateRu). Потрібна дозаправка."
            )
            daysUntilEnd <= 0L || todayRemaining < rate -> AppAlert(
                level = AlertLevel.TODAY,
                title = "🟠 ПАЛИВО ЗАКІНЧУЄТЬСЯ!",
                body = "Залишок на сьогодні: ${fmtNum(todayRemaining)} л (при витраті ${fmtNum(rate)} л/добу). Закінчення: $endDateRu."
            )
            daysUntilEnd <= 2L -> AppAlert(
                level = AlertLevel.SOON,
                title = "🔵 СКОРО ЗАКІНЧИТЬСЯ ПАЛИВО",
                body = "Палива вистачить до $endDateRu (залишок на сьогодні: ${fmtNum(todayRemaining)} л)."
            )
            else -> null
        }

        return FuelResult(
            isValid = true,
            daysLabel = daysLabel,
            endDateRu = endDateRu,
            todayLabel = todayLabel,
            todayRemaining = todayRemaining,
            rate = rate,
            rows = rows,
            totalRows = totalRows,
            todayRowIndex = todayIdx,
            alert = fuelAlert
        )
    }

    fun getTodayFuelSnapshot(model: GenModel, today: LocalDate = LocalDate.now()): FuelSnapshot {
        val volRaw = parseDoubleSafe(model.fuelVolume)
        val rateRaw = parseDoubleSafe(model.fuelRate)
        val volume = if (volRaw.isFinite() && volRaw > 0.0) volRaw else 0.0
        val rate = if (rateRaw.isFinite() && rateRaw > 0.0) rateRaw else 0.0
        val startDate = parseIso(model.fuelDate)
        val diffDays = ChronoUnit.DAYS.between(startDate, today)

        return if (diffDays < 0L) {
            FuelSnapshot(today.toString(), volume, rate, volume, volume)
        } else {
            val spentBeforeToday = diffDays * rate
            val todayStart = maxOf(0.0, round2(volume - spentBeforeToday))
            val todaySpend = if (rate > 0.0) minOf(todayStart, rate) else 0.0
            val todayEnd = maxOf(0.0, round2(todayStart - todaySpend))
            FuelSnapshot(today.toString(), volume, rate, todayStart, todayEnd)
        }
    }
}
