package com.savefinancial.saveio.data

import com.savefinancial.saveio.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

internal val supabaseJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

/** Cliente único de Supabase (equivalente a lib/supabase.ts). */
val supabase: SupabaseClient by lazy {
    createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
    ) {
        defaultSerializer = KotlinXSerializer(supabaseJson)
        install(Auth) {
            // Deep link de retorno del OAuth: saveio://login
            scheme = "saveio"
            host = "login"
        }
        install(Postgrest)
        install(Realtime)
    }
}

fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id
fun currentUserEmail(): String = supabase.auth.currentUserOrNull()?.email.orEmpty()
