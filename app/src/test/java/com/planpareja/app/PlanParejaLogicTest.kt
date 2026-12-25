package com.planpareja.app

import com.planpareja.app.core.util.AlmanaqueHelper
import com.planpareja.app.core.util.AniversarioCalculator
import com.planpareja.app.core.util.ErrorMapper
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.core.util.ImageValidator
import com.planpareja.app.data.remote.dto.EventoCompletarUpdateDto
import com.planpareja.app.data.remote.dto.PeliculaMarcarVistaDto
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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

    @Test
    fun `serializa estado y es_vista incluso con encodeDefaults en false`() {
        val json = Json { ignoreUnknownKeys = true }

        val eventoDto = EventoCompletarUpdateDto(
            estado = "completado",
            puntuacion = 5,
            notaRecuerdo = null,
            categoria = "Cita"
        )
        val eventoJson = json.encodeToString(eventoDto)
        assertTrue(eventoJson.contains("\"estado\":\"completado\""))
        assertTrue(eventoJson.contains("\"nota_recuerdo\":null"))

        val peliDto = PeliculaMarcarVistaDto(
            esVista = true,
            puntuacion = 4,
            comentarioResena = null,
            fechaVista = "2026-12-22"
        )
        val peliJson = json.encodeToString(peliDto)
        assertTrue(peliJson.contains("\"es_vista\":true"))
        assertTrue(peliJson.contains("\"comentario_resena\":null"))
    }

    @Test
    fun `oculta detalles tecnicos en ErrorMapper y conserva validaciones de dominio`() {
        val dbError = IllegalStateException("new row violates row-level security policy for relation \"eventos\" (https://xyz.supabase.co)")
        assertEquals(
            "Error al guardar",
            ErrorMapper.mensajeAmigable(dbError, "Error al guardar")
        )

        val dominioError = IllegalArgumentException("El código es inválido, ya fue utilizado o expiró.")
        assertEquals(
            "El código es inválido, ya fue utilizado o expiró.",
            ErrorMapper.mensajeAmigable(dominioError, "Error genérico")
        )
    }

    @Test
    fun `valida formato y tamano de imagen antes de subir`() {
        val jpegValido = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        ImageValidator.validarImagen(jpegValido)

        val pngValido = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        ImageValidator.validarImagen(pngValido)

        assertFalse(ImageValidator.esFormatoPermitido("hola mundo".toByteArray()))
    }
}

