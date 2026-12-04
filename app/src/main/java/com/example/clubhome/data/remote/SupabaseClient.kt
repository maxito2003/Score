package com.example.clubhome.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

object SupabaseClientManager {

    private const val SUPABASE_URL = "https://xcvyiggritlkmjnnusqp.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_x9LICk13xzE_jxokzzFwtg_SO-7_Iie"

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY
        ) {
            defaultSerializer = KotlinXSerializer(
                Json {
                    ignoreUnknownKeys = true
                    explicitNulls = false
                    encodeDefaults = false
                }
            )
            install(Postgrest)
            install(Storage)
            install(Auth)
            install(Realtime)
        }
    }
}
