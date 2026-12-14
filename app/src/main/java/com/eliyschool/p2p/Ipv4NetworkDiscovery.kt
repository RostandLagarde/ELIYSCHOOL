package com.eliyschool.p2p

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.nio.ByteBuffer
import java.security.SecureRandom

data class LocalIpv4Info(
    val address: String,
    val interfaceLabel: String,
    val isCellular: Boolean
)

data class StunDiscoveryResult(
    val publicIp: String?,
    val mappedPort: Int?,
    val note: String
)

object Ipv4NetworkDiscovery {

    fun getLocalIpv4Addresses(): List<LocalIpv4Info> {
        val results = mutableListOf<LocalIpv4Info>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val name = intf.name.lowercase()
                val isCell = name.contains("rmnet") || name.contains("ccmni") ||
                    name.contains("pdp") || name.contains("wwan") || name.contains("clat")
                val label = when {
                    isCell -> "4G/5G Mobile ($name)"
                    name.contains("wlan") || name.contains("wifi") -> "Wi-Fi ($name)"
                    name.contains("ap") || name.contains("swlan") || name.contains("rndis") -> "Hotspot ($name)"
                    else -> "Interface ($name)"
                }
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        results.add(LocalIpv4Info(address = ip, interfaceLabel = label, isCellular = isCell))
                    }
                }
            }
        }
        return results.sortedByDescending { it.isCellular }
    }

    /**
     * Lightweight RFC 5389 STUN Binding Request over IPv4 UDP to detect public IPv4 & NAT port.
     * Requires zero backend database; communicates only a 20-byte standard STUN binding packet.
     */
    suspend fun discoverPublicIpv4ViaStun(localPortHint: Int): StunDiscoveryResult =
        withContext(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply {
                    soTimeout = 3500
                }
                val txId = ByteArray(12).also { SecureRandom().nextBytes(it) }
                // RFC 5389 Binding Request: Type 0x0001, Length 0x0000, Magic Cookie 0x2112A442
                val request = ByteBuffer.allocate(20).apply {
                    putShort(0x0001.toShort())
                    putShort(0x0000.toShort())
                    putInt(0x2112A442)
                    put(txId)
                }.array()

                val stunAddr = InetAddress.getAllByName("stun.l.google.com")
                    .firstOrNull { it is Inet4Address }
                    ?: return@withContext StunDiscoveryResult(null, null, "No IPv4 route to STUN probe")

                socket.send(DatagramPacket(request, request.size, stunAddr, 19302))

                val respBuf = ByteArray(512)
                val respPacket = DatagramPacket(respBuf, respBuf.size)
                socket.receive(respPacket)

                val parsed = parseStunXorMappedAddress(respBuf, respPacket.length, txId)
                if (parsed != null) {
                    StunDiscoveryResult(
                        publicIp = parsed.first,
                        mappedPort = localPortHint,
                        note = "Public IPv4 detected (NAT mapped UDP:${parsed.second}; Host listens on TCP:$localPortHint)."
                    )
                } else {
                    StunDiscoveryResult(null, null, "STUN response did not contain IPv4 XOR-MAPPED-ADDRESS.")
                }
            } catch (e: Exception) {
                StunDiscoveryResult(
                    publicIp = null,
                    mappedPort = null,
                    note = "Offline or carrier firewall blocked STUN probe (${e.javaClass.simpleName}). Local IPv4 still works directly."
                )
            } finally {
                runCatching { socket?.close() }
            }
        }

    private fun parseStunXorMappedAddress(
        data: ByteArray,
        length: Int,
        txId: ByteArray
    ): Pair<String, Int>? {
        if (length < 20) return null
        val buf = ByteBuffer.wrap(data, 0, length)
        val msgType = buf.short.toInt() and 0xFFFF
        val msgLen = buf.short.toInt() and 0xFFFF
        val cookie = buf.int
        if (msgType != 0x0101 || cookie != 0x2112A442) return null
        val respTx = ByteArray(12)
        buf.get(respTx)
        if (!respTx.contentEquals(txId)) return null

        val endOffset = minOf(length, 20 + msgLen)
        while (buf.position() + 4 <= endOffset) {
            val attrType = buf.short.toInt() and 0xFFFF
            val attrLen = buf.short.toInt() and 0xFFFF
            if (buf.position() + attrLen > endOffset) break
            val attrStart = buf.position()
            if (attrType == 0x0020 && attrLen >= 8) { // XOR-MAPPED-ADDRESS
                buf.get() // reserved
                val family = buf.get().toInt() and 0xFF
                val xorPort = buf.short.toInt() and 0xFFFF
                if (family == 0x01) { // IPv4
                    val port = xorPort xor (0x2112)
                    val xorIp = buf.int
                    val ipInt = xorIp xor 0x2112A442
                    val ip = "${(ipInt ushr 24) and 0xFF}.${(ipInt ushr 16) and 0xFF}.${(ipInt ushr 8) and 0xFF}.${ipInt and 0xFF}"
                    return ip to port
                }
            }
            val paddedLen = (attrLen + 3) and 0xFFFC
            buf.position(minOf(endOffset, attrStart + paddedLen))
        }
        return null
    }
}
