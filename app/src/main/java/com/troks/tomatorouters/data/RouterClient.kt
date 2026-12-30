package com.troks.tomatorouters.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.troks.tomatorouters.BuildConfig
import okhttp3.ConnectionSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.InputStream
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.X509TrustManager

data class RouterConfig(
    val host: String,
    val port: Int,
    val https: Boolean,
    val username: String,
    val password: String,
    /** SHA-256 of the router's HTTPS certificate, pinned on first connection (trust on first use). */
    val pinnedCert: String? = null,
) {
    val baseUrl: String
        get() {
            val h = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host
            return "${if (https) "https" else "http"}://$h:$port"
        }
}

/** Error kinds; the UI turns them into text in the selected language. */
enum class Err {
    AUTH, NOT_TOMATO, HTTP, HTTPS, BAD_RESPONSE, BAD_MAC, BAD_SSID, BAD_WIFI_PASS, BAD_HOST, BAD_VALUE, IP_IN_USE,
    /** The connection broke while a change was being sent: it may or may not have been applied. */
    MAYBE_APPLIED,
}

class RouterException(val err: Err, val detail: String? = null) :
    IOException(err.name + (detail?.let { ": $it" } ?: ""))

/** Marks (as a suppressed exception) a request that failed before any of it left the phone. */
private class NotSent : IOException()

fun wasNotSent(e: Throwable) = e.suppressed.any { it is NotSent }

class CertChangedException(val seen: String) : IOException("certificate changed")

/**
 * Talks to the FreshTomato web UI (httpd):
 *  - HTTP Basic auth on every request
 *  - an anti-CSRF token ("http_id", looks like TIDxxxxxxxx) scraped from any .asp page,
 *    sent as `_http_id` on every POST
 *  - `shell.cgi` (Tools > System Commands) runs a shell command as root and returns
 *    `cmdresult = '<js-escaped output>';`
 */
/** Anything that can run a shell command on a router: the real one, or the demo. */
interface RouterShell {
    suspend fun shell(command: String): String

    /** A command that only reads (or is harmless to run twice), so it may be repeated if the connection breaks. */
    suspend fun read(command: String): String = shell(command)

    /** Sends a firmware image to upgrade.cgi (Administration > Upgrade); [onProgress] gets the bytes sent so far. */
    suspend fun uploadFirmware(
        fileName: String,
        size: Long,
        open: () -> InputStream,
        onProgress: (Long) -> Unit,
    ): UpgradeResult = throw UnsupportedOperationException()

    /** The router's web interface address, for opening its own pages in a browser. */
    val webUrl: String? get() = null
}

/**
 * [savedCookies] / [onCookies] let a caller keep the router session between runs (the background
 * log check): the router logs "login successful" once per session, so a kept session adds no log lines.
 */
