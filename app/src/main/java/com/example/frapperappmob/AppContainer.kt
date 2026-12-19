package com.example.frapperappmob

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.frapperappmob.core.network.createOkHttpClient
import com.example.frapperappmob.core.network.createRetrofit
import com.example.frapperappmob.core.settings.PasswordCipher
import com.example.frapperappmob.core.settings.SettingsRepository
import com.example.frapperappmob.phrases.data.PhraseApi
import com.example.frapperappmob.phrases.data.PhraseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/** Manual DI: one instance per process, created by [App]. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob())

    val settingsRepository = SettingsRepository(
        dataStore = PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("settings")
        },
        cipher = PasswordCipher(),
        scope = appScope,
    )

    private val okHttpClient = createOkHttpClient { settingsRepository.settings.value?.connection }

    val phraseRepository = PhraseRepository(createRetrofit(okHttpClient).create(PhraseApi::class.java))
}
