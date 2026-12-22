package com.savefinancial.saveio.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order

/** Consultas compartidas entre pantallas. */
object Repo : Consultas({ supabase })

open class Consultas(private val cliente: () -> SupabaseClient) {
    private val db get() = cliente()

    private fun order(asc: Boolean) = if (asc) Order.ASCENDING else Order.DESCENDING

    suspend fun gastos(carteraId: String, ascending: Boolean = false): List<Gasto> =
        db.from("gastos").select {
            filter { eq("cartera_id", carteraId) }
            order("created_at", order(ascending))
        }.decodeList()

    suspend fun ingresos(carteraId: String, ascending: Boolean = false): List<Ingreso> =
        db.from("ingresos").select {
            filter { eq("cartera_id", carteraId) }
            order("created_at", order(ascending))
        }.decodeList()

    suspend fun gastosMontos(carteraIds: List<String>): List<Gasto> =
        db.from("gastos").select { filter { isIn("cartera_id", carteraIds) } }.decodeList()

    suspend fun ingresosDe(carteraIds: List<String>): List<Ingreso> =
        db.from("ingresos").select { filter { isIn("cartera_id", carteraIds) } }.decodeList()

    suspend fun createCartera(nombre: String, ownerId: String): Cartera {
        val c = db.from("carteras").insert(NuevaCartera(nombre, ownerId)) { select() }.decodeSingle<Cartera>()
        runCatching {
            db.from("cartera_miembros").upsert(NuevoMiembro(c.id, ownerId, "owner")) {
                onConflict = "cartera_id,user_id"
                ignoreDuplicates = true
            }
        }
        return c.copy(myRole = "owner")
    }

    /**
     * Las políticas RLS no devuelven error cuando bloquean un UPDATE/DELETE: simplemente
     * no afectan filas. Se pide la fila de vuelta para detectarlo y avisar al usuario.
     */
    class SinPermisoException : Exception("No tienes permiso para modificar este registro.")

    suspend fun deleteById(table: String, id: String) {
        val rows = db.from(table).delete {
            filter { eq("id", id) }
            select(Columns.list("id"))
        }.decodeList<IdRow>()
        if (rows.isEmpty()) throw SinPermisoException()
    }

    suspend fun updateMovimiento(table: String, id: String, descripcion: String, monto: Double, createdAt: String?) {
        val rows = db.from(table).update({
            set("descripcion", descripcion)
            set("monto", monto)
            if (createdAt != null) set("created_at", createdAt)
        }) {
            filter { eq("id", id) }
            select(Columns.list("id"))
        }.decodeList<IdRow>()
        if (rows.isEmpty()) throw SinPermisoException()
    }

    suspend fun renameCartera(id: String, nombre: String) {
        val rows = db.from("carteras").update({ set("nombre", nombre) }) {
            filter { eq("id", id) }
            select(Columns.list("id"))
        }.decodeList<IdRow>()
        if (rows.isEmpty()) throw SinPermisoException()
    }

    /** El miembro sale de una cartera compartida. */
    suspend fun leaveCartera(carteraId: String, userId: String) {
        db.from("cartera_miembros").delete { filter { eq("cartera_id", carteraId); eq("user_id", userId) } }
    }

    /**
     * Aceptar invitación: marca la invitación y agrega al usuario como miembro.
     * (En la app original solo se marcaba "accepted", por lo que el invitado nunca obtenía acceso.)
     */
    suspend fun respondInvitation(inv: Invitacion, userId: String, accept: Boolean) {
        db.from("invitaciones").update({
            set("status", if (accept) "accepted" else "rejected")
            set("invited_user_id", userId)
        }) { filter { eq("id", inv.id) } }
        if (accept) {
            // Si existe el trigger de SUPABASE_FIXES.sql la fila ya estará creada; se ignora el duplicado.
            runCatching {
                db.from("cartera_miembros").upsert(NuevoMiembro(inv.carteraId, userId, "member")) {
                    onConflict = "cartera_id,user_id"
                    ignoreDuplicates = true
                }
            }
        }
    }

    /** Emails reales de usuarios (tabla profiles, legible por usuarios autenticados). */
    suspend fun emails(userIds: List<String>): Map<String, String> =
        if (userIds.isEmpty()) emptyMap()
        else runCatching {
            db.from("profiles").select(Columns.list("id", "email")) { filter { isIn("id", userIds) } }
                .decodeList<Profile>().associate { it.id to it.email }
        }.getOrDefault(emptyMap())

    suspend fun insertGasto(g: NuevoGasto) { db.from("gastos").insert(g) }
    suspend fun insertIngreso(i: NuevoIngreso) { db.from("ingresos").insert(i) }

    suspend fun categorias(ownerId: String): List<Categoria> =
        db.from("categorias").select {
            filter { eq("owner_id", ownerId) }
            order("created_at", Order.ASCENDING)
        }.decodeList()

    // ── Dividir gastos ──────────────────────────────────────────────────────
    /** true si la base de datos ya tiene la columna gastos.pagado_por (DIVIDIR_GASTOS_MIGRATION.sql). */
    suspend fun splitDisponible(): Boolean = runCatching {
        db.from("gastos").select(Columns.list("pagado_por")) { limit(1) }.decodeList<PagadoPorRow>()
    }.isSuccess

    /** Miembros de la cartera (el dueño siempre incluido). */
    suspend fun miembros(cartera: Cartera): List<String> {
        val ids = db.from("cartera_miembros").select(Columns.list("id", "user_id", "role")) {
            filter { eq("cartera_id", cartera.id) }
        }.decodeList<MiembroRow>().map { it.userId }
        return (listOf(cartera.ownerId) + ids).distinct()
    }

    suspend fun liquidaciones(carteraId: String): List<LiquidacionRow> =
        db.from("liquidaciones").select {
            filter { eq("cartera_id", carteraId) }
            order("created_at", Order.DESCENDING)
        }.decodeList()

    suspend fun insertLiquidacion(l: NuevaLiquidacion) { db.from("liquidaciones").insert(l) }
}
