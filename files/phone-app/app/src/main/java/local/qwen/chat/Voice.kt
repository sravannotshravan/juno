package local.qwen.chat

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.*
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.*
import java.util.Locale

/** Talking to Qwen and hearing its answers. Speech is turned into text on the phone itself, never by an online service. */
class Voice(private val m: Model) {
    private val app get() = m.app; private val set get() = m.set
    var hearing by mutableStateOf(false); var loud by mutableFloatStateOf(0f); var note by mutableStateOf(""); var speaking by mutableStateOf(false)
    var aloud by mutableStateOf(set.getBoolean("aloud", false)); var handsFree by mutableStateOf(set.getBoolean("handsFree", false))
    private var ear: SpeechRecognizer? = null; private var mouth: TextToSpeech? = null; private var ready = false; private var next: String? = null; private var before = ""; private var talked: Pane? = null

    // Saves the choice to read answers aloud, or to send by itself after talking.
    fun choose(k: String, v: Boolean) { if (k == "aloud") { aloud = v; if (!v) hush() } else handsFree = v; set.edit().putBoolean(k, v).apply() }
    // Whether this phone can turn speech into text by itself, without the internet.
    fun can() = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(app)

    /** What this chat and the newest ones are about: their titles, and the names in what was just said. */
    private fun hints(p: Pane): ArrayList<String> { val o = LinkedHashSet<String>(); val said = p.bits.takeLast(12).filter { it.kind == "user" || it.kind == "text" }.joinToString(" \n") { it.text.take(3000) }
        Regex("\\b\\p{Lu}[\\p{L}\\d&'-]{2,}(?: \\p{Lu}[\\p{L}\\d&'-]+){0,2}").findAll(said).forEach { if (o.size < 60) o += it.value }; p.past.take(15).forEach { o += it.title.take(60) }; return ArrayList(o.take(80)) }
    /** Listens once. What you say appears in the message box as you speak. */
    fun listen(p: Pane) {
        hush(); note = ""; if (hearing) { ear?.stopListening(); return }
        if (Build.VERSION.SDK_INT < 31 || !can()) { note = "Your phone has no offline speech recognition. Get “Speech Recognition & Synthesis” from Google in the Play Store, or use the microphone on your keyboard."; return }
        val e = SpeechRecognizer.createOnDeviceSpeechRecognizer(app); ear = e; hearing = true; before = p.text.trim().let { if (it.isEmpty()) "" else "$it " }
        val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag()).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        if (Build.VERSION.SDK_INT >= 33) hints(p).let { if (it.isNotEmpty()) ask.putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, it) }  // so that a name from your chats isn't heard as something else. They stay on the phone
        e.setRecognitionListener(object : RecognitionListener {
            // Puts what was heard into the message box, after what was there.
            fun put(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }?.also { if (ear === e) p.text = before + it }
            // Shows words while you are still talking.
            override fun onPartialResults(b: Bundle?) { put(b) }
            // You are done talking: takes the final words, and sends them if that is wished.
            override fun onResults(b: Bundle?) { val t = put(b); if (ear !== e) return; stop(); if (t != null) { talked = p; if (handsFree) p.send() } }
            // Nothing was understood, or the microphone can't be used: says why.
            override fun onError(c: Int) { if (ear !== e) return; stop(); note = when (c) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't hear anything. Tap the microphone and try again."
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> { if (Build.VERSION.SDK_INT >= 33) try { SpeechRecognizer.createOnDeviceSpeechRecognizer(app).triggerModelDownload(ask) } catch (x: Exception) { }
                    "Your phone needs its offline speech pack for ${Locale.getDefault().displayLanguage}. It asks to download it now. Try again when that is done." }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Allow the microphone for Juno in your phone's settings."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The microphone is busy. Try again in a moment."; else -> "Your phone could not understand speech just now (error $c)." } }
            // How loud it is, for the moving ring around the microphone.
            override fun onRmsChanged(v: Float) { loud = (v / 10f).coerceIn(0f, 1f) }
            // onReadyForSpeech: Not needed here.
            // onBeginningOfSpeech: Not needed here.
            // onBufferReceived: Not needed here.
            // onEndOfSpeech: Not needed here.
            // onEvent: Not needed here.
            override fun onReadyForSpeech(b: Bundle?) {}; override fun onBeginningOfSpeech() {}; override fun onBufferReceived(b: ByteArray?) {}; override fun onEndOfSpeech() {}; override fun onEvent(t: Int, b: Bundle?) {}
        }); e.startListening(ask)
    }
    // Stops listening.
    private fun stop() { hearing = false; loud = 0f; ear?.destroy(); ear = null }

    /** A finished answer: read it if you want answers read. */
    fun answer(p: Pane) { val from = p.bits.indexOfLast { it.kind == "user" }; val t = p.bits.drop(from + 1).filter { it.kind == "text" }.joinToString("\n") { it.text }; if (aloud && t.isNotBlank()) say(t) }
    // Reads a text aloud, without its marks.
    fun say(t: String) { hush(); val s = plain(t); if (s.isEmpty()) return
        if (ready) speak(s) else { next = s; if (mouth == null) mouth = TextToSpeech(app) { r -> if (r != TextToSpeech.SUCCESS) { note = "Your phone could not start its voice."; mouth = null; next = null } else { ready = true
            // onStart: The voice has begun.
            // onDone: The last part was read.
            // onError: The voice failed.
            // onStop: The voice was stopped.
            mouth?.let { x -> x.setOnUtteranceProgressListener(object : UtteranceProgressListener() { override fun onStart(i: String?) { speaking = true }; override fun onDone(i: String?) { if (i == "last") speaking = false }; @Deprecated("") override fun onError(i: String?) { speaking = false }; override fun onStop(i: String?, b: Boolean) { speaking = false } })
                if (x.voice?.isNetworkConnectionRequired == true) x.voices?.firstOrNull { !it.isNetworkConnectionRequired && it.locale.language == Locale.getDefault().language }?.let { x.voice = it } }  // a voice that lives on the phone
            next?.let(::speak); next = null } } } }
    // Hands a long text to the voice in parts.
    private fun speak(s: String) { val parts = s.chunked(3500); parts.forEachIndexed { i, x -> mouth?.speak(x, TextToSpeech.QUEUE_ADD, null, if (i == parts.lastIndex) "last" else "part$i") }; speaking = true }
    // Stops reading aloud.
    fun hush() { next = null; if (speaking) mouth?.stop(); speaking = false }
    // Stops reading and listening.
    fun quiet() { hush(); if (hearing) stop(); note = "" }
    companion object { /** Without the marks and code that only make sense on the screen. */
        fun plain(t: String) = t.replace(Regex("(?s)```.*?(```|$)"), " (There is code in the answer.) ").replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1").replace(Regex("https?://\\S+"), "link").replace(Regex("(?m)^\\s*(#+|[-*•]) "), "").replace(Regex("[*`_|]"), "").trim() }
}
