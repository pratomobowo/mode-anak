package id.modeanak.dns

/**
 * Membaca paket DNS (IPv4/UDP) dari antarmuka VPN dan menyusun paket balasannya.
 * Murni Kotlin supaya bisa diuji tanpa perangkat.
 */
object DnsPacket {

    class Query(
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val payload: ByteArray,
    )

    private fun u8(b: ByteArray, i: Int) = b[i].toInt() and 0xFF
    private fun u16(b: ByteArray, i: Int) = (u8(b, i) shl 8) or u8(b, i + 1)

    /** Kembalikan query kalau paket adalah UDP ke [dnsIp]:53, selain itu null. */
    fun parseQuery(buf: ByteArray, len: Int, dnsIp: ByteArray): Query? {
        if (len < 28) return null
        if ((u8(buf, 0) shr 4) != 4) return null
        val ihl = (u8(buf, 0) and 0x0F) * 4
        if (ihl < 20 || len < ihl + 8) return null
        val totalLen = u16(buf, 2)
        if (totalLen > len || totalLen < ihl + 8) return null
        val flagsFrag = u16(buf, 6)
        if ((flagsFrag and 0x2000) != 0 || (flagsFrag and 0x1FFF) != 0) return null // fragmen
        if (u8(buf, 9) != 17) return null // bukan UDP
        val dst = buf.copyOfRange(16, 20)
        if (!dst.contentEquals(dnsIp)) return null
        val src = buf.copyOfRange(12, 16)
        val srcPort = u16(buf, ihl)
        val dstPort = u16(buf, ihl + 2)
        if (dstPort != 53) return null
        val udpLen = u16(buf, ihl + 4)
        if (udpLen < 8 || ihl + udpLen > totalLen) return null
        val payload = buf.copyOfRange(ihl + 8, ihl + udpLen)
        if (payload.size < 12) return null // header DNS minimal 12 byte
        return Query(src, dst, srcPort, dstPort, payload)
    }

    /** Susun paket IPv4/UDP balasan dari DNS [dns] untuk [q]. */
    fun buildResponse(q: Query, dns: ByteArray): ByteArray {
        val udpLen = 8 + dns.size
        val total = 20 + udpLen
        val p = ByteArray(total)
        // Header IPv4
        p[0] = 0x45
        p[1] = 0
        put16(p, 2, total)
        put16(p, 4, 0) // identification
        put16(p, 6, 0x4000) // don't fragment
        p[8] = 64 // TTL
        p[9] = 17 // UDP
        System.arraycopy(q.dstIp, 0, p, 12, 4) // sumber = server DNS palsu
        System.arraycopy(q.srcIp, 0, p, 16, 4) // tujuan = aplikasi yang bertanya
        put16(p, 10, checksum(p, 0, 20, 0L))
        // Header UDP
        put16(p, 20, q.dstPort)
        put16(p, 22, q.srcPort)
        put16(p, 24, udpLen)
        System.arraycopy(dns, 0, p, 28, dns.size)
        var udpSum = checksum(p, 20, udpLen, pseudoHeaderSum(q.dstIp, q.srcIp, udpLen))
        if (udpSum == 0) udpSum = 0xFFFF
        put16(p, 26, udpSum)
        return p
    }

    fun pseudoHeaderSum(src: ByteArray, dst: ByteArray, udpLen: Int): Long {
        var sum = 0L
        for (i in 0 until 4 step 2) {
            sum += ((src[i].toInt() and 0xFF) shl 8 or (src[i + 1].toInt() and 0xFF)).toLong()
            sum += ((dst[i].toInt() and 0xFF) shl 8 or (dst[i + 1].toInt() and 0xFF)).toLong()
        }
        sum += 17L
        sum += udpLen.toLong()
        return sum
    }

    /** Checksum internet (RFC 1071). */
    fun checksum(b: ByteArray, off: Int, len: Int, initial: Long): Int {
        var sum = initial
        var i = off
        val end = off + len
        while (i + 1 < end) {
            sum += (((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)).toLong()
            i += 2
        }
        if (i < end) sum += ((b[i].toInt() and 0xFF) shl 8).toLong()
        while ((sum shr 16) != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun put16(b: ByteArray, i: Int, v: Int) {
        b[i] = ((v shr 8) and 0xFF).toByte()
        b[i + 1] = (v and 0xFF).toByte()
    }
}
