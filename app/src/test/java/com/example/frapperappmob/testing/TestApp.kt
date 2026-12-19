package com.example.frapperappmob.testing

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.frapperappmob.core.network.createRetrofit
import com.example.frapperappmob.core.settings.PasswordCipher
import com.example.frapperappmob.core.settings.SettingsRepository
import com.example.frapperappmob.phrases.data.PhraseApi
import com.example.frapperappmob.phrases.data.PhraseRepository
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** Keystore is Android-only; tests keep the password as is. */
private class PlainCipher : PasswordCipher() {
    override fun encrypt(plain: String) = plain
    override fun decrypt(encoded: String) = encoded
}

/** Real repositories over a temp DataStore and a fake server: [respond] answers every request. */
class TestApp(respond: (Request) -> Pair<Int, String>) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dir: File = Files.createTempDirectory("frapper").toFile()

    val settings = SettingsRepository(
        PreferenceDataStoreFactory.create(scope = scope) { File(dir, "settings.preferences_pb") },
        PlainCipher(),
        scope,
    )

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val (code, body) = respond(chain.request())
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("fake")
                .body(body.toResponseBody())
                .build()
        }
        .build()

    val phrases = PhraseRepository(createRetrofit(client).create(PhraseApi::class.java))

    fun close() {
        scope.cancel()
        dir.deleteRecursively()
    }
}

/** Waits in real time: the work runs on OkHttp and DataStore threads, not on the test clock. */
suspend fun <T> waitFor(block: suspend () -> T): T =
    withContext(Dispatchers.Default.limitedParallelism(1)) { withTimeout(5_000) { block() } }
