package me.whynbnb.dudu.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AppQuickAction {
    data class OpenHost(val hostId: Long) : AppQuickAction

    data class OpenFiles(val tabId: String?) : AppQuickAction

    data class OpenSshLink(
        val host: String,
        val port: Int,
        val username: String,
    ) : AppQuickAction
}

object AppQuickActionStore {
    private val _pending = MutableStateFlow<AppQuickAction?>(null)
    val pending: StateFlow<AppQuickAction?> = _pending.asStateFlow()

    fun request(action: AppQuickAction) {
        _pending.value = action
    }

    fun consume(action: AppQuickAction) {
        if (_pending.value == action) _pending.value = null
    }
}
