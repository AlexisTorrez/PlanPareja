package com.planpareja.app.core.network

import android.content.Context
import com.planpareja.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.googleNativeLogin
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseProvider {

    @Volatile
    private var appContext: Context? = null

    fun inicializar(context: Context) {
        appContext = context.applicationContext
    }

    val estaConfigurado: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    val googleAuthConfigurado: Boolean
        get() = estaConfigurado && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    val clientOrNull: SupabaseClient? by lazy {
        if (!estaConfigurado) {
            null
        } else {
            createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
            ) {
                install(Auth) {
                    appContext?.let { ctx ->
                        sessionManager = EncryptedSessionManager(ctx)
                    }
                }
                install(Postgrest)
                install(Storage)
                install(Realtime)
                install(ComposeAuth) {
                    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
                        googleNativeLogin(serverClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    }
                }
            }
        }
    }
}

