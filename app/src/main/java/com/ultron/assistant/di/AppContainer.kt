package com.ultron.assistant.di

import android.content.Context
import com.ultron.assistant.data.repository.PreferencesRepository
import com.ultron.assistant.data.repository.UltronRepository

interface AppContainer {
    val preferencesRepository: PreferencesRepository
    val ultronRepository: UltronRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {

    override val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(context)
    }

    override val ultronRepository: UltronRepository by lazy {
        UltronRepository(
            context = context,
            preferences = preferencesRepository
        )
    }
}
