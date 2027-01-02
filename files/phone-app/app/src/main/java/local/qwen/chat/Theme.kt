package local.qwen.chat

import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import org.json.*

// ---------- colours: ready-made themes, and colours of the user's own. app.js on the laptop holds the same ones ----------
/** Each theme has four colours for light and four for dark: the background, the user's bubbles, the star, and the buttons. Everything else follows from them. */
private val THEMES = listOf(listOf("juno", "Juno", "#edf2f0 #dce9e4 #e2980c #164048", "#0e2024 #24474b #ffb01f #f0b445"), listOf("ocean", "Ocean", "#eef3f9 #d5e4f5 #1f8fd6 #1b4b86", "#0c1a2b #1e3f66 #5cc1ff #7db8f5"), listOf("plum", "Plum", "#f5f0f7 #e6d8ee #b0529c #56296b", "#1c1124 #45265a #f08bd0 #cf9ae8"), listOf("forest", "Forest", "#f0f4ec #d9e7cf #c78a12 #2c5a34", "#111d14 #2a4a31 #e9c46a #93cf9c"),
    listOf("rose", "Rose", "#faf0f1 #f4d9de #d9576f #8c2f4b", "#24121a #57293a #ff8fa3 #f2a3b8"), listOf("sand", "Sand", "#f7f1e6 #ecdfc6 #cf6f2e #6b4423", "#1f1812 #4a3826 #ff9d5c #e5b583"), listOf("graphite", "Graphite", "#f2f3f4 #e0e3e6 #6b7a88 #2f373d", "#15181a #33393e #aab7c2 #d3dade"), listOf("midnight", "Midnight", "#eff0fb #dcdef8 #6a5cf0 #34308f", "#0a0a12 #26264a #a79bff #a79bff"))
private val PARTS = listOf("bg" to "Background", "me" to "Your bubbles", "gold" to "The star", "fill" to "Buttons")
// A colour from its #rrggbb, and back.
private fun of(h: String) = Color(0xFF000000 or h.drop(1).toLong(16))
// A colour as its number.
private fun name(c: Color) = "#%06x".format(c.toArgb() and 0xFFFFFF)
// Colours mixed, and how well one can be read on another.
private fun mix(a: Color, b: Color, k: Float) = Color(a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k, a.blue + (b.blue - a.blue) * k)
// How well one colour can be read on another.
private fun ratio(a: Color, b: Color): Float { val x = a.luminance(); val y = b.luminance(); return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f) }
// Moves a colour towards another one until it can be told apart from the background well enough.
private fun until(c: Color, to: Color, bg: Color, r: Float): Color { for (i in 0..20) { val x = mix(c, to, i / 20f); if (ratio(x, bg) >= r) return x }; return to }
private val INK = Color(0xFF0B1214)
// Dark or light writing on a colour, whichever is easier to read, with a touch of that colour.
private fun inkOn(bg: Color) = if (ratio(Color.White, bg) >= ratio(INK, bg)) mix(Color.White, bg, .06f) else mix(INK, bg, .1f)
/** All colours of the app from the four. */
class Paint4(val bg: Color, val me: Color, star: Color, button: Color) { val ink = inkOn(bg); val dark = ink.luminance() > bg.luminance(); private val to = if (dark) Color.White else Color.Black
    val up = mix(bg, Color.White, if (dark) .075f else .85f); val up2 = mix(bg, ink, if (dark) .07f else .06f); val fill = until(button, to, bg, 1.8f); val gold = until(star, to, bg, 1.8f); val soft = until(mix(ink, bg, .38f), to, bg, 4.6f); val line = mix(bg, ink, .14f); val blue = until(fill, to, up, 4.6f); val on = inkOn(fill); val meon = inkOn(me)
    /** The same as the app's own way to name colours. */
    fun scheme(): ColorScheme { val bad = until(if (dark) Color(0xFFFF9F8C) else Color(0xFFA8321F), to, bg, 4.5f)
        return (if (dark) darkColorScheme() else lightColorScheme()).copy(primary = fill, onPrimary = on, primaryContainer = me, onPrimaryContainer = meon, secondary = blue, onSecondary = inkOn(blue), secondaryContainer = me, onSecondaryContainer = meon, tertiary = blue, background = bg, onBackground = ink, surface = bg, onSurface = ink, onSurfaceVariant = soft, surfaceVariant = up2, outline = mix(bg, ink, .42f), outlineVariant = line, error = bad, onError = inkOn(bad),
            surfaceContainerLowest = mix(bg, if (dark) Color.Black else Color.White, if (dark) .25f else .9f), surfaceContainerLow = mix(bg, Color.White, if (dark) .03f else .5f), surfaceContainer = up2, surfaceContainerHigh = up, surfaceContainerHighest = mix(bg, ink, if (dark) .13f else .1f), surfaceTint = Color.Transparent) } }
