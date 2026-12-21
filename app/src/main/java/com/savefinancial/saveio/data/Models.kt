package com.savefinancial.saveio.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class Cartera(
    val id: String,
    val nombre: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("created_at") val createdAt: String? = null,
    @Transient val myRole: String = "member",
) {
    val isOwner get() = myRole == "owner"
}

@Serializable
data class Gasto(
    val id: String,
    @SerialName("cartera_id") val carteraId: String,
    val descripcion: String = "",
    val monto: Double = 0.0,
    @SerialName("categoria_id") val categoriaId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    /** Quién pagó (requiere DIVIDIR_GASTOS_MIGRATION.sql; null si la columna no existe). */
    @SerialName("pagado_por") val pagadoPor: String? = null,
)

@Serializable
data class Ingreso(
    val id: String,
    @SerialName("cartera_id") val carteraId: String,
    val descripcion: String = "",
    val monto: Double = 0.0,
    val categoria: String = "otro",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Categoria(
    val id: String,
    val nombre: String,
    val icono: String = "receipt-outline",
    val color: String = "#4F8EF7",
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class MiembroRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    val role: String = "member",
)

@Serializable
data class MembershipRow(
    @SerialName("cartera_id") val carteraId: String,
    val role: String = "member",
)

@Serializable
data class CarteraNombre(val nombre: String? = null)

@Serializable
data class Invitacion(
    val id: String,
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("invited_email") val invitedEmail: String,
    @SerialName("invited_user_id") val invitedUserId: String? = null,
    @SerialName("inviter_id") val inviterId: String? = null,
    val status: String = "pending",
    val carteras: CarteraNombre? = null,
) {
    val carteraNombre get() = carteras?.nombre ?: "Cartera"
}

// ── DTOs de inserción ────────────────────────────────────────────────────────
@Serializable
data class NuevaCartera(val nombre: String, @SerialName("owner_id") val ownerId: String)

@Serializable
data class NuevoMiembro(
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("user_id") val userId: String,
    val role: String,
)

@Serializable
data class NuevoGasto(
    val descripcion: String,
    val monto: Double,
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("categoria_id") val categoriaId: String?,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NuevoIngreso(
    val descripcion: String,
    val monto: Double,
    val categoria: String,
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NuevaCategoria(
    val nombre: String,
    val icono: String,
    val color: String,
    @SerialName("owner_id") val ownerId: String,
)

@Serializable
data class NuevaInvitacion(
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("invited_email") val invitedEmail: String,
    @SerialName("inviter_id") val inviterId: String,
    val status: String = "pending",
)

@Serializable
data class Profile(val id: String, val email: String)

@Serializable
data class IdRow(val id: String)

// ── Dividir gastos ───────────────────────────────────────────────────────────
@Serializable
data class LiquidacionRow(
    val id: String,
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("de_usuario") val de: String,
    @SerialName("para_usuario") val para: String,
    val monto: Double,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NuevaLiquidacion(
    @SerialName("cartera_id") val carteraId: String,
    @SerialName("de_usuario") val de: String,
    @SerialName("para_usuario") val para: String,
    val monto: Double,
)

@Serializable
data class PagadoPorRow(@SerialName("pagado_por") val pagadoPor: String? = null)
