package com.example.mcpe

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Base64
import com.example.data.local.ServerEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

data class DiscoveredLanServer(
    val serviceName: String,
    val serverName: String,
    val hostName: String,
    val hostIp: String,
    val port: Int,
    val mcpeVersion: String,
    val worldName: String,
    val jsModNames: String
)

data class ServerPingResult(
    val reachable: Boolean,
    val latencyMs: Long = 0L,
    val motd: String = "",
    val playersOnline: String = ""
)

object ServerInviteCodec {
    private const val PREFIX = "BBSRV1:"

    fun encode(server: ServerEntity): String {
        val json = JSONObject().apply {
            put("name", server.name)
            put("hostName", server.hostName)
            put("hostIp", server.hostIp)
            put("port", server.port)
            put("mcpeVersion", server.mcpeVersion)
            put("worldName", server.worldName)
            put("jsModNames", server.jsModNames)
            put("jsBundleCode", server.jsBundleCode)
        }
        val bytes = json.toString().toByteArray(StandardCharsets.UTF_8)
        return PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decode(rawInput: String): ServerEntity? {
        val trimmed = rawInput.trim()
        return runCatching {
            val payload = if (trimmed.startsWith(PREFIX)) {
                val b64 = trimmed.removePrefix(PREFIX).trim()
                String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8)
            } else if (trimmed.startsWith("{")) {
                trimmed
            } else {
                return null
            }
            val json = JSONObject(payload)
            val name = json.optString("name").ifBlank { "Shared Server" }
            val hostIp = json.optString("hostIp").ifBlank { return null }
            val port = json.optInt("port", 19132).coerceIn(1, 65535)
            val version = json.optString("mcpeVersion").let {
                if (it == "0.15.10") "0.15.10" else "0.14.3"
            }
            ServerEntity(
                name = name,
                hostName = json.optString("hostName").ifBlank { "Friend" },
                hostIp = hostIp,
                port = port,
                mcpeVersion = version,
                worldName = json.optString("worldName").ifBlank { "Shared World" },
                jsModNames = json.optString("jsModNames"),
                jsBundleCode = json.optString("jsBundleCode"),
                isHosting = false
            )
        }.getOrNull()
    }
}

class LanServerManager(context: Context) {

    companion object {
        private const val SERVICE_TYPE = "_blockbox._tcp."
    }

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val _lanServers = MutableStateFlow<List<DiscoveredLanServer>>(emptyList())
    val lanServers: StateFlow<List<DiscoveredLanServer>> = _lanServers.asStateFlow()

    private var activeRegListener: NsdManager.RegistrationListener? = null
    private var activeDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var registeredServiceName: String? = null

