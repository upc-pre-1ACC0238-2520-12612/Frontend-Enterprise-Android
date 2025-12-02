package com.stayclean.shared.di

import android.content.Context
import com.stayclean.infrastructure.repository.UserRepositoryImpl
import com.stayclean.application.usecase.GetUserUseCase

/**
 * Wiring simple para usar en la capa de presentación dentro de `app`.
 * Ahora requiere inicialización con `init(context)` para proporcionar acceso a SharedPreferences.
 */
object ServiceLocator {
    private var initialized = false

    // serán inicializados en init
    lateinit var userRepository: UserRepositoryImpl
        private set
    lateinit var getUserUseCase: GetUserUseCase
        private set

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences("stayclean_users_prefs", Context.MODE_PRIVATE)
        userRepository = UserRepositoryImpl(prefs)
        getUserUseCase = GetUserUseCase(userRepository)
        initialized = true
    }
}
