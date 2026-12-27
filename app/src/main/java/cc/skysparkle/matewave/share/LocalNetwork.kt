package cc.skysparkle.matewave.share

import java.net.Inet4Address
import java.net.NetworkInterface

object LocalNetwork {
    private val WIFI_PREFIXES = listOf("wlan", "swlan", "ap", "softap", "eth")

    fun wifiInet4(): Inet4Address? = runCatching {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { nif -> nif.isUp && !nif.isLoopback && WIFI_PREFIXES.any { nif.name.startsWith(it) } }
            .flatMap { nif -> nif.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { it.isSiteLocalAddress }
    }.getOrNull()
}
