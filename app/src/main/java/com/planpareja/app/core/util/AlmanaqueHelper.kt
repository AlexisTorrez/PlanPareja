package com.planpareja.app.core.util

import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class FiltroEventos {
    PROXIMOS,
    PROPUESTAS,
    CONFIRMADOS
}

data class CeldaAlmanaque(
    val fecha: LocalDate,
    val esDelMesActual: Boolean,
    val esHoy: Boolean,
    val tieneConfirmado: Boolean,
    val tienePropuesta: Boolean,
    val esDiaMesaniversario: Boolean
) {
    val tieneAlgunEvento: Boolean get() = tieneConfirmado || tienePropuesta
}

object AlmanaqueHelper {

    fun construirGrillaMensual(
        mes: YearMonth,
        eventosActivos: List<Evento>,
        hoy: LocalDate = LocalDate.now(),
        fechaAniversario: LocalDate? = null
    ): List<CeldaAlmanaque> {
        val primerDiaMes = mes.atDay(1)
        // Lunes = 0 ... Domingo = 6
        val desplazamientoInicio = (primerDiaMes.dayOfWeek.value - DayOfWeek.MONDAY.value).mod(7)
        val fechaArranqueGrilla = primerDiaMes.minusDays(desplazamientoInicio.toLong())

        val diaHitoMes = fechaAniversario?.let {
            AniversarioCalculator.fechaEnMes(mes, it.dayOfMonth)
        }

        return (0 until 42).map { indice ->
            val fecha = fechaArranqueGrilla.plusDays(indice.toLong())
            val eventosDelDia = eventosActivos.filter { evento ->
                evento.estado != EstadoEvento.COMPLETADO &&
                    evento.estado != EstadoEvento.CANCELADO &&
                    evento.ocurreEnFecha(fecha)
            }

            CeldaAlmanaque(
                fecha = fecha,
                esDelMesActual = YearMonth.from(fecha) == mes,
                esHoy = fecha == hoy,
                tieneConfirmado = eventosDelDia.any { it.estado == EstadoEvento.CONFIRMADO },
                tienePropuesta = eventosDelDia.any { it.estado == EstadoEvento.PROPUESTA },
                esDiaMesaniversario = diaHitoMes == fecha
            )
        }
    }

    fun filtrarEventosActivos(
        eventos: List<Evento>,
        filtro: FiltroEventos,
        fechaSeleccionada: LocalDate?,
        hoy: LocalDate = LocalDate.now()
    ): List<Evento> {
        return eventos
            .asSequence()
            .filter { it.estado != EstadoEvento.COMPLETADO && it.estado != EstadoEvento.CANCELADO }
            .filter { fechaSeleccionada != null || !it.fechaFinLocal.isBefore(hoy) }
            .filter { evento ->
                when (filtro) {
                    FiltroEventos.PROXIMOS -> true
                    FiltroEventos.PROPUESTAS -> evento.estado == EstadoEvento.PROPUESTA
                    FiltroEventos.CONFIRMADOS -> evento.estado == EstadoEvento.CONFIRMADO
                }
            }
            .filter { evento ->
                fechaSeleccionada == null || evento.ocurreEnFecha(fechaSeleccionada)
            }
            .sortedBy { it.fechaInicio }
            .toList()
    }
}

