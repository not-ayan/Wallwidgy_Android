package com.notayan.wallwidgy

import com.notayan.wallwidgy.network.AdaptiveDohEngine
import com.notayan.wallwidgy.network.DnsAnswerRecord
import com.notayan.wallwidgy.network.DohMode
import com.notayan.wallwidgy.network.DohNetworkPolicy
import com.notayan.wallwidgy.network.DohWireCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.UnknownHostException

class DohProxyTest {
    @Test
    fun encodeQueryProducesValidRfc8484Packet() {
        val packet = DohWireCodec.encodeQuery("raw.githubusercontent.com", DohWireCodec.TYPE_A)

        // Header: ID=0x0000, Flags=0x0100 (RD=1), QDCOUNT=1, AN/NS/AR=0
        assertEquals(0x00.toByte(), packet[0])
        assertEquals(0x00.toByte(), packet[1])
        assertEquals(0x01.toByte(), packet[2])
        assertEquals(0x00.toByte(), packet[3])
        assertEquals(0x00.toByte(), packet[4])
        assertEquals(0x01.toByte(), packet[5])

        // Expected QNAME wire encoding: 3 raw 17 githubusercontent 3 com 0
        val expectedQname = byteArrayOf(3) +
            "raw".toByteArray(Charsets.US_ASCII) +
            byteArrayOf(17) +
            "githubusercontent".toByteArray(Charsets.US_ASCII) +
            byteArrayOf(3) +
            "com".toByteArray(Charsets.US_ASCII) +
            byteArrayOf(0)
        val actualQname = packet.copyOfRange(12, 12 + expectedQname.size)
        assertArrayEquals(expectedQname, actualQname)

        // Tail: QTYPE=1 (IN A), QCLASS=1
        val tailOffset = 12 + expectedQname.size
        assertEquals(0x00.toByte(), packet[tailOffset])
        assertEquals(0x01.toByte(), packet[tailOffset + 1])
        assertEquals(0x00.toByte(), packet[tailOffset + 2])
        assertEquals(0x01.toByte(), packet[tailOffset + 3])
    }

    @Test
    fun decodeResponseParsesCompressedPointerIpv4AndIpv6Records() {
        val queryA = DohWireCodec.encodeQuery("raw.githubusercontent.com", DohWireCodec.TYPE_A)
        val ipBytes = byteArrayOf(185.toByte(), 199.toByte(), 108.toByte(), 133.toByte())
        val responseA = buildSyntheticResponse(
            query = queryA,
            rcode = 0,
            answerType = DohWireCodec.TYPE_A,
            ttl = 120L,
            rdata = ipBytes
        )

        val recordsA = DohWireCodec.decodeResponse(responseA, DohWireCodec.TYPE_A)
        assertEquals(1, recordsA.size)
        assertEquals("185.199.108.133", recordsA[0].address.hostAddress)
        assertEquals(120L, recordsA[0].ttlSeconds)

        val queryAAAA = DohWireCodec.encodeQuery("raw.githubusercontent.com", DohWireCodec.TYPE_AAAA)
        val ipv6 = InetAddress.getByName("2606:50c0:8000::154")
        val responseAAAA = buildSyntheticResponse(
            query = queryAAAA,
            rcode = 0,
            answerType = DohWireCodec.TYPE_AAAA,
            ttl = 90L,
            rdata = ipv6.address
        )
        val recordsAAAA = DohWireCodec.decodeResponse(responseAAAA, DohWireCodec.TYPE_AAAA)
        assertEquals(1, recordsAAAA.size)
        assertEquals(ipv6, recordsAAAA[0].address)
    }

    @Test
    fun decodeResponseRejectsNonZeroRcode() {
        val query = DohWireCodec.encodeQuery("raw.githubusercontent.com", DohWireCodec.TYPE_A)
        val nxDomain = buildSyntheticResponse(
            query = query,
            rcode = 3,
            answerType = DohWireCodec.TYPE_A,
            ttl = 60L,
            rdata = byteArrayOf(185.toByte(), 199.toByte(), 108.toByte(), 133.toByte())
        )
        assertTrue(DohWireCodec.decodeResponse(nxDomain, DohWireCodec.TYPE_A).isEmpty())
    }

