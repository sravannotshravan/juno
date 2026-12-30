package local.qwen.chat

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import computer.iroh.*
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey as AesKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/** Small private store. Everything is encrypted with a key that never leaves the phone's secure hardware. */
class Store(c: Context) {
    private val p = c.getSharedPreferences("chat-link", Context.MODE_PRIVATE)
    // The key that locks everything saved here. It lives in the phone's secure hardware and can't be read out.
    private fun key(): AesKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("chat-link", null) as? AesKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("chat-link", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
            generateKey()
        }
    }
    // Saves something encrypted, or deletes it.
    operator fun set(n: String, v: String?) {
        if (v == null) { p.edit().remove(n).apply(); return }
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        p.edit().putString(n, Base64.encodeToString(c.iv + c.doFinal(v.toByteArray()), Base64.NO_WRAP)).apply()
    }
    // Reads something and decrypts it. None if that isn't possible.
    operator fun get(n: String): String? = try {
        p.getString(n, null)?.let { val b = Base64.decode(it, Base64.NO_WRAP)
            String(Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b, 0, 12)) }.doFinal(b, 12, b.size - 12)) }
    } catch (e: Exception) { null }
}

class LinkError(m: String, val unpaired: Boolean = false) : Exception(m)

/** The encrypted connection to the laptop. The laptop's key is pinned when pairing, so nobody else can stand in for it. */
class Link(private val context: Context, val store: Store) {
    private val alpn = "qwen-chat/1".toByteArray()
    private val lock = Mutex()
    private var ep: Endpoint? = null
    private var conn: Connection? = null
    val route = MutableStateFlow("")
    val laptop get() = store["laptop"]

    // This phone's end of the link, with a key of its own that is made at the first start.
    private suspend fun endpoint(): Endpoint = ep ?: run {
        IrohAndroid.installAndroidContext(context.applicationContext)
        val k = store["key"]?.let { Base64.decode(it, Base64.NO_WRAP) } ?: SecretKey.generate().toBytes().also { store["key"] = Base64.encodeToString(it, Base64.NO_WRAP) }
        Endpoint.bind(EndpointOptions(preset = presetN0(), secretKey = k)).also { ep = it }
    }

    // The open connection to the laptop, or a new one. Only one is opened at a time.
    private suspend fun connection(id: String, relay: String?): Connection = lock.withLock {
        conn?.takeIf { it.closeReason() == null }?.let { return it }
        route.value = ""
        val e = endpoint()
        try { withTimeout(25_000) { e.connect(EndpointAddr(EndpointId.fromString(id), relay, emptyList()), alpn) }.also { conn = it } }
        catch (x: TimeoutCancellationException) { throw LinkError("Can't reach your laptop. Check that it is on, awake and online.") }
        catch (x: IrohException) { throw LinkError("Can't reach your laptop. Check that it is on, awake and online.") }
    }

    // Notes whether the connection is direct or goes through a helper server.
    fun seeRoute() { route.value = try { conn?.takeIf { it.closeReason() == null }?.paths()?.firstOrNull { it.isSelected }?.let { if (it.isRelay) "Encrypted, through a helper server" else "Encrypted, direct to your laptop" } ?: "" } catch (e: Exception) { "" } }
    // Hangs up.
    fun drop() { val c = conn; conn = null; try { c?.close(0L, "bye".toByteArray()) } catch (e: Exception) { } }
    // Tells the link that the phone changed networks.
    suspend fun networkChanged() { try { ep?.networkChange() } catch (e: CancellationException) { throw e } catch (e: Throwable) { } }  // it only hurries the reconnecting: if it fails, the next request connects anew

    /** Sends one request and passes on each event. Safe to repeat: a send carries a one-time number the laptop checks. */
    fun call(op: String, vararg q: Pair<String, Any?>, to: Pair<String, String?>? = null): Flow<JSONObject> = flow {
        val (id, relay) = to ?: ((laptop ?: throw LinkError("Pair with your laptop first.", true)) to store["relay"])
        val slow = op in setOf("hub", "hub_files", "model_do", "screenshot")  // looking around on Hugging Face and unloading take their time
        val body = JSONObject().apply { q.forEach { (k, v) -> put(k, v) }; put("op", op) }.toString().toByteArray()
        var got = false
        for (attempt in 0..1) {
            val c = connection(id, relay)
            try {
                val s = withTimeout(10_000) { c.openBi() }; val send = s.send(); val recv = s.recv()
                withTimeout(90_000) { send.writeAll(body); send.finish() }
                val line = ByteArrayOutputStream(); var done = false
                while (true) {
                    val b = withTimeout(if (slow) 360_000 else if (op == "watch") 100_000 else 45_000) { recv.read(65536u) }
                    if (b.isEmpty()) break
                    for (x in b) if (x == '\n'.code.toByte()) {
                        val e = JSONObject(line.toString("UTF-8")); line.reset(); got = true
                        if (e.getString("t") == "error") throw LinkError(e.getString("v"), !e.optBoolean("paired", true) && op != "pair")
                        if (e.getString("t") == "ok") done = true
                        emit(e)
                    } else line.write(x.toInt())
                }
                if (!done) throw LinkError("The connection was cut off.")
                seeRoute(); return@flow
            } catch (x: Exception) {
                if (x is LinkError && got) throw x
                if (x is CancellationException && x !is TimeoutCancellationException) throw x
                val why = c.closeReason() ?: ""; drop()
                if ("not paired" in why || "removed" in why) throw LinkError(if (op == "pair") "This code has expired. Show a new one on the laptop." else "This phone is no longer paired with your laptop.", op != "pair")
                if (got || attempt == 1 || slow && x is TimeoutCancellationException) throw LinkError("Lost the connection to your laptop. Try again.")
            }
        }
    }.flowOn(Dispatchers.IO)

    // Pairs with the laptop: reads the code, sends its secret, and keeps the laptop's key.
    suspend fun pair(code: String, name: String) {
        val p = code.trim().split("|")
        if (p.size != 4 || p[0] != "QWENCHAT1") throw LinkError("That isn't a Juno code.")
        drop(); val relay = p[3].ifEmpty { null }
        val r = call("pair", "secret" to p[2], "name" to name, to = p[1] to relay).last()
        store["relay"] = relay; store["name"] = r.optString("laptop", "your laptop"); store["laptop"] = p[1]
    }
    // Forgets the laptop.
    fun forget() { drop(); store["laptop"] = null; store["relay"] = null; store["vault"] = null }
}
