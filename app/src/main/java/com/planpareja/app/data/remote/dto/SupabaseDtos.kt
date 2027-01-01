package com.planpareja.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UsuarioDto(
    val id: String,
    val email: String,
    val nombre: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("fcm_token") val fcmToken: String? = null
)

@Serializable
data class ParejaDto(
    val id: String,
    val nombre: String,
    @SerialName("fecha_aniversario") val fechaAniversario: String? = null
)

@Serializable
data class ParejaUpdateDto(
    val nombre: String,
    @SerialName("fecha_aniversario") val fechaAniversario: String? = null
)

@Serializable
data class ParejaMiembroDto(
    val id: Long? = null,
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("usuario_id") val usuarioId: String,
    val rol: String = "miembro"
)

@Serializable
data class InvitacionParejaDto(
    val id: String,
    @SerialName("pareja_id") val parejaId: String,
    val codigo: String,
    @SerialName("expira_en") val expiraEn: String,
    val usado: Boolean = false
)

@Serializable
data class EventoDto(
    val id: String,
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("creado_por") val creadoPor: String,
    val titulo: String,
    val descripcion: String? = null,
    @SerialName("portada_url") val portadaUrl: String? = null,
    @SerialName("link_post") val linkPost: String? = null,
    @SerialName("fecha_inicio") val fechaInicio: String,
    @SerialName("fecha_fin") val fechaFin: String,
    @SerialName("ubicacion_texto") val ubicacionTexto: String? = null,
    @SerialName("costo_por_persona") val costoPorPersona: Double = 0.0,
    val estado: String = "propuesta",
    val categoria: String = "Cita",
    val puntuacion: Int? = null,
    @SerialName("nota_recuerdo") val notaRecuerdo: String? = null
)

@Serializable
data class EventoInsertDto(
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("creado_por") val creadoPor: String,
    val titulo: String,
    val descripcion: String? = null,
    @SerialName("portada_url") val portadaUrl: String? = null,
    @SerialName("link_post") val linkPost: String? = null,
    @SerialName("fecha_inicio") val fechaInicio: String,
    @SerialName("fecha_fin") val fechaFin: String,
    @SerialName("ubicacion_texto") val ubicacionTexto: String? = null,
    @SerialName("costo_por_persona") val costoPorPersona: Double = 0.0,
    val estado: String = "propuesta",
    val categoria: String = "Cita"
)

@Serializable
data class EventoUpdateDto(
    val titulo: String,
    val descripcion: String? = null,
    @SerialName("portada_url") val portadaUrl: String? = null,
    @SerialName("link_post") val linkPost: String? = null,
    @SerialName("fecha_inicio") val fechaInicio: String,
    @SerialName("fecha_fin") val fechaFin: String,
    @SerialName("ubicacion_texto") val ubicacionTexto: String? = null,
    @SerialName("costo_por_persona") val costoPorPersona: Double = 0.0,
    val estado: String,
    val categoria: String
)

@Serializable
data class EventoCompletarUpdateDto(
    val estado: String,
    val puntuacion: Int,
    @SerialName("nota_recuerdo") val notaRecuerdo: String?,
    val categoria: String
)

@Serializable
data class EventoEstadoUpdateDto(
    val estado: String
)

@Serializable
data class EventoFotoDto(
    val id: String? = null,
    @SerialName("evento_id") val eventoId: String,
    @SerialName("subido_por") val subidoPor: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("url_publica") val urlPublica: String
)

@Serializable
data class CrearParejaRpcParams(
    @SerialName("p_nombre") val nombre: String,
    @SerialName("p_fecha_aniversario") val fechaAniversario: String? = null
)

@Serializable
data class RegenerarCodigoRpcParams(
    @SerialName("p_pareja_id") val parejaId: String
)

@Serializable
data class UnirseCodigoRpcParams(
    @SerialName("p_codigo") val codigo: String
)

@Serializable
data class CrearParejaRpcResponse(
    @SerialName("pareja_id") val parejaId: String,
    val codigo: String,
    @SerialName("expira_en") val expiraEn: String
)

@Serializable
data class UnirseParejaRpcResponse(
    @SerialName("pareja_id") val parejaId: String? = null,
    val error: String? = null
)

@Serializable
data class PrevisualizarInvitacionRpcResponse(
    @SerialName("pareja_id") val parejaId: String? = null,
    @SerialName("pareja_nombre") val parejaNombre: String? = null,
    @SerialName("creador_nombre") val creadorNombre: String? = null,
    @SerialName("creador_avatar_url") val creadorAvatarUrl: String? = null,
    val error: String? = null
)

@Serializable
data class DesvincularMiembroRpcResponse(
    val desvinculado: Boolean = true,
    @SerialName("nuevo_codigo") val nuevoCodigo: String? = null,
    @SerialName("expira_en") val expiraEn: String? = null
)

@Serializable
data class PeliculaDto(
    val id: String,
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("creado_por") val creadoPor: String,
    val titulo: String,
    val sinopsis: String? = null,
    @SerialName("foto_portada_url") val fotoPortadaUrl: String? = null,
    @SerialName("es_vista") val esVista: Boolean = false,
    val puntuacion: Int? = null,
    @SerialName("comentario_resena") val comentarioResena: String? = null,
    @SerialName("fecha_vista") val fechaVista: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null
)

@Serializable
data class PeliculaInsertDto(
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("creado_por") val creadoPor: String,
    val titulo: String,
    val sinopsis: String? = null,
    @SerialName("foto_portada_url") val fotoPortadaUrl: String? = null,
    @SerialName("es_vista") val esVista: Boolean = false
)

@Serializable
data class PeliculaMarcarVistaDto(
    @SerialName("es_vista") val esVista: Boolean,
    val puntuacion: Int,
    @SerialName("comentario_resena") val comentarioResena: String?,
    @SerialName("fecha_vista") val fechaVista: String?
)

@Serializable
data class ToqueAmorDto(
    val id: String? = null,
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("enviado_por") val enviadoPor: String,
    @SerialName("nombre_remitente") val nombreRemitente: String,
    @SerialName("creado_en") val creadoEn: String? = null
)

@Serializable
data class DibujoParejaDto(
    @SerialName("pareja_id") val parejaId: String,
    @SerialName("autor_id") val autorId: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("actualizado_en") val actualizadoEn: String? = null
)

@Serializable
data class ContextoInvitacionDto(
    val codigo: String,
    @SerialName("expira_en") val expiraEn: String
)

@Serializable
data class ContextoParejaDetalleDto(
    val id: String,
    val nombre: String,
    @SerialName("fecha_aniversario") val fechaAniversario: String? = null,
    @SerialName("creador_id") val creadorId: String? = null,
    val miembros: List<UsuarioDto> = emptyList(),
    @SerialName("invitacion_activa") val invitacionActiva: ContextoInvitacionDto? = null
)

@Serializable
data class ContextoParejaRpcResponse(
    val usuario: UsuarioDto? = null,
    val pareja: ContextoParejaDetalleDto? = null
)



