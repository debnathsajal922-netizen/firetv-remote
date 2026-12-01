package com.firetv.btremote.hid

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    HID_UNSUPPORTED,
    BLUETOOTH_OFF,
    PERMISSION_NEEDED
}

data class RemoteUiState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectedDeviceName: String = "",
    val savedTvName: String = "",
    val savedTvAddress: String = "",
    val autoConnectEnabled: Boolean = true,
    val hidRegistered: Boolean = false
)

object HidStateHolder {
    private val _state = MutableStateFlow(RemoteUiState())
    val state: StateFlow<RemoteUiState> = _state.asStateFlow()

    fun update(transform: (RemoteUiState) -> RemoteUiState) {
        _state.value = transform(_state.value)
    }
}