/** What the user made their own. The laptop keeps it for both apps; the phone remembers the last state, so that it starts in the right colours. */
object Mine { var theme by mutableStateOf("juno"); var colors by mutableStateOf(mapOf<String, String>()); var look by mutableStateOf("auto"); var size by mutableFloatStateOf(1f); var talk by mutableStateOf(""); var commands by mutableStateOf(listOf<Pair<String, String>>()); private var set: SharedPreferences? = null
    // Starts with what was there last time.
    fun start(s: SharedPreferences) { if (set != null) return; set = s; s.getString("mine", null)?.let { try { take(JSONObject(it)) } catch (e: JSONException) { } } }
    /** Takes over what the laptop says. */
    fun take(o: JSONObject) { theme = o.optString("theme", "juno"); look = o.optString("look", "auto"); size = o.optDouble("size", 1.0).toFloat(); talk = o.optString("talk"); colors = o.optJSONObject("colors")?.let { c -> PARTS.map { it.first }.filter { Regex("#[0-9a-f]{6}").matches(c.optString(it)) }.associateWith { c.getString(it) } } ?: emptyMap()
        commands = o.optJSONArray("commands")?.objects()?.map { it.getString("name") to it.getString("text") } ?: emptyList(); set?.edit()?.putString("mine", o.toString())?.apply(); Model.live?.app?.let(::widgets) }
    // Nothing chosen: Juno's own colours, as they are in Look.kt.
    val plain get() = theme == "juno" && colors.isEmpty()
    // Whether the theme is shown with its dark side.
    fun night(system: Boolean) = look == "dark" || look == "auto" && system
    // The four colours that count now, or those of another theme.
    fun four(system: Boolean, t: String = theme, own: Map<String, String> = colors): Paint4 { val l = (THEMES.find { it[0] == t } ?: THEMES[0])[if (night(system)) 3 else 2].split(" "); val c = PARTS.mapIndexed { i, (k, _) -> of(own[k] ?: l[i]) }; return Paint4(c[0], c[1], c[2], c[3]) } }

/** The part of the settings where Juno is made one's own. */
@Composable fun Yours(m: Model) { val dark = isSystemInDarkTheme(); val soft = MaterialTheme.colorScheme.onSurfaceVariant; val small = MaterialTheme.typography.bodySmall; var bad by remember { mutableStateOf("") }; var paint by remember { mutableStateOf<String?>(null) }; var edit by remember { mutableStateOf<Int?>(null) }; var talk by remember { mutableStateOf(Mine.talk) }; var size by remember(Mine.size) { mutableFloatStateOf(Mine.size) }
    LaunchedEffect(Unit) { m.mine { bad = it }; talk = Mine.talk }; LaunchedEffect(Mine.talk) { talk = Mine.talk }
    // Sends one change to the laptop.
    val put = { k: String, v: Any -> bad = ""; m.mine(k to v) { bad = it } }; val head = @Composable { t: String -> Text(t, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium) }
    Text("Colours and commands are the same on the laptop.", color = soft, style = small)
    head("Widgets"); Text("For your home screen, in these colours: one to ask, talk and open things, and one to load models and see how busy the laptop is.", color = soft, style = small); val here = androidx.compose.ui.platform.LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilledTonalButton({ pin(here, AskWidget::class.java) }) { Text("Add Juno") }; FilledTonalButton({ pin(here, DeskWidget::class.java) }) { Text("Add my laptop") } }
    THEMES.chunked(4).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { r.forEach { t -> val p = Mine.four(dark, t[0], emptyMap()); val on = Mine.theme == t[0] && Mine.colors.isEmpty()
        Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).then(if (on) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier).clickable { bad = ""; m.mine("theme" to t[0], "colors" to JSONObject()) { bad = it } }.semantics(mergeDescendants = true) { selected = on; role = Role.RadioButton }.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(7.dp)).background(p.bg).border(1.dp, Color.Gray.copy(alpha = .28f), RoundedCornerShape(7.dp)).padding(7.dp)) { val bar = RoundedCornerShape(4.dp); Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.5f).height(11.dp).background(p.me, bar)); Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(.65f).height(11.dp).background(p.up, bar)); Star(16.dp, Modifier.align(Alignment.BottomStart), p.gold); Box(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.3f).height(11.dp).background(p.fill, bar)) }
            Text(t[1], Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1) } } } }
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 4.dp)) { listOf("auto" to "Auto", "light" to "Light", "dark" to "Dark").forEachIndexed { i, (k, n) -> SegmentedButton(Mine.look == k, { put("look", k) }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(n, maxLines = 1) } } }
    val now = Mine.four(dark); val of4 = mapOf("bg" to now.bg, "me" to now.me, "gold" to now.gold, "fill" to now.fill)
    PARTS.chunked(2).forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { (k, n) -> Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Change the colour") { paint = k }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(30.dp).background(of4.getValue(k), RoundedCornerShape(7.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp))); Spacer(Modifier.width(10.dp)); Text(n) } } } }
    if (Mine.colors.isNotEmpty()) OutlinedButton({ put("colors", JSONObject()) }) { Text("Back to the theme") }
    if ("bg" in Mine.colors) Text("Your background counts for both light and dark. Writing on it is ${if (now.dark) "light" else "dark"}, so that it can be read.", color = soft, style = small)
    head("Size of the text"); Slider(size, { size = it }, Modifier.semantics { contentDescription = "Size of the text" }, valueRange = .85f..1.5f, onValueChangeFinished = { put("size", Math.round(size * 20) / 20.0) }); Text("This is how large it will be.", fontSize = MaterialTheme.typography.bodyLarge.fontSize * (size / Mine.size))
    head("How Juno talks"); Text("In your own words. It changes the manner, not the rules: Juno still asks before anything that matters.", color = soft, style = small)
    OutlinedTextField(talk, { talk = it.take(1500) }, Modifier.fillMaxWidth(), minLines = 2, placeholder = { Text("For example: Be brief and direct.") }); if (talk.trim() != Mine.talk) Button({ put("talk", talk) }) { Text("Save") }
    head("Your own commands"); Text("Type / in the message box to use them, like the ones that are built in.", color = soft, style = small)
    // Sends the whole list of commands.
    val keep = { l: List<Pair<String, String>> -> put("commands", JSONArray(l.map { JSONObject().put("name", it.first).put("text", it.second) })) }
    Mine.commands.forEachIndexed { i, (n, t) -> Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f).clickable { edit = i }.padding(vertical = 6.dp)) { Text("/$n", style = MaterialTheme.typography.titleSmall); Text(t, color = soft, style = small, maxLines = 2, overflow = TextOverflow.Ellipsis) }; IconButton({ keep(Mine.commands.filterIndexed { j, _ -> j != i }) }) { Icon(R.drawable.ic_delete, "Remove /$n") } } }
    OutlinedButton({ edit = -1 }) { Text("Add a command") }; if (bad.isNotEmpty()) Text(bad, color = MaterialTheme.colorScheme.error)
    edit?.let { i -> val c = Mine.commands.getOrNull(i); var n by remember(i) { mutableStateOf(c?.first ?: "") }; var t by remember(i) { mutableStateOf(c?.second ?: "") }
        AlertDialog({ edit = null }, { TextButton({ keep(if (c == null) Mine.commands + (n to t) else Mine.commands.mapIndexed { j, x -> if (j == i) n to t else x }); edit = null }, enabled = n.isNotBlank() && t.isNotBlank()) { Text("Save") } }, dismissButton = { TextButton({ edit = null }) { Text("Cancel") } }, title = { Text(if (c == null) "A new command" else "Change the command") }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedTextField(n, { n = it }, label = { Text("Name, typed after the /") }, singleLine = true); OutlinedTextField(t, { t = it }, label = { Text("What it stands for") }, minLines = 3); Text("Words you type after the command are added at the end.", style = small, color = soft) } }) }
    paint?.let { k -> Picker(PARTS.first { it.first == k }.second, of4.getValue(k), { paint = null }) { c -> paint = null; put("colors", JSONObject((Mine.colors + (k to name(c))) as Map<*, *>)) } } }