class RouterClient(
    val config: RouterConfig,
    private val savedCookies: List<String> = emptyList(),
    private val onCookies: ((List<String>) -> Unit)? = null,
    /** Hard limit for a whole request (0 = none); background checks give up instead of hanging. */
    private val callTimeoutSeconds: Long = 0,
    /** How long to wait for the TCP connection (shorter when another address can be tried next). */
    private val connectTimeoutSeconds: Long = 8,
) : RouterShell {

    /** Fingerprint of the certificate the server presented (for HTTPS). */
    @Volatile
    var seenCertFingerprint: String? = null
        private set

    @Volatile
    private var httpId: String? = null

    private val http: OkHttpClient = buildClient()

    private fun buildClient(): OkHttpClient {
        val b = OkHttpClient.Builder()
            .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            // older routers only speak older TLS suites
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS, ConnectionSpec.CLEARTEXT))
            // FreshTomato logs "login successful" once per session cookie (tomato_gui_session);
            // without keeping it, every request would show up as a new login in the router's log.
            .cookieJar(SessionCookieJar(config.baseUrl, savedCookies, onCookies))
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Authorization", Credentials.basic(config.username, config.password, Charsets.UTF_8))
                        .header("Referer", config.baseUrl + "/")
                        .header("User-Agent", USER_AGENT)
                        .build()
                )
            }
        // runs once a connection is open, right before the request goes out on it
        b.addNetworkInterceptor { chain ->
            chain.request().tag(AtomicBoolean::class.java)?.set(true)
            chain.proceed(chain.request())
        }
        if (config.https) {
            // Routers use self-signed certificates, so instead of a CA check we pin the
            // certificate the first time and refuse any different one later.
            val tm = PinningTrustManager(config.pinnedCert) { seenCertFingerprint = it }
            val ctx = SSLContext.getInstance("TLS")
            ctx.init(null, arrayOf(tm), SecureRandom())
            b.sslSocketFactory(ctx.socketFactory, tm)
            b.hostnameVerifier { _, _ -> true } // the pin replaces hostname verification
        }
        return b.build()
    }

    /** Checks credentials and fetches the http_id token. */
    suspend fun connect(timeoutSeconds: Long = 0) = withContext(Dispatchers.IO) {
        val page = get("/status-overview.asp", timeoutSeconds)
        httpId = TID_REGEX.find(page)?.value
            ?: throw RouterException(Err.NOT_TOMATO)
    }

    /** Runs a shell command on the router and returns its output. */
    override suspend fun shell(command: String): String = withContext(Dispatchers.IO) {
        if (httpId == null) connect()
        try {
            runShell(command)
        } catch (e: RouterException) {
            if (e.err != Err.HTTP && e.err != Err.BAD_RESPONSE) throw e
            // token may have expired (router rebooted) - refresh once
            connect()
            runShell(command)
        }
    }

    private fun runShell(command: String): String {
        val body = FormBody.Builder()
            .add("action", "execute")
            .add("command", command)
            .add("_http_id", httpId ?: "")
            .build()
        val req = Request.Builder().url(config.baseUrl + "/shell.cgi").post(body).build()
        val text = execute(req)
        return parseCmdResult(text)
    }

    override val webUrl: String get() = config.baseUrl

    override suspend fun uploadFirmware(
        fileName: String,
        size: Long,
        open: () -> InputStream,
        onProgress: (Long) -> Unit,
    ): UpgradeResult = withContext(Dispatchers.IO) {
        connect() // a fresh token: the old one is gone if the router restarted since
        var uploaded = false
        val image = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = size
            override fun writeTo(sink: BufferedSink) {
                open().use { input ->
                    val buf = ByteArray(64 * 1024)
                    var sent = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        sink.write(buf, 0, n)
                        sent += n
                        onProgress(sent)
                    }
                    if (sent != size) throw IOException("file changed while uploading")
                }
                uploaded = true
            }
        }
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", fileName.replace("\"", ""), image)
            .build()
        // the router page's form.addIdAction() puts the token in the address, after ?_reset=
        // (always 0: the app never erases NVRAM, that stays on the router's own page)
        val url = "${config.baseUrl}/upgrade.cgi?_reset=0&_http_id=${httpId.orEmpty()}"
        // it answers only after storing, checking and preparing the image (stopping services: up to a minute)
        val slow = http.newBuilder().writeTimeout(120, TimeUnit.SECONDS).readTimeout(240, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS).retryOnConnectionFailure(false).build()
        try {
            slow.newCall(Request.Builder().url(url).post(body).build()).execute().use { r ->
                if (r.code == 401) throw RouterException(Err.AUTH)
                val text = r.body.string()
                if (!r.isSuccessful && !text.contains("resmsg")) throw RouterException(Err.HTTP, r.code.toString())
                parseUpgradeAnswer(text)
            }
        } catch (e: IOException) {
            if (e is RouterException || !uploaded) throw e
            UpgradeResult.NoAnswer
        }
    }

    private fun get(path: String, timeoutSeconds: Long = 0): String =
        execute(Request.Builder().url(config.baseUrl + path).get().build(), timeoutSeconds)

    /** Gives up on every request still running (the app moved to another address). */
    fun cancelAll() {
        http.dispatcher.cancelAll()
        http.connectionPool.evictAll()
    }

    /** Idle connections from a network the phone has left are useless. */
    fun dropIdleConnections() = http.connectionPool.evictAll()

    private fun execute(request: Request, timeoutSeconds: Long = 0): String {
        val sent = AtomicBoolean(false)
        val req = request.newBuilder().tag(AtomicBoolean::class.java, sent).build()
        try {
            val call = http.newCall(req)
            if (timeoutSeconds > 0) call.timeout().timeout(timeoutSeconds, TimeUnit.SECONDS)
            call.execute().use { r ->
                if (r.code == 401) throw RouterException(Err.AUTH)
                if (!r.isSuccessful) throw RouterException(Err.HTTP, r.code.toString())
                return r.body.string()
            }
        } catch (e: IOException) {
            if (!sent.get()) e.addSuppressed(NotSent())
            if (e !is SSLException) throw e
            val cause = generateSequence<Throwable>(e) { it.cause }.firstOrNull { it is CertChangedException }
            if (cause != null) throw cause as CertChangedException
            throw RouterException(Err.HTTPS, e.message ?: e.javaClass.simpleName).also { if (!sent.get()) it.addSuppressed(NotSent()) }
        }
    }

    companion object {
        /**
         * How a router answers without a password (its login prompt carries the router's name), to
         * recognize it before sending the password over plain HTTP; null when there's no such answer.
         */
        suspend fun signature(ep: Endpoint): String? = withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder().connectTimeout(4, TimeUnit.SECONDS).callTimeout(8, TimeUnit.SECONDS)
                    .followRedirects(false).build()
                val url = RouterConfig(ep.host, ep.port, ep.https, "", "").baseUrl + "/"
                client.newCall(Request.Builder().url(url).header("User-Agent", USER_AGENT).build()).execute().use { r ->
                    r.header("WWW-Authenticate")?.let { "${r.code}|${r.header("Server")}|$it" }
                }
            } catch (e: IOException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        }

        private val TID_REGEX = Regex("TID[0-9a-fA-F]{4,}")

        /** Lets the router (and its logs) tell the app apart from a web browser. */
        val USER_AGENT = "TroksTomatoRouterRemote/${BuildConfig.VERSION_NAME} (Android ${android.os.Build.VERSION.RELEASE})"

        fun parseCmdResult(text: String): String {
            val start = text.indexOf("cmdresult")
            if (start < 0) {
                if (text.contains("<html", ignoreCase = true)) throw RouterException(Err.BAD_RESPONSE)
                return text
            }
            val q = text.indexOf('\'', start)
            val end = text.lastIndexOf('\'')
            if (q < 0 || end <= q) return ""
            return unescapeJs(text.substring(q + 1, end))
        }

        fun unescapeJs(s: String): String {
            val sb = StringBuilder(s.length)
            var i = 0
            while (i < s.length) {
                val c = s[i]
                if (c != '\\' || i + 1 >= s.length) { sb.append(c); i++; continue }
                when (val n = s[i + 1]) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'x' -> {
                        val hex = s.substring(i + 2, minOf(i + 4, s.length))
                        val v = hex.toIntOrNull(16)
                        if (v != null && hex.length == 2) { if (v != 0x0d) sb.append(v.toChar()); i += 4 } else { sb.append(n); i += 2 }
                    }
                    'u' -> {
                        val hex = s.substring(i + 2, minOf(i + 6, s.length))
                        val v = hex.toIntOrNull(16)
                        if (v != null && hex.length == 4) { sb.append(v.toChar()); i += 6 } else { sb.append(n); i += 2 }
                    }
                    else -> { sb.append(n); i += 2 }
                }
            }
            return sb.toString()
        }

        /** Quotes a value for safe use inside a POSIX shell command. */
        fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"
    }
}

