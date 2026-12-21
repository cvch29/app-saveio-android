package com.savefinancial.saveio

import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.CarteraNombre
import com.savefinancial.saveio.data.Consultas
import com.savefinancial.saveio.data.Invitacion
import com.savefinancial.saveio.data.NuevaLiquidacion
import com.savefinancial.saveio.data.NuevoGasto
import com.savefinancial.saveio.data.NuevoIngreso
import com.savefinancial.saveio.data.supabaseJson
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RepoTest {
    private data class Peticion(val metodo: HttpMethod, val tabla: String, val query: Parameters, val cuerpo: String) {
        fun json(): JsonObject = supabaseJson.parseToJsonElement(cuerpo).let { it as? JsonObject ?: it.jsonArray.single().jsonObject }
    }

    private val peticiones = mutableListOf<Peticion>()

    private fun repo(responder: (Peticion) -> Pair<HttpStatusCode, String>): Consultas {
        val cliente = createSupabaseClient("https://pruebas.supabase.co", "clave") {
            defaultSerializer = KotlinXSerializer(supabaseJson)
            httpEngine = MockEngine { req ->
                val cuerpo = (req.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
                val p = Peticion(req.method, req.url.encodedPath.substringAfterLast('/'), req.url.parameters, cuerpo)
                peticiones += p
                val (estado, json) = responder(p)
                respond(json, estado, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            }
            install(Postgrest)
        }
        return Consultas { cliente }
    }

    private fun ok(json: String) = repo { HttpStatusCode.OK to json }
    private fun error() = HttpStatusCode.BadRequest to """{"message":"falla","code":"42703"}"""
    private fun texto(v: String): JsonElement = JsonPrimitive(v)

    @Test fun gastos_filtra_por_cartera_y_ordena() = runBlocking {
        val r = ok("""[{"id":"g1","cartera_id":"c1","descripcion":"Taxi","monto":12.5,"categoria_id":null,"created_at":"2026-11-20T10:00:00+00:00","pagado_por":"ana","extra":1}]""")
        val g = r.gastos("c1").single()
        assertEquals(12.5, g.monto, 0.0)
        assertEquals("ana", g.pagadoPor)
        r.gastos("c1", ascending = true)
        assertEquals("gastos", peticiones[0].tabla)
        assertEquals("eq.c1", peticiones[0].query["cartera_id"])
        assertTrue(peticiones[0].query["order"]!!.startsWith("created_at.desc"))
        assertTrue(peticiones[1].query["order"]!!.startsWith("created_at.asc"))
    }

    @Test fun ingresos_usa_valores_por_defecto_si_faltan_campos() = runBlocking {
        val i = ok("""[{"id":"i1","cartera_id":"c1","descripcion":null}]""").ingresos("c1").single()
        assertEquals("", i.descripcion)
        assertEquals(0.0, i.monto, 0.0)
        assertEquals("otro", i.categoria)
    }

    @Test fun movimientos_de_varias_carteras() = runBlocking {
        val r = ok("""[{"id":"x","cartera_id":"c2","monto":3}]""")
        assertEquals("c2", r.gastosMontos(listOf("c1", "c2")).single().carteraId)
        assertEquals("c2", r.ingresosDe(listOf("c1", "c2")).single().carteraId)
        assertEquals(listOf("gastos", "ingresos"), peticiones.map { it.tabla })
        assertTrue(peticiones.all { it.query["cartera_id"] == "in.(c1,c2)" })
    }

    @Test fun crear_cartera_registra_al_dueno() = runBlocking {
        val c = ok("""[{"id":"c9","nombre":"Casa","owner_id":"ana"}]""").createCartera("Casa", "ana")
        assertEquals("c9", c.id)
        assertTrue(c.isOwner)
        assertEquals(listOf("carteras", "cartera_miembros"), peticiones.map { it.tabla })
        assertEquals(texto("owner"), peticiones[1].json()["role"])
        assertEquals("cartera_id,user_id", peticiones[1].query["on_conflict"])
    }

    @Test fun crear_cartera_no_falla_si_no_se_registra_el_miembro() = runBlocking {
        val r = repo { if (it.tabla == "carteras") HttpStatusCode.OK to """[{"id":"c9","nombre":"Casa","owner_id":"ana"}]""" else error() }
        assertEquals("c9", r.createCartera("Casa", "ana").id)
    }

    @Test fun modificar_o_borrar_sin_permiso_avisa_al_usuario() {
        val r = ok("[]")
        assertThrows(Consultas.SinPermisoException::class.java) { runBlocking { r.deleteById("gastos", "g1") } }
        assertThrows(Consultas.SinPermisoException::class.java) { runBlocking { r.updateMovimiento("gastos", "g1", "Taxi", 1.0, null) } }
        assertThrows(Consultas.SinPermisoException::class.java) { runBlocking { r.renameCartera("c1", "Casa") } }
    }

    @Test fun modificar_y_borrar_con_permiso() = runBlocking {
        val r = ok("""[{"id":"g1"}]""")
        r.deleteById("gastos", "g1")
        r.updateMovimiento("gastos", "g1", "Taxi", 9.5, null)
        r.updateMovimiento("ingresos", "g1", "Sueldo", 100.0, "2026-11-20T10:00:00Z")
        r.renameCartera("c1", "Casa")
        assertEquals(listOf(HttpMethod.Delete, HttpMethod.Patch, HttpMethod.Patch, HttpMethod.Patch), peticiones.map { it.metodo })
        assertEquals("eq.g1", peticiones[0].query["id"])
        assertFalse("created_at" in peticiones[1].json())
        assertEquals(texto("2026-11-20T10:00:00Z"), peticiones[2].json()["created_at"])
        assertEquals(texto("Casa"), peticiones[3].json()["nombre"])
    }

    @Test fun salir_de_cartera_borra_solo_al_usuario() = runBlocking {
        ok("[]").leaveCartera("c1", "luis")
        val p = peticiones.single()
        assertEquals(HttpMethod.Delete, p.metodo)
        assertEquals("eq.c1", p.query["cartera_id"])
        assertEquals("eq.luis", p.query["user_id"])
    }

    @Test fun aceptar_invitacion_agrega_al_miembro() = runBlocking {
        ok("[]").respondInvitation(Invitacion("i1", "c1", "luis@correo.test"), "luis", accept = true)
        assertEquals(listOf("invitaciones", "cartera_miembros"), peticiones.map { it.tabla })
        assertEquals(texto("accepted"), peticiones[0].json()["status"])
        assertEquals(texto("member"), peticiones[1].json()["role"])
    }

    @Test fun rechazar_invitacion_no_agrega_al_miembro() = runBlocking {
        ok("[]").respondInvitation(Invitacion("i1", "c1", "luis@correo.test"), "luis", accept = false)
        assertEquals(texto("rejected"), peticiones.single().json()["status"])
    }

    @Test fun emails_sin_ids_no_consulta_y_con_error_devuelve_vacio() = runBlocking {
        assertTrue(ok("[]").emails(emptyList()).isEmpty())
        assertTrue(peticiones.isEmpty())
        assertEquals(mapOf("ana" to "ana@correo.test"), ok("""[{"id":"ana","email":"ana@correo.test"}]""").emails(listOf("ana")))
        assertTrue(repo { error() }.emails(listOf("ana")).isEmpty())
    }

    @Test fun insertar_movimientos_y_liquidacion() = runBlocking {
        val r = repo { HttpStatusCode.Created to "" }
        r.insertGasto(NuevoGasto("Taxi (Transporte)", 12.0, "c1", null))
        r.insertIngreso(NuevoIngreso("Sueldo", 1500.0, "sueldo", "c1", "2026-11-20T10:00:00Z"))
        r.insertLiquidacion(NuevaLiquidacion("c1", "luis", "ana", 10.0))
        assertEquals(listOf("gastos", "ingresos", "liquidaciones"), peticiones.map { it.tabla })
        assertFalse("categoria_id" in peticiones[0].json())
        assertEquals(texto("sueldo"), peticiones[1].json()["categoria"])
        assertEquals(texto("luis"), peticiones[2].json()["de_usuario"])
    }

    @Test fun categorias_y_liquidaciones() = runBlocking {
        val cat = ok("""[{"id":"k1","nombre":"Mascota","owner_id":"ana"}]""").categorias("ana").single()
        assertEquals("receipt-outline", cat.icono)
        assertEquals("eq.ana", peticiones.last().query["owner_id"])
        val l = ok("""[{"id":"l1","cartera_id":"c1","de_usuario":"luis","para_usuario":"ana","monto":10}]""").liquidaciones("c1").single()
        assertEquals("luis" to "ana", l.de to l.para)
    }

    @Test fun dividir_gastos_disponible_solo_si_existe_la_columna() = runBlocking {
        assertTrue(ok("""[{"pagado_por":null}]""").splitDisponible())
        assertFalse(repo { error() }.splitDisponible())
    }

    @Test fun miembros_incluye_al_dueno_sin_duplicar() = runBlocking {
        val r = ok("""[{"id":"1","user_id":"ana","role":"owner"},{"id":"2","user_id":"luis"}]""")
        assertEquals(listOf("ana", "luis"), r.miembros(Cartera("c1", "Casa", "ana")))
    }

    @Test fun invitacion_sin_cartera_visible_usa_nombre_generico() {
        assertEquals("Cartera", Invitacion("i1", "c1", "a@b.test").carteraNombre)
        assertEquals("Casa", Invitacion("i1", "c1", "a@b.test", carteras = CarteraNombre("Casa")).carteraNombre)
    }
}
