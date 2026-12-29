package com.planpareja.app.domain.model

sealed interface EstadoSesionApp {
    data object Cargando : EstadoSesionApp
    data object NoAutenticado : EstadoSesionApp
    data class SinPareja(val usuario: UsuarioPerfil, val esDemo: Boolean = false) : EstadoSesionApp
    data class ConPareja(
        val usuario: UsuarioPerfil,
        val pareja: ParejaInfo,
        val esDemo: Boolean = false
    ) : EstadoSesionApp
}
