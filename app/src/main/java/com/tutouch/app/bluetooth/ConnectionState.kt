package com.tutouch.app.bluetooth

data class BondedHost(
    val address: String,
    val name: String,
)

sealed interface ConnectionState {
    data object Initializing : ConnectionState

    data class Unsupported(val reason: String) : ConnectionState

    data object Disconnected : ConnectionState

    data class Connecting(val host: BondedHost) : ConnectionState

    data class Connected(val host: BondedHost) : ConnectionState

    data class Error(
        val message: String,
        val lastHost: BondedHost? = null,
    ) : ConnectionState
}
