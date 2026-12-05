package com.example.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenSessionHolder @Inject constructor() {
    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token.asStateFlow()

    fun setToken(value: String?) {
        _token.value = value?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun getCurrentToken(): String? = _token.value
}