/** Picks any colour: its shade, how strong and how bright it is, or its number. */
@Composable private fun Picker(title: String, was: Color, close: () -> Unit, done: (Color) -> Unit) { val h = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(was.toArgb(), it) } }; var hue by remember { mutableFloatStateOf(h[0]) }; var full by remember { mutableFloatStateOf(h[1]) }; var light by remember { mutableFloatStateOf(h[2]) }; val c = Color.hsv(hue.coerceIn(0f, 360f), full, light); var text by remember { mutableStateOf(name(was)) }
    val bar = @Composable { n: String, v: Float, top: Float, l: List<Color>, set: (Float) -> Unit -> Text(n, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelLarge); Box(contentAlignment = Alignment.Center) { Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Brush.horizontalGradient(l))); Slider(v, { set(it); text = name(Color.hsv(hue.coerceIn(0f, 360f), full, light)) }, Modifier.semantics { contentDescription = n }, valueRange = 0f..top, colors = SliderDefaults.colors(activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent)) } }
    AlertDialog(close, { TextButton({ done(c) }) { Text("Use it") } }, dismissButton = { TextButton(close) { Text("Cancel") } }, title = { Text(title) }, text = { Column { Box(Modifier.fillMaxWidth().height(56.dp).background(c, RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)))
        bar("Colour", hue, 360f, (0..6).map { Color.hsv(it * 60f, 1f, 1f) }) { hue = it }; bar("How strong", full, 1f, listOf(Color.hsv(hue, 0f, light), Color.hsv(hue, 1f, light))) { full = it }; bar("How bright", light, 1f, listOf(Color.Black, Color.hsv(hue, full, 1f))) { light = it }
        OutlinedTextField(text, { t -> text = t.take(7); if (Regex("#[0-9a-fA-F]{6}").matches(text)) { android.graphics.Color.colorToHSV(of(text).toArgb(), h); hue = h[0]; full = h[1]; light = h[2] } }, Modifier.padding(top = 10.dp), label = { Text("Number") }, singleLine = true) } }) }
