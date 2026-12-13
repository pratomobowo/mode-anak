package id.modeanak.dns

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DnsPacketTest {
    private val fakeDns = byteArrayOf(10, 111, 222.toByte(), 1)
    private val client = byteArrayOf(10, 111, 222.toByte(), 2)

    /** Query DNS minimal untuk "example.com" tipe A. */
    private val dnsQuery = byteArrayOf(
        0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        7, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(), 'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
        3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(), 0,
        0x00, 0x01, 0x00, 0x01,
    )

    private fun ipv4Udp(src: ByteArray, dst: ByteArray, srcPort: Int, dstPort: Int, payload: ByteArray, proto: Int = 17, flags: Int = 0): ByteArray {
        val udpLen = 8 + payload.size
        val total = 20 + udpLen
        val p = ByteArray(total)
        p[0] = 0x45
        p[2] = (total shr 8).toByte(); p[3] = total.toByte()
        p[6] = (flags shr 8).toByte(); p[7] = flags.toByte()
        p[8] = 64
        p[9] = proto.toByte()
        System.arraycopy(src, 0, p, 12, 4)
        System.arraycopy(dst, 0, p, 16, 4)
        p[20] = (srcPort shr 8).toByte(); p[21] = srcPort.toByte()
        p[22] = (dstPort shr 8).toByte(); p[23] = dstPort.toByte()
        p[24] = (udpLen shr 8).toByte(); p[25] = udpLen.toByte()
        System.arraycopy(payload, 0, p, 28, payload.size)
        return p
    }

    @Test
    fun parsesDnsQueryToFakeServer() {
        val pkt = ipv4Udp(client, fakeDns, 40000, 53, dnsQuery)
        val q = DnsPacket.parseQuery(pkt, pkt.size, fakeDns)
        assertNotNull(q)
        q!!
        assertArrayEquals(client, q.srcIp)
        assertEquals(40000, q.srcPort)
        assertEquals(53, q.dstPort)
        assertArrayEquals(dnsQuery, q.payload)
    }

    @Test
    fun ignoresOtherTraffic() {
        val other = byteArrayOf(8, 8, 8, 8)
        val toOther = ipv4Udp(client, other, 40000, 53, dnsQuery)
        assertNull(DnsPacket.parseQuery(toOther, toOther.size, fakeDns))
        val wrongPort = ipv4Udp(client, fakeDns, 40000, 853, dnsQuery)
        assertNull(DnsPacket.parseQuery(wrongPort, wrongPort.size, fakeDns))
        val tcp = ipv4Udp(client, fakeDns, 40000, 53, dnsQuery, proto = 6)
        assertNull(DnsPacket.parseQuery(tcp, tcp.size, fakeDns))
        val fragment = ipv4Udp(client, fakeDns, 40000, 53, dnsQuery, flags = 0x2000)
        assertNull(DnsPacket.parseQuery(fragment, fragment.size, fakeDns))
        assertNull(DnsPacket.parseQuery(ByteArray(10), 10, fakeDns))
        val ipv6 = ipv4Udp(client, fakeDns, 40000, 53, dnsQuery).also { it[0] = 0x60 }
        assertNull(DnsPacket.parseQuery(ipv6, ipv6.size, fakeDns))
    }

    @Test
    fun buildsValidResponsePacket() {
        val pkt = ipv4Udp(client, fakeDns, 40000, 53, dnsQuery)
        val q = DnsPacket.parseQuery(pkt, pkt.size, fakeDns)!!
        val answer = dnsQuery.copyOf().also { it[2] = 0x81.toByte(); it[3] = 0x80.toByte() }
        val resp = DnsPacket.buildResponse(q, answer)

        assertEquals(20 + 8 + answer.size, resp.size)
        // alamat ditukar
        assertArrayEquals(fakeDns, resp.copyOfRange(12, 16))
        assertArrayEquals(client, resp.copyOfRange(16, 20))
        // port ditukar
        assertEquals(53, ((resp[20].toInt() and 0xFF) shl 8) or (resp[21].toInt() and 0xFF))
        assertEquals(40000, ((resp[22].toInt() and 0xFF) shl 8) or (resp[23].toInt() and 0xFF))
        // checksum IPv4 valid: dihitung ulang termasuk field checksum = 0
        assertEquals(0, DnsPacket.checksum(resp, 0, 20, 0L))
        // checksum UDP valid
        val udpLen = resp.size - 20
        assertEquals(0, DnsPacket.checksum(resp, 20, udpLen, DnsPacket.pseudoHeaderSum(fakeDns, client, udpLen)))
        assertArrayEquals(answer, resp.copyOfRange(28, resp.size))
    }

    @Test
    fun checksumMatchesKnownExample() {
        // Contoh header IPv4 klasik (Wikipedia), checksum = 0xB861
        val hdr = intArrayOf(0x45, 0x00, 0x00, 0x73, 0x00, 0x00, 0x40, 0x00, 0x40, 0x11, 0x00, 0x00, 0xc0, 0xa8, 0x00, 0x01, 0xc0, 0xa8, 0x00, 0xc7)
            .map { it.toByte() }.toByteArray()
        assertEquals(0xB861, DnsPacket.checksum(hdr, 0, 20, 0L))
    }
}