    fun getLocalIpAddress(): String {
        return runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList()
                ?.flatMap { it.inetAddresses.toList() }
                ?.firstOrNull { addr ->
                    !addr.isLoopbackAddress && addr is Inet4Address && !addr.isLinkLocalAddress
                }
                ?.hostAddress ?: "192.168.1.10"
        }.getOrDefault("192.168.1.10")
    }

    suspend fun detectPublicIp(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://api.ipify.org").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    conn.inputStream.bufferedReader().use { it.readText().trim() }
                        .takeIf { it.isNotBlank() && it.length <= 45 }
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun pingMcpeServer(hostIp: String, port: Int): ServerPingResult = withContext(Dispatchers.IO) {
        runCatching {
            val magic = byteArrayOf(
                0x00, 0xFF.toByte(), 0xFF.toByte(), 0x00,
                0xFE.toByte(), 0xFE.toByte(), 0xFE.toByte(), 0xFE.toByte(),
                0xFD.toByte(), 0xFD.toByte(), 0xFD.toByte(), 0xFD.toByte(),
                0x12, 0x34, 0x56, 0x78
            )
            // RakNet ID_UNCONNECTED_PING (0x01) + 8-byte timestamp + 16-byte magic + 8-byte clientGUID
            val req = ByteBuffer.allocate(33).apply {
                put(0x01.toByte())
                putLong(System.currentTimeMillis())
                put(magic)
                putLong(0x1337BEEFCAFE0143L)
            }.array()

            val startNs = System.nanoTime()
            DatagramSocket().use { socket ->
                socket.soTimeout = 2000
                val address = InetAddress.getByName(hostIp)
                socket.send(DatagramPacket(req, req.size, address, port))

                val buf = ByteArray(1024)
                val resp = DatagramPacket(buf, buf.size)
                socket.receive(resp)
                val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

                if (resp.length > 35 && buf[0] == 0x1C.toByte()) {
                    val strLen = ((buf[33].toInt() and 0xFF) shl 8) or (buf[34].toInt() and 0xFF)
                    val text = if (35 + strLen <= resp.length) {
                        String(buf, 35, strLen, StandardCharsets.UTF_8)
                    } else ""
                    val parts = text.split(";")
                    val motd = parts.getOrNull(1).orEmpty()
                    val online = parts.getOrNull(4).orEmpty()
                    val max = parts.getOrNull(5).orEmpty()
                    val players = if (online.isNotBlank() && max.isNotBlank()) "$online/$max" else ""
                    ServerPingResult(
                        reachable = true,
                        latencyMs = latencyMs,
                        motd = motd,
                        playersOnline = players
                    )
                } else {
                    ServerPingResult(reachable = true, latencyMs = latencyMs)
                }
            }
        }.getOrElse {
            ServerPingResult(reachable = false)
        }
    }

    fun startDiscovery() {
        val manager = nsdManager ?: return
        if (activeDiscoveryListener != null) return

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_blockbox._tcp")) return
                if (serviceInfo.serviceName == registeredServiceName) return
                resolveLanService(serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _lanServers.update { list ->
                    list.filterNot { it.serviceName == serviceInfo.serviceName }
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {}

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
                activeDiscoveryListener = null
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                activeDiscoveryListener = null
            }
        }
        activeDiscoveryListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            activeDiscoveryListener = null
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveLanService(serviceInfo: NsdServiceInfo) {
        val manager = nsdManager ?: return
        runCatching {
            manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}

                override fun onServiceResolved(resolved: NsdServiceInfo) {
                    val attrs = resolved.attributes
                    fun attr(key: String): String =
                        attrs[key]?.let { String(it, StandardCharsets.UTF_8) }.orEmpty()

                    val hostIp = attr("ip").ifBlank { resolved.host?.hostAddress.orEmpty() }
                    if (hostIp.isBlank()) return
                    val entry = DiscoveredLanServer(
                        serviceName = resolved.serviceName,
                        serverName = attr("name").ifBlank { resolved.serviceName },
                        hostName = attr("host").ifBlank { "LAN Host" },
                        hostIp = hostIp,
                        port = attr("port").toIntOrNull() ?: resolved.port,
                        mcpeVersion = attr("ver").ifBlank { "0.14.3" },
                        worldName = attr("world").ifBlank { "MCPE World" },
                        jsModNames = attr("mods")
                    )
                    _lanServers.update { list ->
                        (list.filterNot { it.serviceName == entry.serviceName } + entry)
                    }
                }
            })
        }
    }

    fun broadcastServer(server: ServerEntity) {
        stopBroadcast()
        val manager = nsdManager ?: return
        val safeName = "BB_${server.name.take(20).replace(Regex("[^A-Za-z0-9_-]"), "_")}"
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = safeName
            serviceType = SERVICE_TYPE
            port = server.port.coerceIn(1024, 65535)
            setAttribute("name", server.name.take(40))
            setAttribute("host", server.hostName.take(24))
            setAttribute("ip", server.hostIp.take(45))
            setAttribute("port", server.port.toString())
            setAttribute("ver", server.mcpeVersion)
            setAttribute("world", server.worldName.take(40))
            setAttribute("mods", server.jsModNames.take(80))
        }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {
                registeredServiceName = nsdServiceInfo.serviceName
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                registeredServiceName = null
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        activeRegListener = listener
        runCatching {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            activeRegListener = null
        }
    }

    fun stopBroadcast() {
        val manager = nsdManager ?: return
        val listener = activeRegListener ?: return
        runCatching { manager.unregisterService(listener) }
        activeRegListener = null
        registeredServiceName = null
    }

    fun destroy() {
        stopBroadcast()
        val manager = nsdManager ?: return
        activeDiscoveryListener?.let { listener ->
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        activeDiscoveryListener = null
    }
}
