package com.planpareja.app

import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.ui.PlanParejaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class PlanParejaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var authRepo: FakeAuthRepository
    private lateinit var parejaRepo: FakeParejaRepository
    private lateinit var eventosRepo: FakeEventosRepository
    private lateinit var peliculasRepo: FakePeliculasRepository
    private lateinit var latidosRepo: FakeLatidosRepository
    private lateinit var dibujosRepo: FakeDibujosRepository
    private lateinit var viewModel: PlanParejaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepo = FakeAuthRepository()
        parejaRepo = FakeParejaRepository()
        eventosRepo = FakeEventosRepository()
        peliculasRepo = FakePeliculasRepository()
        latidosRepo = FakeLatidosRepository()
        dibujosRepo = FakeDibujosRepository()
        viewModel = PlanParejaViewModel(
            authRepository = authRepo,
            parejaRepository = parejaRepo,
            eventosRepository = eventosRepo,
            peliculasRepository = peliculasRepo,
            latidosRepository = latidosRepo,
            dibujosRepository = dibujosRepo
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `proximaSalidita elige el evento activo mas cercano y descarta completados o pasados`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.proximaSalidita.collect()
        }

        val zone = ZoneId.systemDefault()
        val hoy = LocalDate.now()
        val pasado = Evento(
            id = "pasado",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Pasado",
            fechaInicio = hoy.minusDays(5).atTime(18, 0).atZone(zone),
            fechaFin = hoy.minusDays(5).atTime(20, 0).atZone(zone),
            estado = EstadoEvento.CONFIRMADO
        )
        val completado = Evento(
            id = "completado",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Ya vivido",
            fechaInicio = hoy.plusDays(1).atTime(18, 0).atZone(zone),
            fechaFin = hoy.plusDays(1).atTime(20, 0).atZone(zone),
            estado = EstadoEvento.COMPLETADO
        )
        val lejano = Evento(
            id = "lejano",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Viaje",
            fechaInicio = hoy.plusDays(10).atTime(10, 0).atZone(zone),
            fechaFin = hoy.plusDays(12).atTime(18, 0).atZone(zone),
            estado = EstadoEvento.PROPUESTA
        )
        val proximo = Evento(
            id = "proximo",
            parejaId = "p1",
            creadoPor = "u1",
            titulo = "Merienda",
            fechaInicio = hoy.plusDays(2).atTime(17, 0).atZone(zone),
            fechaFin = hoy.plusDays(2).atTime(19, 0).atZone(zone),
            estado = EstadoEvento.CONFIRMADO
        )

        eventosRepo._eventos.value = listOf(pasado, completado, lejano, proximo)
        advanceUntilIdle()

        assertEquals("proximo", viewModel.proximaSalidita.value?.id)
    }

    @Test
    fun `pelisPorVer, pelisVistas y promedioEstrellasPelis se actualizan reactivamente`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.pelisPorVer.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.pelisVistas.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.promedioEstrellasPelis.collect() }

        val hoy = LocalDate.now()
        peliculasRepo._peliculas.value = listOf(
            Pelicula("1", "p1", "u1", titulo = "Interestelar", esVista = false),
            Pelicula("2", "p1", "u1", titulo = "Chihiro", esVista = true, puntuacion = 5, fechaVista = hoy),
            Pelicula("3", "p1", "u1", titulo = "Amélie", esVista = true, puntuacion = 3, fechaVista = hoy.minusDays(1))
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.pelisPorVer.value.size)
        assertEquals(2, viewModel.pelisVistas.value.size)
        assertEquals(4.0, viewModel.promedioEstrellasPelis.value, 0.001)
    }

    @Test
    fun `crearPareja actualiza feedback con codigo generado y ejecuta callback`() = runTest {
        var codigoCallback: InvitacionActiva? = null

        viewModel.crearPareja("Sofía & Mateo", LocalDate.of(2024, 6, 14)) { inv ->
            codigoCallback = inv
        }
        advanceUntilIdle()

        val fb = viewModel.feedback.value
        assertFalse(fb.cargandoAccion)
        assertEquals("PAREJA26", fb.ultimoCodigoGenerado?.codigo)
        assertEquals("PAREJA26", codigoCallback?.codigo)
        assertTrue(fb.mensaje.orEmpty().contains("Pareja creada"))
    }

    @Test
    fun `marcarEventoCompletado mueve el evento a recuerdos y respeta filtro por categoria`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.recuerdosFiltrados.collect()
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.cantidadRecuerdos.collect()
        }

        val zone = ZoneId.systemDefault()
        val hoy = LocalDate.now()
        eventosRepo._eventos.value = listOf(
            Evento(
                id = "ev-1",
                parejaId = "p1",
                creadoPor = "u1",
                titulo = "Cena de aniversario",
                fechaInicio = hoy.atTime(21, 0).atZone(zone),
                fechaFin = hoy.atTime(23, 0).atZone(zone),
                estado = EstadoEvento.CONFIRMADO,
                categoria = CategoriaEvento.COMIDA
            )
        )

        var completadoCallback = false
        viewModel.marcarEventoCompletado(
            CompletarEventoInput(
                eventoId = "ev-1",
                puntuacion = 5,
                notaRecuerdo = "Inolvidable",
                categoria = CategoriaEvento.ANIVERSARIO
            )
        ) {
            completadoCallback = true
        }
        advanceUntilIdle()

        assertTrue(completadoCallback)
        assertEquals(1, viewModel.cantidadRecuerdos.value)

        viewModel.cambiarFiltroRecuerdos(CategoriaEvento.COMIDA)
        advanceUntilIdle()
        assertEquals(0, viewModel.recuerdosFiltrados.value.size)

        viewModel.cambiarFiltroRecuerdos(CategoriaEvento.ANIVERSARIO)
        advanceUntilIdle()
        assertEquals(1, viewModel.recuerdosFiltrados.value.size)
    }

    @Test
    fun `enviarToqueAmor maneja exito y oculta detalles tecnicos ante error de base de datos`() = runTest {
        viewModel.enviarToqueAmor()
        advanceUntilIdle()
        assertTrue(viewModel.feedback.value.mensaje.orEmpty().contains("Latido de amor enviado"))

        latidosRepo.errorForzado = IllegalStateException("new row violates row-level security policy for relation \"toques_amor\"")
        viewModel.enviarToqueAmor()
        advanceUntilIdle()
        assertEquals("No se pudo enviar el latido", viewModel.feedback.value.mensaje)
    }

    @Test
    fun `guardarPelicula notifica fallo al callback y detiene indicador de carga`() = runTest {
        peliculasRepo.errorForzado = IllegalArgumentException("El título es obligatorio")
        var resultadoCallback: Boolean? = null

        viewModel.guardarPelicula("", null, null) { exito ->
            resultadoCallback = exito
        }
        advanceUntilIdle()

        assertEquals(false, resultadoCallback)
        assertFalse(viewModel.feedback.value.cargandoAccion)
        assertEquals("El título es obligatorio", viewModel.feedback.value.mensaje)

        viewModel.limpiarMensaje()
        assertNull(viewModel.feedback.value.mensaje)
    }
}
