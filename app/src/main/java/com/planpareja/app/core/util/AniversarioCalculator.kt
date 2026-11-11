package com.planpareja.app.core.util

import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class ResumenHistoriaPareja(
    val totalDiasJuntos: Long,
    val anosDecimalesTexto: String,
    val desdeTexto: String,
    val desgloseTiempoTexto: String,
    val diasParaMesaniversario: Long,
    val numeroMesaniversario: Long,
    val fechaProximoMesaniversarioTexto: String,
    val diasParaAniversario: Long,
    val numeroAniversario: Int,
    val fechaProximoAniversarioTexto: String
)

object AniversarioCalculator {

    private val localeEs = Locale.forLanguageTag("es-AR")
    private val formatoCorto = DateTimeFormatter.ofPattern("d MMM", localeEs)
    private val formatoDesde = DateTimeFormatter.ofPattern("d MMM yyyy", localeEs)

    fun calcular(
        fechaInicioRelacion: LocalDate,
        hoy: LocalDate = LocalDate.now()
    ): ResumenHistoriaPareja {
        val inicioEfectivo = if (fechaInicioRelacion.isAfter(hoy)) hoy else fechaInicioRelacion
        val totalDias = ChronoUnit.DAYS.between(inicioEfectivo, hoy)
        val periodo = Period.between(inicioEfectivo, hoy)

        val anosDecimales = totalDias / 365.25
        val anosDecimalesTexto = String.format(Locale.US, "%.1f años", anosDecimales)

        val desglosePartes = buildList {
            if (periodo.years > 0) add("${periodo.years}a")
            if (periodo.months > 0 || periodo.years > 0) add("${periodo.months}m")
            add("${periodo.days}d")
        }.joinToString(" ")

        // Próximo mesaniversario (ajustando meses con menos días que el día original)
        val diaObjetivo = inicioEfectivo.dayOfMonth
        val mesActualFecha = fechaEnMes(YearMonth.from(hoy), diaObjetivo)
        val proximoMesaniversario = if (!mesActualFecha.isBefore(hoy) && mesActualFecha.isAfter(inicioEfectivo)) {
            mesActualFecha
        } else {
            fechaEnMes(YearMonth.from(hoy).plusMonths(1), diaObjetivo)
        }
        val diasMesaniversario = ChronoUnit.DAYS.between(hoy, proximoMesaniversario)
        val numeroMes = ChronoUnit.MONTHS.between(
            YearMonth.from(inicioEfectivo),
            YearMonth.from(proximoMesaniversario)
        ).coerceAtLeast(1L)

        // Próximo aniversario anual
        val candidatoEsteAno = fechaEnMes(YearMonth.of(hoy.year, inicioEfectivo.month), diaObjetivo)
        val proximoAniversario = if (!candidatoEsteAno.isBefore(hoy) && candidatoEsteAno.isAfter(inicioEfectivo)) {
            candidatoEsteAno
        } else {
            fechaEnMes(YearMonth.of(hoy.year + 1, inicioEfectivo.month), diaObjetivo)
        }
        val diasAniversario = ChronoUnit.DAYS.between(hoy, proximoAniversario)
        val numeroAniversario = (proximoAniversario.year - inicioEfectivo.year).coerceAtLeast(1)

        return ResumenHistoriaPareja(
            totalDiasJuntos = totalDias,
            anosDecimalesTexto = anosDecimalesTexto,
            desdeTexto = "Desde ${inicioEfectivo.format(formatoDesde).replace(".", "")}",
            desgloseTiempoTexto = desglosePartes,
            diasParaMesaniversario = diasMesaniversario,
            numeroMesaniversario = numeroMes,
            fechaProximoMesaniversarioTexto = proximoMesaniversario.format(formatoCorto)
                .replace(".", "")
                .replaceFirstChar { it.uppercase() },
            diasParaAniversario = diasAniversario,
            numeroAniversario = numeroAniversario,
            fechaProximoAniversarioTexto = proximoAniversario.format(formatoCorto)
                .replace(".", "")
                .replaceFirstChar { it.uppercase() }
        )
    }

    fun fechaEnMes(yearMonth: YearMonth, diaDeseado: Int): LocalDate {
        val diaAjustado = diaDeseado.coerceAtMost(yearMonth.lengthOfMonth())
        return yearMonth.atDay(diaAjustado)
    }
}

