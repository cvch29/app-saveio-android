package com.savefinancial.saveio.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class SupabaseTest {
    private val request = Request.Builder().url("https://saveio.supabase.co/auth/v1/token?grant_type=password").post("".toRequestBody()).build()

    @Test fun plan_desde_app_metadata() {
        assertEquals("premium", planDe(JsonObject(mapOf("plan" to JsonPrimitive("premium")))))
        assertNull(planDe(JsonObject(mapOf("plan" to JsonNull))))
        assertNull(planDe(JsonObject(mapOf("plan" to JsonArray(emptyList())))))
        assertNull(planDe(JsonObject(emptyMap())))
        assertNull(planDe(null))
    }

    @Test fun respuesta_simulada_por_el_hook() {
        val respuesta = respuestaSimulada(request, 503, """{"error":"chaos"}""")
        assertEquals(503, respuesta.code)
        assertEquals(Protocol.HTTP_1_1, respuesta.protocol)
        assertEquals("Chaos SDK", respuesta.message)
        assertEquals("""{"error":"chaos"}""", respuesta.body.string())
        assertSame(request, respuesta.request)
    }

    @Test fun interceptor_responde_sin_ir_a_la_red_cuando_el_hook_falla_la_solicitud() {
        val chain = mock(Interceptor.Chain::class.java)
        `when`(chain.request()).thenReturn(request)
        var recibido: Pair<String, String>? = null
        val respuesta = interceptor { metodo, ruta -> recibido = metodo to ruta; 500 to "{}" }.intercept(chain)
        assertEquals("POST" to "/auth/v1/token", recibido)
        assertEquals(500, respuesta.code)
        verify(chain, never()).proceed(request)
    }

    @Test fun interceptor_deja_pasar_la_solicitud_sin_hook_activo() {
        val chain = mock(Interceptor.Chain::class.java)
        val real = respuestaSimulada(request, 200, "[]")
        `when`(chain.request()).thenReturn(request)
        `when`(chain.proceed(request)).thenReturn(real)
        assertSame(real, interceptor { _, _ -> null }.intercept(chain))
    }
}
