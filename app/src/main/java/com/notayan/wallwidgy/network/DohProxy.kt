package com.notayan.wallwidgy.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class DohMode(val prefValue: String, val label: String) {
    AUTO("auto", "Auto"),
    ALWAYS("always", "1.1.1.1"),
    OFF("off", "Off");

    companion object {
        fun fromPref(value: String?): DohMode =
            entries.firstOrNull { it.prefValue.equals(value, ignoreCase = true) } ?: AUTO
    }
}

data class DohStatus(
    val mode: DohMode = DohMode.AUTO,
    val proxyEngaged: Boolean = false,
    val activeEndpoint: String = "1.1.1.1",
    val usingMirrorForRaw: Boolean = false,
    val lastLatencyMs: Long? = null,
    val lastReason: String? = null
)

internal data class DnsAnswerRecord(
    val address: InetAddress,
    val ttlSeconds: Long
)

/**
 * Pure-Kotlin RFC 8484 DNS-over-HTTPS wire format codec (A & AAAA records).
 */
internal object DohWireCodec {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28
    private const val CLASS_IN = 1
    private const val MAX_COMPRESSION_HOPS = 16

    fun encodeQuery(hostname: String, recordType: Int): ByteArray {
        val cleanHost = hostname.trim().trimEnd('.')
        require(cleanHost.isNotEmpty()) { "Hostname cannot be empty" }

        val out = ByteArrayOutputStream(cleanHost.length + 18)
        // Header (12 bytes): ID=0 (RFC 8484 recommends 0), Flags=0x0100 (RD=1), QDCOUNT=1, AN=0, NS=0, AR=0
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)

        for (label in cleanHost.split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            require(bytes.isNotEmpty() && bytes.size <= 63) { "Invalid DNS label: $label" }
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00) // Root terminator

        // QTYPE
        out.write((recordType ushr 8) and 0xFF)
        out.write(recordType and 0xFF)
        // QCLASS (IN)
        out.write((CLASS_IN ushr 8) and 0xFF)
        out.write(CLASS_IN and 0xFF)
        return out.toByteArray()
    }

    fun decodeResponse(bytes: ByteArray, expectedType: Int): List<DnsAnswerRecord> {
        if (bytes.size < 12) return emptyList()
        val flags = readUInt16(bytes, 2)
        val rcode = flags and 0x0F
        if (rcode != 0) return emptyList()

        val qdCount = readUInt16(bytes, 4)
        val anCount = readUInt16(bytes, 6)
        if (anCount == 0) return emptyList()

        var offset = 12
        repeat(qdCount) {
            offset = skipDnsName(bytes, offset) ?: return emptyList()
            if (offset + 4 > bytes.size) return emptyList()
            offset += 4 // QTYPE + QCLASS
        }

        val records = ArrayList<DnsAnswerRecord>(anCount)
        repeat(anCount) {
            offset = skipDnsName(bytes, offset) ?: return records
            if (offset + 10 > bytes.size) return records
            val type = readUInt16(bytes, offset)
            val dnsClass = readUInt16(bytes, offset + 2)
            val ttl = readUInt32(bytes, offset + 4)
            val rdLength = readUInt16(bytes, offset + 8)
            offset += 10
            if (offset + rdLength > bytes.size) return records

            if (dnsClass == CLASS_IN && type == expectedType) {
                val validLen = when (expectedType) {
                    TYPE_A -> rdLength == 4
                    TYPE_AAAA -> rdLength == 16
                    else -> false
                }
                if (validLen) {
                    val addrBytes = bytes.copyOfRange(offset, offset + rdLength)
                    runCatching { InetAddress.getByAddress(addrBytes) }.getOrNull()?.let { addr ->
                        records.add(DnsAnswerRecord(addr, ttl))
                    }
                }
            }
            offset += rdLength
        }
        return records
    }

    private fun readUInt16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun readUInt32(bytes: ByteArray, offset: Int): Long =
        ((bytes[offset].toLong() and 0xFFL) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFFL) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFFL) shl 8) or
            (bytes[offset + 3].toLong() and 0xFFL)

    private fun skipDnsName(bytes: ByteArray, startOffset: Int): Int? {
        var offset = startOffset
        var hops = 0
        while (offset < bytes.size) {
            val len = bytes[offset].toInt() and 0xFF
            if (len == 0) {
                return offset + 1
            }
            if ((len and 0xC0) == 0xC0) {
                if (offset + 1 >= bytes.size) return null
                // Pointer terminates name at this 2-byte reference
                return offset + 2
            }
            if ((len and 0xC0) != 0) {
                return null
            }
            offset += 1 + len
            hops++
            if (hops > MAX_COMPRESSION_HOPS * 8) return null
        }
        return null
    }
}

