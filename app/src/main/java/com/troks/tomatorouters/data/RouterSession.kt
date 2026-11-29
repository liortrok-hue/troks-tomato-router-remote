package com.troks.tomatorouters.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.ConnectException

/** The network the phone uses now. [lan]: Wi-Fi, Ethernet or VPN, where a home address may work. */
data class PhoneNetwork(val id: Long, val lan: Boolean)

private fun phoneNetwork(network: Network, caps: NetworkCapabilities) = PhoneNetwork(network.networkHandle, caps.reachesLan())

/** null = no network at all. */
fun currentNetwork(ctx: Context): PhoneNetwork? {
    val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return null
    val n = cm.activeNetwork ?: return null
    return phoneNetwork(n, cm.getNetworkCapabilities(n) ?: return null)
}

/** The phone's network now and every time it changes (Wi-Fi to mobile data, another Wi-Fi...). */
fun networkChanges(ctx: Context): Flow<PhoneNetwork?> = callbackFlow {
    val cm = ctx.getSystemService(ConnectivityManager::class.java)
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(phoneNetwork(network, caps)) }
        override fun onLost(network: Network) { trySend(null) }
    }
    cm.registerDefaultNetworkCallback(callback)
    awaitClose { cm.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()

enum class LinkState { CONNECTED, RECONNECTING, LOST }

data class Link(
    val state: LinkState,
    /** The address in use (the last one that worked, when [state] isn't CONNECTED). */
    val via: Endpoint,
    /** Why it's lost. */
    val error: Exception? = null,
    /** Offer a button to switch to the home address (never done automatically, see [RouterSession]). */
    val offerHome: Boolean = false,
    /** Grows with every new connection, so screens know to load again. */
    val epoch: Int = 0,
)

/**
 * A connection to the router that survives leaving home: when the address in use stops answering,
 * or the phone moves to another network, it signs in again through whichever of the profile's
 * addresses works, and the screens keep using the same [RouterShell].
 *
 *  - [read]s are repeated on the new connection. Changes ([shell]) are repeated only when they
 *    certainly never left the phone; otherwise the router may have applied them already.
 *  - On another network, the home address may belong to somebody else's router (192.168.1.1 is
 *    everywhere). It's used by itself only if it proves to be the same router first: by its pinned
 *    certificate (HTTPS), or by how it answers without a password (HTTP, see [RouterClient.signature]).
 *    Going from the external address back home is automatic only over HTTPS, since an HTTP answer
 *    can be imitated.
 *  - A refusal (wrong password, changed certificate) is not repeated until the network changes or
 *    the user asks.
 */
class RouterSession(
    private val ctx: Context,
    private val store: SecureStore,
    private val login: SavedLogin,
    client: RouterClient,
    via: Endpoint,
) : RouterShell {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()

    @Volatile private var client = client
    /** The network [client] was opened on. */
    @Volatile private var openedOn: PhoneNetwork? = currentNetwork(ctx)
    private var job: Job? = null
    @Volatile private var lastTry = 0L
    /** The network it was lost on. */
    @Volatile private var lostOn: Long? = null
    /** How the router answers at the home address without a password; null = not known. */
    @Volatile private var homeSignature: String? = null

    private val _link = MutableStateFlow(Link(LinkState.CONNECTED, via))
    val link: StateFlow<Link> = _link.asStateFlow()

    init { learnHome(via) }

    val hasExternal get() = cleanHost(login.remoteHost).isNotEmpty()

    fun close() = scope.cancel()

    override suspend fun shell(command: String): String = run(repeat = false, command)
    override suspend fun read(command: String): String = run(repeat = true, command)

    private suspend fun run(repeat: Boolean, command: String): String {
        val c = ready()
        try {
            return c.shell(command)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            scope.ensureActive()
            // an answer from the router itself ("wrong password"...), not a lost connection
            if (!isLinkLoss(e) && openedOn?.id == currentNetwork(ctx)?.id) {
                if (e is CertChangedException || (e is RouterException && e.err == Err.AUTH)) refused(c, e)
                throw e
            }
            currentCoroutineContext().ensureActive()
            reconnect(c).join()
            if (!repeat && !wasNotSent(e)) throw RouterException(Err.MAYBE_APPLIED)
            val l = link.value
            if (l.state != LinkState.CONNECTED) throw l.error ?: e
            return client.shell(command)
        }
    }

    private fun running(): Job? = synchronized(lock) { job }

    /** The client to use, after waiting for a reconnection in progress or trying one when lost. */
    private suspend fun ready(): RouterClient {
        scope.ensureActive()
        running()?.join()
        val l = link.value
        if (l.state == LinkState.LOST) {
            val error = l.error ?: ConnectException()
            if (!isLinkLoss(error) || System.nanoTime() - lastTry < RETRY_NS) throw error
            reconnect(client).join()
            link.value.let { if (it.state != LinkState.CONNECTED) throw it.error ?: error }
        }
        return client
    }

    /** Starts signing in again (or returns the attempt already running), unless [failed] was already replaced. */
    private fun reconnect(failed: RouterClient): Job = synchronized(lock) {
        job?.takeIf { it.isActive }?.let { return it }
        if (client !== failed) return Job().apply { complete() }
        _link.update { it.copy(state = LinkState.RECONNECTING) }
        scope.launch { attempt() }.also { job = it }
    }

    /** The router doesn't accept the sign-in any more: say so, and stop asking until the user does. */
    private fun refused(c: RouterClient, e: Exception) = synchronized(lock) {
        if (client !== c || job?.isActive == true) return
        lostOn = openedOn?.id
        _link.update { it.copy(state = LinkState.LOST, error = e, offerHome = false) }
    }

    private suspend fun attempt() {
        val net = currentNetwork(ctx)
        val moved = net?.id != openedOn?.id
        val failures = mutableListOf<Pair<Endpoint, Exception>>()
        var homeSkipped = false
        if (net != null) {
            val eps = plan(moved)
            for ((i, ep) in eps.withIndex()) {
                if (moved && !ep.remote && !isMyRouter(ep)) { homeSkipped = true; continue }
                try {
                    swap(open(ep, hasFallback = i < eps.lastIndex), ep, net)
                    return
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    scope.ensureActive()
                    failures += ep to e
                    // same network, so it is the router that said no: don't hide it behind another address
                    if (!moved && !isLinkLoss(e)) break
                }
            }
        }
        // on another network, a "no" from the home address only means this isn't home
        val told = failures.filter { it.first.remote || !moved || !hasExternal }.ifEmpty { failures }
        val error = told.firstOrNull { !isLinkLoss(it.second) }?.second ?: told.lastOrNull()?.second ?: ConnectException()
        lastTry = System.nanoTime()
        lostOn = net?.id
        _link.update { it.copy(state = LinkState.LOST, error = error, offerHome = homeSkipped && net?.lan == true) }
    }

    /** The addresses to try, in order. */
    private fun plan(moved: Boolean): List<Endpoint> {
        val eps = login.endpoints(ctx)
        if (!link.value.via.remote || eps.size < 2) return eps
        val home = eps.first { !it.remote }
        return when {
            !home.https -> eps.filter { it.remote }
            moved -> eps
            else -> eps.reversed()
        }
    }

    /** Safe to send the password to the home address on a network that may not be home? */
    private suspend fun isMyRouter(ep: Endpoint): Boolean =
        if (ep.https) store.certPin(ep.host, ep.port) != null // the certificate is checked before the password is sent
        else homeSignature?.let { it == RouterClient.signature(ep) } == true

    private suspend fun open(ep: Endpoint, hasFallback: Boolean): RouterClient {
        val pin = store.certPin(ep.host, ep.port)
        val cfg = RouterConfig(ep.host, ep.port, ep.https, login.username.trim(), login.password, pin)
        // mobile data can be slow to start: the external address always gets the full wait
        val c = RouterClient(cfg, connectTimeoutSeconds = connectTimeoutFor(hasFallback && !ep.remote))
        c.connect(timeoutSeconds = 15)
        if (ep.https && pin == null) store.setCertPin(ep.host, ep.port, c.seenCertFingerprint)
        return c
    }

    private fun swap(c: RouterClient, ep: Endpoint, net: PhoneNetwork?) {
        scope.ensureActive()
        val old = client
        client = c
        openedOn = net
        _link.update { Link(LinkState.CONNECTED, ep, epoch = it.epoch + 1) }
        learnHome(ep)
        // requests still waiting on the old address would hang for up to 90 seconds
        scope.launch { delay(5000); old.cancelAll() }
    }

    private fun learnHome(ep: Endpoint) {
        if (ep.remote || ep.https) return
        scope.launch { RouterClient.signature(ep)?.let { homeSignature = it } }
    }

    /** Call with every change of the phone's network while the app is on screen. */
    fun onNetwork(net: PhoneNetwork?) {
        if (net == null) return
        scope.launch {
            running()?.join()
            val l = link.value
            val moved = net.id != openedOn?.id
            when {
                // a refusal is not repeated on the same network
                l.state == LinkState.LOST -> if (net.id != lostOn || isLinkLoss(l.error ?: ConnectException())) reconnect(client).join()
                !moved -> Unit
                !l.via.remote -> reconnect(client).join()
                else -> {
                    // through the external address, on a new network: maybe back home
                    openedOn = net
                    client.dropIdleConnections()
                    val home = login.endpoints(ctx).firstOrNull { !it.remote }
                    if (home == null || !net.lan) {
                        dismissHome()
                    } else if (!home.https || store.certPin(home.host, home.port) == null) {
                        _link.update { it.copy(offerHome = true) }
                    } else {
                        val old = client
                        val c = try {
                            open(home, hasFallback = true)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            null // not home
                        }
                        if (c != null && client === old && currentNetwork(ctx)?.id == net.id) swap(c, home, net)
                    }
                }
            }
        }
    }

    /** The user asked to try again now. */
    fun retry() { reconnect(client) }

    /** The user asked to use the home address. Throws when it doesn't work. */
    suspend fun goHome() {
        running()?.join()
        val home = Endpoint(cleanHost(login.host), login.port, login.https, remote = false)
        val net = currentNetwork(ctx)
        swap(open(home, hasFallback = false), home, net)
    }

    fun dismissHome() = _link.update { it.copy(offerHome = false) }

    private companion object {
        /** While lost, screens that keep polling start a new attempt at most this often. */
        const val RETRY_NS = 5_000_000_000L
    }
}

/** The connection broke (a TLS connection that breaks in the middle is reported as [Err.HTTPS]). */
private fun isLinkLoss(e: Throwable) = isNetworkError(e) || (e is RouterException && e.err == Err.HTTPS)