/** In-memory cookies for one router connection; dropped on logout with the client. */
private class SessionCookieJar(
    baseUrl: String,
    saved: List<String>,
    private val onChange: ((List<String>) -> Unit)?,
) : CookieJar {
    private val cookies = mutableMapOf<String, Cookie>()

    init {
        val url = baseUrl.toHttpUrlOrNull()
        if (url != null) saved.mapNotNull { Cookie.parse(url, it) }.forEach { cookies[it.name] = it }
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (c in cookies) {
            if (c.expiresAt <= System.currentTimeMillis()) this.cookies.remove(c.name) // Max-Age=0 = cleared
            else this.cookies[c.name] = c
        }
        if (cookies.isNotEmpty()) onChange?.invoke(this.cookies.values.map { it.toString() })
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        this.cookies.values.removeAll { it.expiresAt <= now }
        return this.cookies.values.filter { it.matches(url) }
    }
}

private class PinningTrustManager(
    private val expected: String?,
    private val onSeen: (String) -> Unit,
) : X509TrustManager {
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val leaf = chain?.firstOrNull() ?: throw CertificateException("no certificate")
        val fp = MessageDigest.getInstance("SHA-256").digest(leaf.encoded)
            .joinToString(":") { "%02X".format(it) }
        onSeen(fp)
        if (expected != null && !expected.equals(fp, ignoreCase = true)) {
            throw CertificateException(CertChangedException(fp))
        }
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
}
