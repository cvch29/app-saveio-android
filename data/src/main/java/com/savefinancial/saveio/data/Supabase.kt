package com.savefinancial.saveio.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

internal val supabaseJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

/** Lo fija la app al iniciar, antes del primer uso de [supabase]: esquema de deep link de la app. */
object SupabaseConfig {
    var esquema: String = "saveio"
    var antesDeSolicitud: ((metodo: String, ruta: String) -> Pair<Int, String>?)? = null
}

internal fun interceptor(hook: (String, String) -> Pair<Int, String>?) = Interceptor { chain ->
    val request = chain.request()
    val (status, body) = hook(request.method, request.url.encodedPath) ?: return@Interceptor chain.proceed(request)
    respuestaSimulada(request, status, body)
}

internal fun respuestaSimulada(request: Request, status: Int, body: String): Response = Response.Builder()
    .request(request)
    .protocol(Protocol.HTTP_1_1)
    .code(status)
    .message("Chaos SDK")
    .body(body.toResponseBody("application/json".toMediaType()))
    .build()

/** Cliente único de Supabase (equivalente a lib/supabase.ts). */
val supabase: SupabaseClient by lazy {
    createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
    ) {
        defaultSerializer = KotlinXSerializer(supabaseJson)
        SupabaseConfig.antesDeSolicitud?.let { hook -> httpEngine = OkHttp.create { addInterceptor(interceptor(hook)) } }
        install(Auth) {
            // Deep link de retorno del OAuth: <esquema>://login
            scheme = SupabaseConfig.esquema
            host = "login"
        }
        install(Postgrest)
        install(Realtime)
    }
}

fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id
fun currentUserEmail(): String = supabase.auth.currentUserOrNull()?.email.orEmpty()
fun currentUserPlan(): String? = planDe(supabase.auth.currentUserOrNull()?.appMetadata)

internal fun planDe(appMetadata: JsonObject?): String? = (appMetadata?.get("plan") as? JsonPrimitive)?.contentOrNull