internal object DohNetworkPolicy {
    fun isIpLiteral(hostname: String): Boolean {
        if (hostname.contains(':')) return true
        val parts = hostname.split('.')
        return parts.size == 4 && parts.all { part ->
            val num = part.toIntOrNull()
            num != null && num in 0..255
        }
    }

    fun isRawGithubHost(hostname: String): Boolean =
        hostname.equals("raw.githubusercontent.com", ignoreCase = true)

    fun isGithubHost(hostname: String): Boolean {
        val lower = hostname.lowercase(Locale.US)
        return lower == "github.com" ||
            lower.endsWith(".github.com") ||
            lower == "githubusercontent.com" ||
            lower.endsWith(".githubusercontent.com")
    }

    private fun isKnownPublicCdnOrGithubHost(hostname: String): Boolean {
        val lower = hostname.lowercase(Locale.US)
        return isGithubHost(lower) ||
            lower == "wallwidgy.app" ||
            lower.endsWith(".wallwidgy.app") ||
            lower == "cdn.jsdelivr.net" ||
            lower.endsWith(".jsdelivr.net") ||
            lower.endsWith(".googleapis.com")
    }

    fun isPoisonedAddress(hostname: String, address: InetAddress): Boolean {
        if (isIpLiteral(hostname) ||
            hostname.equals("localhost", ignoreCase = true) ||
            hostname.endsWith(".local", ignoreCase = true)
        ) {
            return false
        }
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        return address.isSiteLocalAddress && isKnownPublicCdnOrGithubHost(hostname)
    }

    fun orderIpv4First(addresses: List<InetAddress>): List<InetAddress> {
        if (addresses.size <= 1) return addresses
        val ipv4 = ArrayList<InetAddress>(addresses.size)
        val ipv6 = ArrayList<InetAddress>(addresses.size)
        for (addr in addresses) {
            when (addr) {
                is Inet4Address -> ipv4.add(addr)
                is Inet6Address -> ipv6.add(addr)
                else -> ipv4.add(addr)
            }
        }
        if (ipv4.isEmpty() || ipv6.isEmpty()) return addresses
        ipv4.addAll(ipv6)
        return ipv4
    }
}

internal class AdaptiveDohEngine(
    private val systemLookup: (String) -> List<InetAddress> = { Dns.SYSTEM.lookup(it) },
    private val dohLookup: (String) -> Pair<String, List<DnsAnswerRecord>>
) {
    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val inFlightLocks = ConcurrentHashMap<String, Any>()

    @Volatile
    var mode: DohMode = DohMode.AUTO

    @Volatile
    var dohEngaged: Boolean = false

    fun clearCache() {
        cache.clear()
    }

    fun lookup(hostname: String): List<InetAddress> {
        val key = hostname.trim().lowercase(Locale.US)
        if (key.isEmpty()) throw UnknownHostException(hostname)
        if (DohNetworkPolicy.isIpLiteral(key)) {
            return systemLookup(hostname)
        }

        val currentMode = mode
        if (currentMode == DohMode.OFF) {
            return DohNetworkPolicy.orderIpv4First(systemLookup(hostname))
        }

        if (currentMode == DohMode.ALWAYS || dohEngaged) {
            return try {
                lookupDohCached(key, bypassCache = false)
            } catch (dohError: UnknownHostException) {
                // Fall back to system DNS only if DoH endpoints themselves are unreachable
                val system = runCatching {
                    DohNetworkPolicy.orderIpv4First(
                        systemLookup(hostname).filterNot { DohNetworkPolicy.isPoisonedAddress(key, it) }
                    )
                }.getOrDefault(emptyList())
                if (system.isNotEmpty()) system else throw dohError
            }
        }

        // AUTO mode (standby): inspect system DNS first, automatically failing over to 1.1.1.1 DoH if blocked or poisoned
        val validSystem = try {
            systemLookup(hostname).filterNot { DohNetworkPolicy.isPoisonedAddress(key, it) }
        } catch (_: UnknownHostException) {
            emptyList()
        }

        if (validSystem.isNotEmpty()) {
            return DohNetworkPolicy.orderIpv4First(validSystem)
        }

        val dohAddresses = lookupDohCached(key, bypassCache = false)
        dohEngaged = true
        return dohAddresses
    }

    fun lookupDohUncached(hostname: String): Pair<String, List<InetAddress>> {
        val key = hostname.trim().lowercase(Locale.US)
        val (endpoint, records) = queryDohFiltered(key)
        if (records.isEmpty()) {
            throw UnknownHostException("1.1.1.1 DoH returned no usable addresses for $hostname")
        }
        val ordered = DohNetworkPolicy.orderIpv4First(records.map { it.address })
        val minTtlSec = records.minOf { it.ttlSeconds }.coerceIn(60L, 600L)
        cache[key] = CacheEntry(ordered, System.currentTimeMillis() + minTtlSec * 1000L)
        return endpoint to ordered
    }

    private fun lookupDohCached(key: String, bypassCache: Boolean): List<InetAddress> {
        val now = System.currentTimeMillis()
        if (!bypassCache) {
            cache[key]?.let { entry ->
                if (now < entry.expiresAtMs && entry.addresses.isNotEmpty()) {
                    return entry.addresses
                }
            }
        }
        val lock = inFlightLocks.computeIfAbsent(key) { Any() }
        synchronized(lock) {
            val freshNow = System.currentTimeMillis()
            if (!bypassCache) {
                cache[key]?.let { entry ->
                    if (freshNow < entry.expiresAtMs && entry.addresses.isNotEmpty()) {
                        return entry.addresses
                    }
                }
            }
            val (_, ordered) = lookupDohUncached(key)
            return ordered
        }
    }

    private fun queryDohFiltered(key: String): Pair<String, List<DnsAnswerRecord>> {
        val (endpoint, records) = dohLookup(key)
        val clean = records.filterNot { DohNetworkPolicy.isPoisonedAddress(key, it.address) }
        return endpoint to clean
    }
}

