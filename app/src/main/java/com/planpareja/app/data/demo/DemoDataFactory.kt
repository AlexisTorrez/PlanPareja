package com.planpareja.app.data.demo

import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.domain.model.UsuarioPerfil
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal object DemoDataFactory {

    fun usuarioDemo() = UsuarioPerfil(
        id = "demo-user-1",
        email = "sofia@planpareja.app",
        nombre = "Sofía"
    )

    fun companeroDemo() = UsuarioPerfil(
        id = "demo-user-2",
        email = "mateo@planpareja.app",
        nombre = "Mateo"
    )

    fun parejaDemo(
        usuario: UsuarioPerfil,
        companero: UsuarioPerfil
    ) = ParejaInfo(
        id = "demo-pareja-1",
        nombre = "Sofía & Mateo",
        fechaAniversario = LocalDate.of(2024, 6, 14),
        miembros = listOf(usuario, companero),
        invitacionActiva = null
    )

    fun crearEventosEjemplo(
        parejaId: String,
        usuario1: UsuarioPerfil,
        usuario2: UsuarioPerfil?
    ): List<Evento> {
        val zone = ZoneId.systemDefault()
        val hoy = LocalDate.now()
        val anio = hoy.year
        val mes = hoy.monthValue

        fun fechaEnMesActualOSiguiente(dia: Int, hora: Int, minuto: Int = 0): ZonedDateTime {
            val baseMes = LocalDate.of(anio, mes, dia.coerceAtMost(hoy.lengthOfMonth()))
            val fechaReal = if (baseMes.isBefore(hoy)) baseMes.plusMonths(1) else baseMes
            return fechaReal.atTime(hora, minuto).atZone(zone)
        }

        val inicioRango = fechaEnMesActualOSiguiente(22, 10, 0)
        val finRango = inicioRango.plusDays(6).withHour(18).withMinute(0)

        return listOf(
            Evento(
                id = "ev-ejemplo-1",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Inauguración Paseo Costero San Isidro",
                descripcion = "Recital de Adrián Berra, DJ en vivo, stands de gastronomía junto al río.",
                linkPost = "https://instagram.com",
                fechaInicio = fechaEnMesActualOSiguiente(15, 15, 0),
                fechaFin = fechaEnMesActualOSiguiente(15, 19, 0),
                ubicacionTexto = "Sebastián Elcano 1600, Martínez",
                costoPorPersona = 0.0,
                estado = EstadoEvento.CONFIRMADO,
                categoria = CategoriaEvento.MUSICA
            ),
            Evento(
                id = "ev-ejemplo-2",
                parejaId = parejaId,
                creadoPor = usuario2?.id ?: usuario1.id,
                nombreCreador = usuario2?.nombre ?: usuario1.nombre,
                titulo = "Feria de la Chinita · Cultura Venezolana",
                descripcion = "Stands de comida típica, artesanías, música en vivo y paseo al aire libre.",
                linkPost = "https://instagram.com",
                fechaInicio = fechaEnMesActualOSiguiente(22, 10, 0),
                fechaFin = fechaEnMesActualOSiguiente(22, 18, 0),
                ubicacionTexto = "Parque 3 de Febrero, Palermo",
                costoPorPersona = 0.0,
                estado = EstadoEvento.PROPUESTA,
                categoria = CategoriaEvento.COMIDA
            ),
            Evento(
                id = "ev-ejemplo-3",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Semana de Feria de Verano",
                descripcion = "Salidita multi-día con stands gastronómicos, artesanías y música al atardecer.",
                linkPost = "https://instagram.com",
                fechaInicio = inicioRango,
                fechaFin = finRango,
                ubicacionTexto = "Parque 3 de Febrero, Palermo",
                costoPorPersona = 0.0,
                estado = EstadoEvento.CONFIRMADO,
                categoria = CategoriaEvento.PASEO
            ),
            Evento(
                id = "ev-recuerdo-1",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Noche de las Heladerías · CafecitoBA",
                descripcion = "Probamos tres gustos nuevos caminando por Palermo.",
                fechaInicio = hoy.minusDays(18).atTime(20, 0).atZone(zone),
                fechaFin = hoy.minusDays(18).atTime(23, 0).atZone(zone),
                ubicacionTexto = "Palermo Soho, CABA",
                costoPorPersona = 6500.0,
                estado = EstadoEvento.COMPLETADO,
                categoria = CategoriaEvento.COMIDA,
                puntuacion = 5,
                notaRecuerdo = "Caminamos bajo las luces y terminamos eligiendo pistacho en las dos heladerías."
            ),
            Evento(
                id = "ev-recuerdo-2",
                parejaId = parejaId,
                creadoPor = usuario2?.id ?: usuario1.id,
                nombreCreador = usuario2?.nombre ?: usuario1.nombre,
                titulo = "La Noche de los Museos",
                descripcion = "Recorrido cultural nocturno con música en los jardines.",
                fechaInicio = hoy.minusDays(34).atTime(19, 30).atZone(zone),
                fechaFin = hoy.minusDays(34).atTime(23, 30).atZone(zone),
                ubicacionTexto = "Av. del Libertador 1473, CABA",
                costoPorPersona = 0.0,
                estado = EstadoEvento.COMPLETADO,
                categoria = CategoriaEvento.PASEO,
                puntuacion = 5,
                notaRecuerdo = "Nos perdimos buscando la terraza y encontramos el mejor concierto acústico."
            )
        )
    }

    fun crearPeliculasEjemplo(
        parejaId: String,
        usuario1: UsuarioPerfil,
        usuario2: UsuarioPerfil?
    ): List<Pelicula> {
        val hoy = LocalDate.now()
        val zone = ZoneId.systemDefault()
        return listOf(
            Pelicula(
                id = "peli-ejemplo-1",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Interestelar",
                sinopsis = "Un grupo de astronautas viaja a través de un agujero de gusano para salvar a la humanidad.",
                fotoPortadaUrl = null,
                esVista = false,
                creadoEn = hoy.minusDays(5).atStartOfDay(zone)
            ),
            Pelicula(
                id = "peli-ejemplo-2",
                parejaId = parejaId,
                creadoPor = usuario2?.id ?: usuario1.id,
                nombreCreador = usuario2?.nombre ?: usuario1.nombre,
                titulo = "Amélie",
                sinopsis = "Una joven camarera parisina decide ayudar en secreto a cambiar la vida de las personas.",
                fotoPortadaUrl = null,
                esVista = false,
                creadoEn = hoy.minusDays(2).atStartOfDay(zone)
            ),
            Pelicula(
                id = "peli-ejemplo-3",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "El Viaje de Chihiro",
                sinopsis = "Chihiro entra a un mundo mágico gobernado por dioses y brujas.",
                fotoPortadaUrl = null,
                esVista = true,
                puntuacion = 5,
                comentarioResena = "Hermosa animación de Ghibli. La vimos comiendo ramen casero en una noche de lluvia 🍜🌧️",
                fechaVista = hoy.minusDays(14),
                creadoEn = hoy.minusDays(20).atStartOfDay(zone)
            )
        )
    }
}
