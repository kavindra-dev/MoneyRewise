package com.developer.yunay.moneyrewise.data.remote

import com.developer.yunay.moneyrewise.R
import java.util.Locale
import android.content.Context
import android.content.SharedPreferences
import com.developer.yunay.moneyrewise.BuildConfig
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Keeps the sign-in token between app launches. */
class TokenStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("moneyrewise_auth", Context.MODE_PRIVATE)
    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) = prefs.edit().apply { if (value == null) remove(KEY_TOKEN) else putString(KEY_TOKEN, value) }.apply()

    private companion object { const val KEY_TOKEN = "token" }
}

/** A failed API call, with a message ready to show the user. */
class ApiException(message: String, val status: Int = 0) : Exception(message)

/**
 * Builds the Retrofit client once, in [com.developer.yunay.moneyrewise.MoneyRewiseApp].
 * Adds "Authorization: Bearer <token>" to every request and reports when the server rejects the token.
 */
object ApiClient {
    private val gson = Gson()
    private var tokenStore: TokenStore? = null
    private var service: ApiService? = null
    private var appContext: Context? = null

    private fun text(id: Int, vararg args: Any): String = appContext?.getString(id, *args) ?: ""

    /** Emits when the server answers 401 (token expired or revoked) so the app can return to sign-in. */
    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    val api: ApiService
        get() = service ?: error("ApiClient.init(context) was not called — check MoneyRewiseApp in AndroidManifest.xml")

    var token: String?
        get() = tokenStore?.token
        set(value) { tokenStore?.token = value }

    val isSignedIn: Boolean get() = !token.isNullOrBlank()

    fun init(context: Context) {
        if (service != null) return
        tokenStore = TokenStore(context.applicationContext)
        appContext = context.applicationContext

        val auth = Interceptor { chain ->
            val req = chain.request().newBuilder().header("Accept", "application/json")
                .header("Accept-Language", Locale.getDefault().toLanguageTag())
            token?.let { req.header("Authorization", "Bearer $it") }
            val res = chain.proceed(req.build())
            if (res.code == 401 && token != null) {
                token = null
                _sessionExpired.tryEmit(Unit)
            }
            res
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(auth)
            .apply {
                if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
            }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        service = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }

    /**
     * Runs an API call and returns its `data`, or throws [ApiException] with a readable message:
     * the first field error from the server ("mobile must be 6-15 digits"), its message, or a
     * connection problem.
     */
    suspend fun <T> call(block: suspend ApiService.() -> ApiEnvelope<T>): T {
        val envelope = try {
            api.block()
        } catch (e: HttpException) {
            val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            val parsed = runCatching { gson.fromJson(body, ApiEnvelope::class.java) }.getOrNull()
            throw ApiException(parsed?.readableError() ?: text(R.string.error_server, e.code()), e.code())
        } catch (e: IOException) {
            throw ApiException(text(R.string.error_network))
        }
        if (!envelope.success) throw ApiException(envelope.readableError() ?: text(R.string.error_generic))
        @Suppress("UNCHECKED_CAST")
        return envelope.data as T
    }

    private fun ApiEnvelope<*>.readableError(): String? {
        val firstFieldError = errors?.values?.firstNotNullOfOrNull { v ->
            when (v) {
                is List<*> -> v.firstOrNull()?.toString()
                null -> null
                else -> v.toString()
            }
        }
        // "Validation failed" alone isn't helpful; prefer the field's own message.
        return if (firstFieldError != null && (message == null || message == "Validation failed")) firstFieldError else message
    }
}
