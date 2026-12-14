package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ConnectivityStatus {
    ONLINE,
    OFFLINE
}

class ConnectivityObserver(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _status = MutableStateFlow(checkCurrentConnectivity())
    val status: StateFlow<ConnectivityStatus> = _status.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _status.value = checkCurrentConnectivity()
        }

        override fun onLost(network: Network) {
            _status.value = checkCurrentConnectivity()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            val hasInternet =
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            _status.value = if (hasInternet) ConnectivityStatus.ONLINE else ConnectivityStatus.OFFLINE
        }
    }

    init {
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, networkCallback)
        } catch (_: Exception) {
            _status.value = checkCurrentConnectivity()
        }
    }

    fun isOnline(): Boolean = checkCurrentConnectivity() == ConnectivityStatus.ONLINE

    private fun checkCurrentConnectivity(): ConnectivityStatus {
        return try {
            val network = connectivityManager.activeNetwork ?: return ConnectivityStatus.OFFLINE
            val capabilities = connectivityManager.getNetworkCapabilities(network)
                ?: return ConnectivityStatus.OFFLINE
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                ConnectivityStatus.ONLINE
            } else {
                ConnectivityStatus.OFFLINE
            }
        } catch (_: Exception) {
            ConnectivityStatus.OFFLINE
        }
    }

    fun unregister() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }
}
