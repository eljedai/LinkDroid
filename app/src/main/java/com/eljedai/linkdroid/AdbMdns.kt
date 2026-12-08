package com.eljedai.linkdroid

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class AdbEndpoint(
    val name: String,
    val host: String,
    val port: Int,
    val pairing: Boolean = false,
)

data class MdnsState(
    val status: String = "STARTING",
    val endpoints: List<AdbEndpoint> = emptyList(),
) {
    val connect: List<AdbEndpoint> get() = endpoints.filter { !it.pairing }
    val pair: List<AdbEndpoint> get() = endpoints.filter { it.pairing }
}

/**
 * Minimal mDNS discovery for ADB's wireless-debugging services, using Android's NsdManager.
 * Kadb handles the protocol; this only finds `_adb-tls-connect` and `_adb-tls-pairing`.
 */
class AdbMdns(context: Context) : AutoCloseable {

    private val nsd = context.applicationContext.getSystemService(NsdManager::class.java)
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
    private val found = ConcurrentHashMap<String, AdbEndpoint>()
    private val listeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val _state = MutableStateFlow(MdnsState())
    val state: StateFlow<MdnsState> = _state.asStateFlow()
    private var multicastLock: WifiManager.MulticastLock? = null

    @Volatile
    private var closed = false

    fun start() {
        if (closed || listeners.isNotEmpty()) return
        runCatching {
            multicastLock = wifi?.createMulticastLock("linkdroid-mdns")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        val types = listOf(
            "_adb-tls-connect._tcp",
            "_adb-tls-pairing._tcp",
            "_adb._tcp",
        )
        types.forEach { type ->
            val listener = discoveryListener(type)
            listeners += listener
            runCatching {
                nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
            }.onFailure {
                publish("FAILED")
            }
        }
        publish("STARTED")
    }

    private fun discoveryListener(type: String): NsdManager.DiscoveryListener =
        object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) = publish("STARTED")

            override fun onServiceFound(info: NsdServiceInfo) {
                if (closed) return
                @Suppress("DEPRECATION")
                nsd.resolveService(
                    info,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit

                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val host = serviceInfo.host?.hostAddress ?: return
                            val port = serviceInfo.port
                            if (port <= 0) return
                            val serviceType = serviceInfo.serviceType.orEmpty().trimEnd('.')
                            val pairing = serviceType.contains("pairing") || type.contains("pairing")
                            val endpoint = AdbEndpoint(
                                name = serviceInfo.serviceName.orEmpty(),
                                host = host,
                                port = port,
                                pairing = pairing,
                            )
                            found[key(serviceInfo)] = endpoint
                            publish("STARTED")
                        }
                    },
                )
            }

            override fun onServiceLost(info: NsdServiceInfo) {
                found.remove(key(info))
                publish(_state.value.status)
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                publish("FAILED")
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }

    private fun key(info: NsdServiceInfo): String =
        "${info.serviceType.orEmpty().trimEnd('.')}|${info.serviceName.orEmpty()}"

    private fun publish(status: String) {
        _state.value = MdnsState(status = status, endpoints = found.values.toList())
    }

    fun restart() {
        close()
        closed = false
        start()
    }

    override fun close() {
        closed = true
        listeners.forEach { listener -> runCatching { nsd.stopServiceDiscovery(listener) } }
        listeners.clear()
        found.clear()
        runCatching { multicastLock?.release() }
        multicastLock = null
        _state.value = MdnsState(status = "STOPPED")
    }
}