    @Test
    fun poisonedAddressDetectionProtectsGithubWhileAllowingLanCustomFeeds() {
        assertTrue(
            DohNetworkPolicy.isPoisonedAddress(
                "raw.githubusercontent.com",
                InetAddress.getByName("127.0.0.1")
            )
        )
        assertTrue(
            DohNetworkPolicy.isPoisonedAddress(
                "raw.githubusercontent.com",
                InetAddress.getByName("0.0.0.0")
            )
        )
        assertTrue(
            DohNetworkPolicy.isPoisonedAddress(
                "raw.githubusercontent.com",
                InetAddress.getByName("192.168.1.1")
            )
        )
        assertFalse(
            DohNetworkPolicy.isPoisonedAddress(
                "raw.githubusercontent.com",
                InetAddress.getByName("185.199.108.133")
            )
        )
        assertFalse(
            DohNetworkPolicy.isPoisonedAddress(
                "nas.home",
                InetAddress.getByName("192.168.1.50")
            )
        )
    }

    @Test
    fun autoModeEngagesDohWhenSystemDnsFailsOrIsPoisoned() {
        val dohAddr = InetAddress.getByName("185.199.108.133")
        var dohCalls = 0
        val engine = AdaptiveDohEngine(
            systemLookup = { host ->
                if (host == "raw.githubusercontent.com") {
                    listOf(InetAddress.getByName("127.0.0.1"))
                } else {
                    throw UnknownHostException(host)
                }
            },
            dohLookup = {
                dohCalls++
                "1.1.1.1" to listOf(DnsAnswerRecord(dohAddr, 300L))
            }
        )

        assertFalse(engine.dohEngaged)
        val first = engine.lookup("raw.githubusercontent.com")
        assertTrue(engine.dohEngaged)
        assertEquals(listOf(dohAddr), first)
        assertEquals(1, dohCalls)

        // Subsequent lookups hit cache until TTL expires
        val second = engine.lookup("raw.githubusercontent.com")
        assertEquals(listOf(dohAddr), second)
        assertEquals(1, dohCalls)
    }

    @Test
    fun offModeUsesSystemDnsOnly() {
        val sysAddr = InetAddress.getByName("185.199.109.133")
        var dohCalls = 0
        val engine = AdaptiveDohEngine(
            systemLookup = { listOf(sysAddr) },
            dohLookup = {
                dohCalls++
                "1.1.1.1" to listOf(DnsAnswerRecord(InetAddress.getByName("185.199.108.133"), 300L))
            }
        )
        engine.mode = DohMode.OFF

        val result = engine.lookup("raw.githubusercontent.com")
        assertEquals(listOf(sysAddr), result)
        assertFalse(engine.dohEngaged)
        assertEquals(0, dohCalls)
    }

    @Test
    fun autoModeDoesNotStayEngagedWhenCompletelyOffline() {
        val engine = AdaptiveDohEngine(
            systemLookup = { throw UnknownHostException("offline") },
            dohLookup = { throw UnknownHostException("1.1.1.1 offline") }
        )

        var threw = false
        try {
            engine.lookup("raw.githubusercontent.com")
        } catch (_: UnknownHostException) {
            threw = true
        }
        assertTrue(threw)
        assertFalse(engine.dohEngaged)
    }

    private fun buildSyntheticResponse(
        query: ByteArray,
        rcode: Int,
        answerType: Int,
        ttl: Long,
        rdata: ByteArray
    ): ByteArray {
        val packet = query.copyOf()
        // QR=1, RD=1, RCODE
        packet[2] = 0x81.toByte()
        packet[3] = (0x80 or (rcode and 0x0F)).toByte()
        // ANCOUNT = 1
        packet[7] = 0x01

        val out = ByteArrayOutputStream()
        out.write(packet)
        // Compressed NAME pointer to offset 12 (0xC00C)
        out.write(0xC0)
        out.write(0x0C)
        // TYPE
        out.write((answerType ushr 8) and 0xFF)
        out.write(answerType and 0xFF)
        // CLASS IN
        out.write(0x00)
        out.write(0x01)
        // TTL
        out.write(((ttl ushr 24) and 0xFF).toInt())
        out.write(((ttl ushr 16) and 0xFF).toInt())
        out.write(((ttl ushr 8) and 0xFF).toInt())
        out.write((ttl and 0xFF).toInt())
        // RDLENGTH
        out.write((rdata.size ushr 8) and 0xFF)
        out.write(rdata.size and 0xFF)
        // RDATA
        out.write(rdata)
        return out.toByteArray()
    }
}
