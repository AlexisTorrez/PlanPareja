package com.planpareja.app

import com.planpareja.app.core.util.AlmanaqueHelper
import com.planpareja.app.core.util.AniversarioCalculator
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class PlanParejaLogicTest {

    @Test
    fun `calcula dias totales, mesaniversario y aniversario igual al dashboard`() {
        val inicio = LocalDate.of(2024, 6, 14)
        val hoy = LocalDate.of(2026, 10, 4)

        val resumen = AniversarioCalculator.calcular(fechaInicioRelacion = inicio, hoy = hoy)

        assertEquals(842L, resumen.totalDiasJuntos)
        assertEquals(10L, resumen.diasParaMesaniversario)
        assertEquals(28L, resumen.numeroMesaniversario)
        assertEquals(253L, resumen.diasParaAniversario)
        assertEquals(3, resumen.numeroAniversario)
    }

    @Test
    fun `ajusta mesaniversario cuando el inicio fue dia 31 en meses de 30 o 28 dias`() {
        val inicio = LocalDate.of(2026, 1, 31)
        val hoyFeb = LocalDate.of(2026, 2, 10)

        val resumen = AniversarioCalculator.calcular(fechaInicioRelacion = inicio, hoy = hoyFeb)

        // 2026 no es bisiesto -> febrero cierra el 28 (faltan 18 días desde el 10/02)
        assertEquals(18L, resumen.diasParaMesaniversario)
        assertEquals(1L, resumen.numeroMesaniversario)
    }

    @Test
    fun `redondea todos los dias de un evento multi-dia en el almanaque`() {
        val zone = ZoneId.of("America/Argentina/Buenos_Aires")
        val eventoMultiDia = Evento(
            id = "ev-rango",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Algo de verano",
            fechaInicio = LocalDate.of(2026, 11, 22).atTime(10, 0).atZone(zone),
            fechaFin = LocalDate.of(2026, 11, 30).atTime(18, 0).atZone(zone),
            costoPorPersona = 0.0,
            estado = EstadoEvento.CONFIRMADO
        )

        val celdas = AlmanaqueHelper.construirGrillaMensual(
            mes = YearMonth.of(2026, 11),
            eventosActivos = listOf(eventoMultiDia),
            hoy = LocalDate.of(2026, 11, 5)
        )

        val porFecha = celdas.associateBy { it.fecha }
        assertFalse(porFecha.getValue(LocalDate.of(2026, 11, 21)).tieneAlgunEvento)
        for (dia in 22..30) {
            val celda = porFecha.getValue(LocalDate.of(2026, 11, dia))
            assertTrue("El día $dia de noviembre debe marcarse con evento", celda.tieneConfirmado)
        }
        assertTrue(eventoMultiDia.esGratis)
        assertTrue(eventoMultiDia.esMultiDia)
    }

    @Test
    fun `filtra eventos completados fuera de la lista activa`() {
        val zone = ZoneId.of("America/Argentina/Buenos_Aires")
        val hoy = LocalDate.of(2026, 11, 5)
        val activo = Evento(
            id = "1",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Paseo Costero San Isidro",
            fechaInicio = LocalDate.of(2026, 11, 15).atTime(15, 0).atZone(zone),
            fechaFin = LocalDate.of(2026, 11, 15).atTime(19, 0).atZone(zone),
            estado = EstadoEvento.PROPUESTA
        )
        val completado = activo.copy(id = "2", estado = EstadoEvento.COMPLETADO)

        val resultado = AlmanaqueHelper.filtrarEventosActivos(
            eventos = listOf(activo, completado),
            filtro = FiltroEventos.PROXIMOS,
            fechaSeleccionada = null,
            hoy = hoy
        )

        assertEquals(1, resultado.size)
        assertEquals("1", resultado.first().id)
    }

    @Test
    fun `muestra evento pasado no finalizado cuando el usuario toca esa fecha en el calendario`() {
        val zone = ZoneId.of("America/Argentina/Buenos_Aires")
        val hoy = LocalDate.of(2026, 11, 26)
        val eventoPasado = Evento(
            id = "pasado",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Cena pendiente de cerrar",
            fechaInicio = LocalDate.of(2026, 11, 13).atTime(20, 0).atZone(zone),
            fechaFin = LocalDate.of(2026, 11, 13).atTime(23, 0).atZone(zone),
            estado = EstadoEvento.CONFIRMADO
        )

        val sinFecha = AlmanaqueHelper.filtrarEventosActivos(
            eventos = listOf(eventoPasado),
            filtro = FiltroEventos.PROXIMOS,
            fechaSeleccionada = null,
            hoy = hoy
        )
        assertEquals(0, sinFecha.size)

        val conFecha = AlmanaqueHelper.filtrarEventosActivos(
            eventos = listOf(eventoPasado),
            filtro = FiltroEventos.PROXIMOS,
            fechaSeleccionada = LocalDate.of(2026, 11, 13),
            hoy = hoy
        )
        assertEquals(1, conFecha.size)
        assertEquals("pasado", conFecha.first().id)
    }
}

