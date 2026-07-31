package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Manager responsable du stockage local et sécurisé de la clé API Gemini de l'utilisateur
 * (via SharedPreferences) ainsi que de la validation / vérification dynamique de celle-ci.
 */
object ApiKeyManager {

    private const val PREF_NAME = "gemini_api_key_prefs"
    private const val KEY_GEMINI_API = "user_gemini_api_key"

    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val TEST_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Récupère la clé API enregistrée par l'utilisateur.
     * Si aucune clé personnalisée n'est stockée, retourne la clé globale configurée dans BuildConfig (si valide).
     */
    fun getApiKey(context: Context): String {
        val userKey = getPrefs(context).getString(KEY_GEMINI_API, "")?.trim() ?: ""
        if (userKey.isNotBlank()) {
            return userKey
        }
        
        // Clé de secours BuildConfig
        val buildConfigKey = try {
            BuildConfig.GEMINI_API_KEY.trim()
        } catch (e: Exception) {
            ""
        }

        return if (isPlaceholderKey(buildConfigKey)) "" else buildConfigKey
    }

    /**
     * Enregistre la clé API Gemini saisie par l'utilisateur dans les préférences locales.
     */
    fun saveApiKey(context: Context, apiKey: String) {
        getPrefs(context).edit().putString(KEY_GEMINI_API, apiKey.trim()).apply()
    }

    /**
     * Efface la clé API Gemini enregistrée localement.
     */
    fun clearApiKey(context: Context) {
        getPrefs(context).edit().remove(KEY_GEMINI_API).apply()
    }

    /**
     * Vérifie si une clé API valide est disponible (soit saisie par l'utilisateur, soit dans BuildConfig).
     */
    fun hasValidApiKey(context: Context): Boolean {
        val key = getApiKey(context)
        return key.isNotBlank() && !isPlaceholderKey(key)
    }

    /**
     * Indique si l'utilisateur a configuré une clé personnelle spécifique.
     */
    fun hasCustomApiKey(context: Context): Boolean {
        val userKey = getPrefs(context).getString(KEY_GEMINI_API, "")?.trim() ?: ""
        return userKey.isNotBlank() && !isPlaceholderKey(userKey)
    }

    /**
     * Masque la clé API pour l'affichage dans l'IHM (ex: "AIza...A912").
     */
    fun getMaskedApiKey(context: Context): String {
        val key = getApiKey(context)
        if (key.isBlank() || isPlaceholderKey(key)) return "Non configurée"
        if (key.length <= 8) return "••••••••"
        return "${key.take(4)}••••••••${key.takeLast(4)}"
    }

    /**
     * Détermine si une chaîne est un placeholder ou une clé invalide.
     */
    private fun isPlaceholderKey(key: String): Boolean {
        val placeholders = listOf(
            "MY_GEMINI_API_KEY",
            "votre_cle_api_ici",
            "YOUR_API_KEY",
            "YOUR_GEMINI_API_KEY"
        )
        return key.isBlank() || placeholders.any { key.equals(it, ignoreCase = true) }
    }

    /**
     * Effectue une requête réseau réelle de test auprès de l'API Gemini pour valider la clé.
     * @return Pair<Boolean, String> où le premier élément indique le succès et le second contient le message.
     */
    suspend fun testApiKey(apiKeyToTest: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val key = apiKeyToTest.trim()
        if (key.isBlank()) {
            return@withContext Pair(false, "Veuillez saisir une clé API Gemini.")
        }
        if (isPlaceholderKey(key)) {
            return@withContext Pair(false, "La clé saisie est une valeur d'exemple incomplète.")
        }

        val testPayload = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to "Réponds avec 'OK'")
                    )
                )
            )
        )

        try {
            val adapter = moshi.adapter(Map::class.java)
            val jsonBody = adapter.toJson(testPayload)

            val request = Request.Builder()
                .url("$TEST_ENDPOINT?key=$key")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = httpClient.newCall(request).execute()
            val responseText = response.body?.string() ?: ""

            if (response.isSuccessful) {
                Pair(true, "Clé API Gemini validée avec succès ! (Code HTTP 200)")
            } else {
                val errorMsg = parseErrorMessage(responseText)
                Pair(false, "Échec de validation (Code ${response.code}) : $errorMsg")
            }
        } catch (e: Exception) {
            Pair(false, "Erreur de connexion : ${e.localizedMessage ?: "Vérifiez votre réseau."}")
        }
    }

    private fun parseErrorMessage(jsonResponse: String): String {
        return try {
            val adapter = moshi.adapter(Map::class.java)
            val map = adapter.fromJson(jsonResponse) as? Map<*, *>
            val errorMap = map?.get("error") as? Map<*, *>
            errorMap?.get("message") as? String ?: "Clé invalide ou refusée."
        } catch (e: Exception) {
            "Clé API Gemini invalide ou quota dépassé."
        }
    }
}
