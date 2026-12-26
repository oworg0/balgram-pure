package com.balgram.pure.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.balgram.pure.i18n.BalgramLocale
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Monitors active network transports (VPN, Wi-Fi, Mobile/Cellular, Ethernet)
 * using ConnectivityManager.NetworkCallback and NetworkCapabilities.
 */
object TgWsProxyNetworkMonitor {
    data class NetworkSnapshot(
        val isOnline: Boolean = false,
        val isVpn: Boolean = false,
        val isWifi: Boolean = false,
        val isMobile: Boolean = false,
        val isEthernet: Boolean = false
    ) {
        fun describe(): String {
            if (!isOnline) return BalgramLocale.tr("Нет сети", "Offline")
            val parts = ArrayList<String>()
            if (isVpn) parts.add("VPN")
            if (isWifi) parts.add("Wi-Fi")
            if (isMobile) parts.add(BalgramLocale.tr("Мобильная", "Mobile"))
            if (isEthernet) parts.add("Ethernet")
            return if (parts.isEmpty()) BalgramLocale.tr("Другая сеть", "Other network") else parts.joinToString(" + ")
        }
    }

    fun interface Listener {
        fun onNetworkChanged(snapshot: NetworkSnapshot)
    }

    @Volatile
    private var connectivityManager: ConnectivityManager? = null

    @Volatile
    private var registered = false

    @Volatile
    private var currentSnapshot = NetworkSnapshot()

    private val listeners = CopyOnWriteArraySet<Listener>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshAndNotify()
        override fun onLost(network: Network) = refreshAndNotify()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refreshAndNotify()
        override fun onUnavailable() = refreshAndNotify()
    }

    @JvmStatic
    fun init(context: Context) {
        if (connectivityManager == null) {
            connectivityManager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }
        currentSnapshot = readCurrentSnapshot()
        if (!registered) {
            registerCallback()
        }
    }

    @JvmStatic
    fun registerCallback() {
        val cm = connectivityManager ?: return
        if (registered) return
        try {
            val request = NetworkRequest.Builder()
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
            registered = true
            currentSnapshot = readCurrentSnapshot()
        } catch (t: Throwable) {
            TgWsProxyLogger.e("NetworkMonitor", "Failed to register NetworkCallback", t)
        }
    }

    @JvmStatic
    fun getSnapshot(): NetworkSnapshot {
        val fresh = readCurrentSnapshot()
        currentSnapshot = fresh
        return fresh
    }

    @JvmStatic
    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    private fun refreshAndNotify() {
        val next = readCurrentSnapshot()
        val prev = currentSnapshot
        currentSnapshot = next
        if (next != prev) {
            TgWsProxyLogger.i("NetworkMonitor", "Network changed: ${prev.describe()} -> ${next.describe()}")
            for (listener in listeners) {
                listener.onNetworkChanged(next)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readCurrentSnapshot(): NetworkSnapshot {
        val cm = connectivityManager ?: return NetworkSnapshot()
        return try {
            var online = false
            var vpn = false
            var wifi = false
            var mobile = false
            var ethernet = false

            val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            if (activeCaps != null) {
                online = activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                vpn = activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                wifi = activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                mobile = activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                ethernet = activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            }

            // Scan all networks so we don't miss an active VPN tunnel alongside Wi-Fi/Mobile.
            val allNetworks = cm.allNetworks
            for (network in allNetworks) {
                val caps = cm.getNetworkCapabilities(network) ?: continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                    vpn = true
                }
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    online = true
                    if (!wifi && !mobile && !ethernet) {
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) wifi = true
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) mobile = true
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) ethernet = true
                    }
                }
            }

            NetworkSnapshot(
                isOnline = online,
                isVpn = vpn,
                isWifi = wifi,
                isMobile = mobile,
                isEthernet = ethernet
            )
        } catch (_: Throwable) {
            NetworkSnapshot()
        }
    }
}