object DohProxyController : Dns {
    private val DNS_MESSAGE_MEDIA_TYPE = "application/dns-message".toMediaType()
    private val DOH_ENDPOINTS = listOf(
        "https://1.1.1.1/dns-query" to "1.1.1.1",
        "https://1.0.0.1/dns-query" to "1.0.0.1",
        "https://8.8.8.8/dns-query" to "8.8.8.8",
        "https://8.8.4.4/dns-query" to "8.8.4.4"
    )
    private const val RAW_DIRECT_COOLDOWN_MS = 5L * 60L * 1000L

    private val _status = MutableStateFlow(DohStatus())
    val status: StateFlow<DohStatus> = _status.asStateFlow()

    @Volatile
    private var rawDirectBlockedUntilMs: Long = 0L

    @Volatile
    private var preferredMirrorBaseUrl: String? = null

    private val bootstrapDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> = when (hostname) {
            "1.1.1.1" -> listOf(InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1)))
            "1.0.0.1" -> listOf(InetAddress.getByAddress(byteArrayOf(1, 0, 0, 1)))
            "8.8.8.8" -> listOf(InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8)))
            "8.8.4.4" -> listOf(InetAddress.getByAddress(byteArrayOf(8, 8, 4, 4)))
            else -> throw UnknownHostException("Bootstrap DoH client only resolves known DoH IPs, got $hostname")
        }
    }

    private val dohHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(bootstrapDns)
            .connectionPool(ConnectionPool(4, 2, TimeUnit.MINUTES))
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(3000, TimeUnit.MILLISECONDS)
            .writeTimeout(2500, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private val engine = AdaptiveDohEngine(
        systemLookup = { Dns.SYSTEM.lookup(it) },
        dohLookup = { hostname -> resolveViaCloudflare(hostname) }
    )

    override fun lookup(hostname: String): List<InetAddress> {
        val wasEngaged = engine.dohEngaged
        val result = engine.lookup(hostname)
        if (!wasEngaged && engine.dohEngaged) {
            syncStatus(reason = "System DNS failed for $hostname -> using 1.1.1.1")
        }
        return result
    }

    fun getMode(): DohMode = engine.mode

    fun isDohActive(): Boolean =
        engine.mode == DohMode.ALWAYS || (engine.mode == DohMode.AUTO && engine.dohEngaged)

    fun canAutoEngage(): Boolean = engine.mode == DohMode.AUTO && !engine.dohEngaged

    fun setMode(mode: DohMode) {
        engine.mode = mode
        engine.dohEngaged = (mode == DohMode.ALWAYS)
        rawDirectBlockedUntilMs = 0L
        preferredMirrorBaseUrl = null
        engine.clearCache()
        syncStatus(
            reason = when (mode) {
                DohMode.AUTO -> "Auto (switches to 1.1.1.1 if blocked)"
                DohMode.ALWAYS -> "Always routing DNS via 1.1.1.1"
                DohMode.OFF -> "System DNS only"
            }
        )
    }

    fun getOrderedMirrorBaseUrls(): List<String> {
        val preferred = preferredMirrorBaseUrl
        val defaults = WallpaperApi.MIRROR_BASE_URLS
        if (preferred.isNullOrBlank() || preferred !in defaults) return defaults
        return buildList(defaults.size) {
            add(preferred)
            defaults.forEach { if (it != preferred) add(it) }
        }
    }

    fun setPreferredMirrorBaseUrl(baseUrl: String) {
        preferredMirrorBaseUrl = baseUrl
    }

    fun engageFromConnectionFailure(reason: String) {
        if (engine.mode == DohMode.OFF) return
        val changed = !engine.dohEngaged
        engine.dohEngaged = true
        if (changed) {
            engine.clearCache()
        }
        syncStatus(reason = reason)
    }

    fun shouldBypassRawDirect(): Boolean = System.currentTimeMillis() < rawDirectBlockedUntilMs

    fun markRawDirectBlocked() {
        rawDirectBlockedUntilMs = System.currentTimeMillis() + RAW_DIRECT_COOLDOWN_MS
        syncStatus(
            usingMirror = true,
            reason = "raw.githubusercontent.com blocked -> using 1.1.1.1 + CDN mirror"
        )
    }

    fun markRawDirectRecovered() {
        val wasBlocked = rawDirectBlockedUntilMs != 0L || _status.value.usingMirrorForRaw
        rawDirectBlockedUntilMs = 0L
        preferredMirrorBaseUrl = null
        if (wasBlocked) {
            syncStatus(usingMirror = false, reason = null)
        }
    }

    fun resetSessionFallback() {
        rawDirectBlockedUntilMs = 0L
        preferredMirrorBaseUrl = null
        engine.clearCache()
        if (engine.mode == DohMode.AUTO) {
            engine.dohEngaged = false
            syncStatus(usingMirror = false, reason = "Reset -> probing direct first")
        } else {
            syncStatus(usingMirror = false)
        }
    }

    fun testCloudflareConnection(): Result<Long> = runCatching {
        val startNanos = System.nanoTime()
        val (endpoint, addresses) = engine.lookupDohUncached("raw.githubusercontent.com")
        if (addresses.isEmpty()) {
            throw IOException("1.1.1.1 returned no addresses")
        }
        val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
        syncStatus(
            endpoint = endpoint,
            latencyMs = elapsedMs,
            reason = "1.1.1.1 DoH OK (${elapsedMs} ms)"
        )
        elapsedMs
    }.onFailure { err ->
        syncStatus(reason = "1.1.1.1 check failed: ${err.message ?: "network error"}")
    }

    private fun resolveViaCloudflare(hostname: String): Pair<String, List<DnsAnswerRecord>> {
        var lastError: Throwable? = null
        for ((url, label) in DOH_ENDPOINTS) {
            val startNanos = System.nanoTime()
            try {
                val ipv4Records = executeWireQuery(url, hostname, DohWireCodec.TYPE_A)
                val records = ipv4Records.ifEmpty {
                    executeWireQuery(url, hostname, DohWireCodec.TYPE_AAAA)
                }
                if (records.isNotEmpty()) {
                    val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                    syncStatus(endpoint = label, latencyMs = elapsedMs)
                    return label to records
                }
            } catch (e: Throwable) {
                lastError = e
            }
        }
        throw UnknownHostException(
            "Unable to resolve $hostname via 1.1.1.1 DoH: ${lastError?.message ?: "no records"}"
        )
    }

    private fun executeWireQuery(
        endpointUrl: String,
        hostname: String,
        recordType: Int
    ): List<DnsAnswerRecord> {
        val payload = DohWireCodec.encodeQuery(hostname, recordType)
        val request = Request.Builder()
            .url(endpointUrl)
            .header("Accept", "application/dns-message")
            .post(payload.toRequestBody(DNS_MESSAGE_MEDIA_TYPE))
            .build()

        dohHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("DoH HTTP ${response.code} from $endpointUrl")
            }
            val body = response.body?.bytes() ?: return emptyList()
            return DohWireCodec.decodeResponse(body, recordType)
        }
    }

    private fun syncStatus(
        endpoint: String? = null,
        usingMirror: Boolean? = null,
        latencyMs: Long? = null,
        reason: String? = null
    ) {
        val current = _status.value
        _status.value = current.copy(
            mode = engine.mode,
            proxyEngaged = isDohActive(),
            activeEndpoint = endpoint ?: current.activeEndpoint,
            usingMirrorForRaw = usingMirror ?: shouldBypassRawDirect(),
            lastLatencyMs = latencyMs ?: current.lastLatencyMs,
            lastReason = reason ?: current.lastReason
        )
    }
}
