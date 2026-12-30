package app.bbmplay.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.dnsoverhttps.DnsOverHttps
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit

class HttpError(val code: Int, url: String) : IOException("$code from ${url.substringAfter("//").substringBefore('/')}")

/**
 * The first answer that is worth something. The next way sets out when the one before it came back with nothing, or has
 * been silent for [gap] ms; whoever is late is called back. When no way leads anywhere the first failure is thrown.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal suspend fun <T : Any> race(gap: Long, ways: List<suspend () -> T?>): T? = coroutineScope {
    if (ways.isEmpty()) return@coroutineScope null
    val back = Channel<Result<T?>>(Channel.UNLIMITED); var sent = 0; var open = 0; var fault: Throwable? = null
    fun next() { val way = ways[sent++]; open++; launch { back.send(try { Result.success(way()) } catch (e: Exception) { currentCoroutineContext().ensureActive(); Result.failure(e) }) } }
    next()
    while (open > 0) {
        val r = if (sent < ways.size) select<Result<T?>?> { back.onReceive { it }; onTimeout(gap) { null } } else back.receive()
        if (r == null) { next(); continue }
        open--
        r.getOrNull()?.let { coroutineContext.cancelChildren(); return@coroutineScope it }
        if (fault == null) fault = r.exceptionOrNull()
        if (sent < ways.size) next()
    }
    fault?.let { throw it }
    null
}

/** Asks without holding a thread: a time limit or a change of mind cuts the line at once, which a waiting read never notices. */
internal suspend fun <T> OkHttpClient.fetch(req: Request, seconds: Long = 30, read: (okhttp3.Response) -> T): T = suspendCancellableCoroutine { c ->
    val call = newCall(req); call.timeout().timeout(seconds, TimeUnit.SECONDS)
    c.invokeOnCancellation { call.cancel() }
    fun late(e: Throwable) = if (e is java.io.InterruptedIOException && e !is java.net.SocketTimeoutException) java.net.SocketTimeoutException("timeout").apply { initCause(e) } else e
    call.enqueue(object : okhttp3.Callback {
        override fun onFailure(call: okhttp3.Call, e: IOException) = c.resumeWith(Result.failure(late(e)))
        override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) = c.resumeWith(runCatching { response.use(read) }.let { r -> r.exceptionOrNull()?.let { Result.failure(late(it)) } ?: r })
    })
}

/** Keep local addresses and private music servers on the device's resolver. */
internal class AppDns(
    private val system: Dns,
    private val encrypted: (DnsMode) -> Dns,
) : Dns {
    private data class Policy(val mode: DnsMode, val server: String?)
    @Volatile private var policy = Policy(DnsMode.System, null)
    private val localSuffixes = setOf("local", "localhost", "lan", "home", "internal", "intranet",
        "corp", "private", "localdomain", "arpa", "onion", "invalid", "test")

    fun configure(mode: DnsMode, serverUrl: String) {
        policy = Policy(mode, serverUrl.toHttpUrlOrNull()?.host?.trimEnd('.'))
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val active = policy
        if (active.mode == DnsMode.System) return system.lookup(hostname)
        val host = hostname.trimEnd('.').lowercase()
        if (host == active.server || '.' !in host || ':' in host ||
            host.all { it.isDigit() || it == '.' } || host.substringAfterLast('.') in localSuffixes
        ) return system.lookup(hostname)
        // Do not silently retry a failed HTTPS lookup with plaintext DNS.
        return encrypted(active.mode).lookup(hostname)
    }
}

/** Shared network settings for 1-wave's OkHttp clients. */
object Net {
    const val BROWSER = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
    const val APP = "1-wave"
    @Volatile var cacheDir: File? = null

    // Separate dispatcher and no disk cache for DNS requests. POST keeps names out of URLs.
    private val dnsClient by lazy {
        OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .callTimeout(8, TimeUnit.SECONDS).build()
    }
    private fun resolver(url: String, first: String, second: String): Dns =
        DnsOverHttps.Builder().client(dnsClient).url(url.toHttpUrl()).post(true)
            .bootstrapDnsHosts(InetAddress.getByName(first), InetAddress.getByName(second)).build()
    private val cloudflare by lazy { resolver("https://cloudflare-dns.com/dns-query", "1.1.1.1", "1.0.0.1") }
    private val google by lazy { resolver("https://dns.google/dns-query", "8.8.8.8", "8.8.4.4") }
    private val names = AppDns(Dns.SYSTEM) { mode ->
        when (mode) {
            DnsMode.System -> Dns.SYSTEM
            DnsMode.Cloudflare -> cloudflare
            DnsMode.Google -> google
        }
    }
    internal fun configureDns(settings: Settings) = names.configure(settings.dns, settings.serverHost)

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder().dns(names)
            // Questions no longer hold a thread each, so several to one host have to be let through side by side.
            .dispatcher(okhttp3.Dispatcher().apply { maxRequestsPerHost = 16 }).connectTimeout(12, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS)
            .apply { cacheDir?.let { cache(Cache(File(it, "http"), 48L shl 20)) } }.build()
    }
    val media: OkHttpClient by lazy { client.newBuilder().cache(null).readTimeout(20, TimeUnit.SECONDS).build() }

    fun request(url: String, headers: Map<String, String> = emptyMap(), body: String? = null) = Request.Builder().url(url)
        .header("User-Agent", APP).apply { headers.forEach { (k, v) -> header(k, v) }; body?.let { post(it.toRequestBody(JSON)) } }.build()
    private val JSON = "application/json".toMediaType()

    /** Reads [url] as text. A hiccup (refused for a moment, too many requests, a dropped line) is tried again. */
    suspend fun text(url: String, headers: Map<String, String> = emptyMap(), body: String? = null, tries: Int = 3, seconds: Long = 30): String {
        var wait = 350L
        repeat(tries - 1) {
            try { return once(url, headers, body, seconds) } catch (e: CancellationException) { throw e } catch (e: HttpError) {
                if (e.code != 403 && e.code != 429 && e.code < 500) throw e
            } catch (_: IOException) {}
            delay(wait); wait *= 3
        }
        return once(url, headers, body, seconds)
    }
    private val localServer by lazy { client.newBuilder().dns(Dns.SYSTEM).build() }
    private suspend fun once(url: String, headers: Map<String, String>, body: String?, seconds: Long): String {
        val req = request(url, headers, body)
        // The first server check happens before its address has been saved.
        val transport = if (req.url.encodedPath.endsWith("/rest/ping.view")) localServer else client
        return transport.fetch(req, seconds) { r -> if (!r.isSuccessful) throw HttpError(r.code, url); r.body.string() }
    }
    suspend fun json(url: String, headers: Map<String, String> = emptyMap(), body: String? = null, tries: Int = 3, seconds: Long = 30) = /* Never on the screen's thread: the answers are large. */ withContext(Dispatchers.Default) { json.parseToJsonElement(text(url, headers, body, tries, seconds)) }
    /** The address that a short link leads to. */
    suspend fun where(url: String): String = client.fetch(request(url, mapOf("User-Agent" to BROWSER))) { it.request.url.toString() }
    fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
