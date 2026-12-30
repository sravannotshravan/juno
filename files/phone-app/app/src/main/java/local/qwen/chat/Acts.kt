package local.qwen.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

// ---------- what it is doing, drawn small: the star browses, points, reads, writes, remembers and codes. app.js on the laptop draws the same ----------
private val NAMES = mapOf("load" to "Loading the model", "hear" to "Listening", "find" to "Searching your files", "chart" to "Drawing a chart", "down" to "Downloading a model", "shell" to "Working in the shell", "web" to "Browsing the web", "computer" to "Using your computer", "read" to "Reading", "write" to "Writing", "remember" to "Remembering", "code" to "Coding", "wait" to "Waiting", "ask" to "Juno has a question", "paint" to "Making a picture", "repaint" to "Changing the picture", "film" to "Making a video", "mail" to "Looking at your mail", "draft" to "Writing an email", "send" to "Sending the email", "back" to "Not sent", "clock" to "Planning", "private" to "Private chat", "nomem" to "Memories", "nolesson" to "Lessons", "offline" to "Searching online", "nofiles" to "Files and commands", "noscreen" to "Desktop", "nomail" to "Mail", "all" to "Everything", "gone" to "Delete when I leave", "done" to "Done")
private const val PI_ = Math.PI.toFloat(); private const val TAU = 2 * PI_; private val PENS = floatArrayOf(50f, 60f, 36f, 56f, 44f)
// Lets a number from 0 to 1 start and end gently.
private fun soft(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
/** Where the star of a scene is. */
private class At(val x: Float, val y: Float, val size: Float, val turn: Float, val seen: Float = 1f, val behind: Boolean = false)
/** What flies behind the globe: as it is beside it, and faint through it. */
private fun DrawScope.behind(beside: DrawScope.() -> Unit, through: DrawScope.() -> Unit) { val globe = Path().apply { addOval(Rect(Offset.Zero, 25f)) }; clipPath(globe, ClipOp.Difference) { beside() }; clipPath(globe) { through() } }
/** One picture of a scene, with its middle at 0,0. t: seconds. a: how much of it is there. far: how far the work is, 0 to 1, if that is known. */
private fun DrawScope.draws(kind: String, t: Float, a: Float, ink: Color, gold: Color, far: Float = 0f): At {
    // A colour that is as strong as the scene is visible now.
    fun c(col: Color, al: Float) = col.copy(alpha = (al * a).coerceIn(0f, 1f))
    // Draws a line with round ends.
    fun line(col: Color, al: Float, w: Float, x: Float, y: Float, x2: Float, y2: Float) = drawLine(c(col, al), Offset(x, y), Offset(x2, y2), w, StrokeCap.Round)
    // Draws a box, filled or only its outline.
    fun box(col: Color, al: Float, w: Float?, x: Float, y: Float, bw: Float, bh: Float, r: Float) = drawRoundRect(c(col, al), Offset(x, y), Size(bw, bh), CornerRadius(r), if (w == null) Fill else Stroke(w))
    when (kind) {
        "web" -> { val r = 25f; val spin = t * .55f; drawCircle(c(ink, .55f), r, Offset.Zero, style = Stroke(1.8f))  // a turning globe, and the star flies around it
            val lat = Path(); for (y in listOf(-11f, 0f, 11f)) { val x = sqrt(r * r - y * y); lat.moveTo(-x, y); lat.quadraticTo(0f, y + 5, x, y) }; drawPath(lat, c(ink, .26f), style = Stroke(1.3f, cap = StrokeCap.Round))
            for (i in 0..3) { val f = ((i / 4f + spin / PI_) % 1f) * PI_; val x = cos(f) * r; drawArc(c(ink, .34f * sin(f).coerceAtLeast(0f).pow(.7f)), if (x > 0) -90f else 90f, 180f, false, Offset(-abs(x), -r), Size(2 * abs(x), 2 * r), style = Stroke(1.3f)) }
            // A place on the star's way around the globe, and whether that is in front or behind.
            fun at(f: Float): FloatArray { val x = cos(f) * 43; val y = sin(f) * 14; return floatArrayOf(x * .95f + y * .3f, y * .95f - x * .3f, sin(f)) }
            // How thick the tail of the star is at this point.
            val f = t * 1.7f; val p = List(31) { at(f - it * .05f) }; fun wide(k: Int) = 1.7f * (1 - k / 30f).coerceAtLeast(0f).pow(.8f)
            // ribbon: Draws the tail of the star in one piece.
            // side: One edge of that tail.
            fun ribbon(from: Int, to: Int, al: Float) { val o = Path(); fun side(k: Int, d: Float, first: Boolean) { val a0 = p[max(0, k - 1)]; val b0 = p[min(30, k + 1)]; val l = hypot(a0[0] - b0[0], a0[1] - b0[1]).coerceAtLeast(.001f); val x = p[k][0] + d * wide(k) * (a0[1] - b0[1]) / l; val y = p[k][1] - d * wide(k) * (a0[0] - b0[0]) / l; if (first) o.moveTo(x, y) else o.lineTo(x, y) }
                for (k in from..to) side(k, 1f, k == from); for (k in to downTo from) side(k, -1f, false); o.close(); drawPath(o, c(gold, al)) }  // one piece, so that no joints show
            var k = 0; while (k < 30) { var e = k; while (e < 30 && (p[e + 1][2] < 0) == (p[k][2] < 0)) e++; val to = min(30, e + 1); val from = k; if (p[k][2] < 0) behind({ ribbon(from, to, .8f) }, { ribbon(from, to, .22f) }) else ribbon(from, to, .8f); k = to }
            return At(p[0][0], p[0][1], 9 + p[0][2] * 1.6f, t * 1.2f, 1f, p[0][2] < 0) }
        "computer" -> { box(ink, .55f, 1.8f, -37f, -31f, 74f, 49f, 5f); line(ink, .55f, 1.8f, -11f, 27f, 11f, 27f); line(ink, .55f, 1.8f, 0f, 18f, 0f, 27f)  // a screen, and the star is the pointer that clicks
            val ps = listOf(-22f to -14f, 18f to -10f, 4f to 7f); val bs = listOf(floatArrayOf(-30f, -20f, 16f, 12f), floatArrayOf(5f, -20f, 25f, 20f), floatArrayOf(-9f, 3f, 26f, 8f)); val u = t / 1.25f; val i = floor(u).toInt() % 3; val f = u - floor(u)
            bs.forEachIndexed { k, b -> box(ink, .15f, null, b[0], b[1], b[2], b[3], 3f); val on = if (k == i) soft((f - .56f) / .1f) else if (k == (i + 2) % 3) 1 - soft(f / .3f) else 0f; if (on > 0) box(gold, .62f * on, null, b[0], b[1], b[2], b[3], 3f) }
            val g = soft(f / .5f); val (x0, y0) = ps[(i + 2) % 3]; val (x1, y1) = ps[i]; val tap = sin(soft((f - .5f) / .18f) * PI_); val k = (f - .56f) / .4f; if (k > 0 && k < 1) drawCircle(c(gold, .8f * (1 - k)), 6 + 13 * soft(k), Offset(x1, y1), style = Stroke(2 * (1 - k) + .4f))
            return At(x0 + (x1 - x0) * g, y0 + (y1 - y0) * g - sin(g * PI_) * 7, 9.5f - tap * 3, (g + i) * PI_ / 2) }
        "write", "read" -> { val w = kind == "write"; val u = t / (if (w) 1.15f else .9f); val n = floor(u).toInt(); val f = u - n; val go = if (w) soft(f / .74f) * .5f + min(1f, f / .74f) * .5f else soft(f / .74f); val back = soft((f - .74f) / .26f)
            // How long a line of the text is.
            fun len(k: Int) = PENS[Math.floorMod(k, 5)] * 1.25f
            val l = -36f  // lines appear behind the star, or are there and light up under it
            for (k in n - 3..n + (if (w) 0 else 3)) { val y = (k - n - back) * 13 + 6; val e = l + len(k); val edge = min(soft((y + 35) / 12), soft((35 - y) / 12)); val now = k == n; if (!w || !now) line(ink, .3f * edge, 4f, l, y, e, y) else if (back > 0) line(ink, .3f * edge * back, 4f, l, y, e, y)
                if (now || k == n - 1 && !w) { val x = if (now) l + len(k) * go else e; val al = if (now) 1 - back * (if (w) .7f else .5f) else .5f * (1 - soft(f / .5f)); if (x > l + .5f && al > 0) line(gold, al * edge * .95f, 4f, l, y, x, y) } }
            return At((l + len(n) * go) * (1 - back) + l * back + 7 * (1 - back), 6 - (if (w) 4 + (if (f < .74f) abs(sin(t * 13)) * 1.6f else 0f) else 0f) - sin(back * PI_) * 5, 8.5f, (go + back) * PI_ / 2) }
        "remember" -> { (0..5).map { i -> val f = -t * .62f + i * TAU / 6; cos(f) * 43 to sin(f) }.sortedBy { it.second }.forEach { (x, z) -> val s = .62f + .3f * (z + 1) / 1.35f; val on = soft((z - .72f) / .26f); val y = 9 + z * 12 - on * 3; val w = 22 * s; val h = 16 * s  // earlier cards come round from behind, and the one in front lights up
                box(ink, .16f + .3f * (z + 1) / 2, 1.5f, x - w / 2, y - h / 2, w, h, 3 * s); if (on > 0) { box(gold, on * .95f, 1.8f, x - w / 2, y - h / 2, w, h, 3 * s); box(gold, on * .16f, null, x - w / 2, y - h / 2, w, h, 3 * s) }
                for ((q, e) in listOf(-.17f to .3f, .17f to .1f)) line(if (on > .5f) gold else ink, (.14f + .3f * (z + 1) / 2) * (1 + on * .8f), 1.6f * s, x - w * .3f, y + h * q, x + w * e, y + h * q)
                if (on > 0) for (k in 0..2) { val g = (t * 1.1f + k / 3f) % 1f; val e = soft(g); drawCircle(c(gold, on * sin(g * PI_) * .9f), 1.7f, Offset(x * (1 - e), (y - h / 2) * (1 - e) - 17 * e)) } }
            return At(0f, -18f, 11 + sin(t * 2.6f) * .9f, -t * .8f) }
        "ask" -> { val u = t / 3.6f; val f = u - floor(u); val p = soft(f / .3f); val e = soft((f - .84f) / .16f); val line = Path().apply { moveTo(-11f, -15f); cubicTo(-11f, -30f, 12f, -31f, 12f, -15.5f); cubicTo(12f, -5f, 0f, -5f, 0f, 6.5f) }; val m = PathMeasure().apply { setPath(line, false) }  // a question mark draws itself, and the star is its dot
            if (p > e) drawPath(Path().also { m.getSegment(m.length * e, m.length * p, it, true) }, c(ink, .78f), style = Stroke(5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val hop = sin(((f - .27f) / .2f).coerceIn(0f, 1f) * PI_); return At(0f, 21f - hop * 4, 8.6f + hop * 2.4f, t * 1.5f) }
        "paint", "repaint" -> { val all = kind == "paint"; val w0 = 76f; val h0 = 56f; val x0 = -38f; val y0 = -29f; val u = (t / (if (all) 5.4f else 4f)) % 1f; val known = far > 0  // a picture: rows of paint uncover hills and a sky, and the star becomes the sun. Changing one: only the hill in front is painted over
            val g = if (known) min(1f, far / .97f) else min(1f, u / .66f); val end = if (known) soft((far - .97f) / .03f) else soft((u - .67f) / .13f); val gone = if (known) 1f else 1 - soft((u - .93f) / .07f); val come = if (known) 1f else soft(u / .05f)
            val back = Path().apply { moveTo(x0, 4f); cubicTo(-24f, -14f, -12f, -9f, 0f, 2f); cubicTo(12f, -9f, 22f, -7f, 38f, 6f); lineTo(38f, 30f); lineTo(x0, 30f); close() }; val near = Path().apply { moveTo(x0, 17f); cubicTo(-20f, 6f, -4f, 9f, 8f, 15f); cubicTo(20f, 20f, 30f, 17f, 38f, 12f); lineTo(38f, 30f); lineTo(x0, 30f); close() }
            box(ink, .55f, 1.8f, x0, y0, w0, h0, 5f); var x = 0f; var y = 0f; val inside = Path().apply { addRoundRect(RoundRect(x0 + 1, y0 + 1, x0 + w0 - 1, y0 + h0 - 1, CornerRadius(4f))) }
            clipPath(inside) {
                if (all) { val q = min(3.999f, g * 4); val r = floor(q).toInt(); val rh = h0 / 4; val right = r % 2 == 0; val w = (w0 + 8) * (q - r); x = if (right) x0 - 4 + w else x0 + w0 + 4 - w; y = y0 + rh * (r + .5f)
                    val wet = Path().apply { if (g >= 1) addRect(Rect(x0, y0, x0 + w0, y0 + h0)) else { if (r > 0) addRect(Rect(x0, y0, x0 + w0, y0 + rh * r)); if (w > 1) { val l = if (right) x0 - 12 else x - 7; addRoundRect(RoundRect(l, y0 + rh * r - .5f, l + w + 19, y0 + rh * (r + 1) + .5f, CornerRadius(7f))) } } }
                    clipPath(wet) { drawRect(c(gold, .17f * gone), Offset(x0, y0), Size(w0, h0)); drawPath(back, c(ink, .26f * gone)); drawPath(near, c(ink, .55f * gone)) }; x = x.coerceIn(x0 + 5, x0 + w0 - 5); y += sin(t * 9) * 2.2f }
                else { drawRect(c(ink, .07f), Offset(x0, y0), Size(w0, h0)); drawPath(back, c(ink, .24f)); drawPath(near, c(ink, .5f)); drawCircle(c(gold, .8f), 5.5f, Offset(17f, -14f)); x = x0 + 5 + (w0 - 10) * g; y = 20 + sin(t * 8) * 4.5f
                    clipRect(x0, y0, if (g >= 1) x0 + w0 else x + 1, y0 + h0) { drawPath(near, c(gold, .85f * gone)) } } }
            val sx = if (all) 17f else -14f; val sy = if (all) -14f else -17f; val px = x + (sx - x) * end; val py = y + (sy - y) * end - sin(end * PI_) * 6
            return At(sx + (px - sx) * come, sy + (py - sy) * come, 8.5f + end * (if (all) 2.5f else 1f), t * (1.1f - end * .4f)) }
        // How visible something is near the edge of the film strip.
        "film" -> { val gap = 31f; val u = t / 1.15f; val n = floor(u).toInt(); val f = u - n; val go = soft(f / .5f); val back = soft((f - .52f) / .46f); val move = gap * back; fun edge(x: Float) = soft((60 - abs(x)) / 16)  // a film strip: the star lights one picture after the other, and in them something hops along
            for (k in -3..4) { val x = k * gap - move; val e = edge(x); if (e <= 0) continue; val on = if (k <= 0) 1f else if (k == 1) soft((f - .3f) / .2f) else 0f; val w = gap - 5; box(ink, .5f * e, 1.6f, x - w / 2, -15f, w, 30f, 3f); if (on > 0) box(gold, .22f * on * e, null, x - w / 2, -15f, w, 30f, 3f)
                val st = Math.floorMod(n + k, 5); val lit = on > .5f; val al = if (k == 0 && go <= 0) 0f else if (lit) .95f * (if (k == 0) go else if (k == 1) 0f else 1f) else .3f; drawCircle(c(if (lit) gold else ink, al * e), 2.6f, Offset(x - 8 + st * 4, 8 - abs(sin(st / 4f * PI_)) * 16)); line(ink, .3f * e, 1.4f, x - 9, 11.5f, x + 9, 11.5f) }
            for (k in -8..9) for (y in listOf(-22f, 22f)) { val x = k * gap / 2 - move; val e = edge(x); if (e > 0) box(ink, .38f * e, null, x - 3, y - 2, 6f, 4f, 1.2f) }
            if (far > 0) { line(ink, .2f, 2.6f, -46f, 32f, 46f, 32f); line(gold, .95f, 2.6f, -46f, 32f, -46 + 92 * far, 32f) }
            return At(gap * go - move, -sin(go * PI_) * 13, 9 + sin(go * PI_) * 1.5f, (n + go) * PI_ / 2) }
        "mail", "draft" -> { val w = kind == "draft"; val u = (t / 4.6f) % 1f; val open = soft(u / .1f) * (1 - soft((u - .88f) / .09f)); val up = soft((u - .09f) / .14f) * (1 - soft((u - .74f) / .14f)); val q = ((u - .25f) / .46f * 3).coerceIn(0f, 2.999f); val r = floor(q).toInt(); val f = soft((q - r) / .8f)  // an envelope opens, a letter comes out and the star reads it, or writes it and then is the seal
            // The fold of the envelope, open or closed.
            val busy = soft((u - .2f) / .05f) * (1 - soft((u - .73f) / .07f)); val top = -5f; val len = floatArrayOf(30f, 34f, 20f); val ly = 6 - 38 * up; val tip = 11 - 33 * open; val pen = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round); fun fold(y: Float) = Path().apply { moveTo(-28f, top); lineTo(0f, y); lineTo(28f, top) }
            if (open > .02f) { val flap = { drawPath(fold(tip), c(ink, .42f * soft(open * 3)), style = pen) }; if (up > .02f) clipRect(-22f, ly, 22f, ly + 60, ClipOp.Difference) { flap() } else flap() }
            if (up > .02f) clipPath(Path().apply { moveTo(-60f, -60f); lineTo(60f, -60f); lineTo(60f, top); lineTo(28f, top); lineTo(0f, 11f); lineTo(-28f, top); lineTo(-60f, top); close() }) { box(ink, .55f, 1.6f, -22f, ly, 44f, 46f, 3f)
                for (k in 0..2) { val y = ly + 9 + k * 9; val x = if (k < r) 1f else if (k == r) f else 0f; if (!w) line(ink, .28f, 3f, -17f, y, -17 + len[k], y); if (x > .02f) line(gold, if (k == r || w) .92f else .5f, 3f, -17f, y, -17 + len[k] * x, y) } }
            val body = { box(ink, .6f, 1.8f, -28f, top, 56f, 32f, 3.5f) }; if (up > .02f && ly < top) clipRect(-22f, ly, 22f, top + 3, ClipOp.Difference) { body() } else body()  // the letter covers the top edge behind it
            drawPath(fold(11f), c(ink, .6f), style = pen)
            val x = -17 + len[r] * f; val y = ly + 9 + r * 9 - (if (w) 3 + abs(sin(t * 13)) * 1.4f else 0f); val press = sin(soft((u - .86f) / .1f) * PI_); return At(x * busy, y * busy + 11 * (1 - busy) - sin(busy * PI_) * 5, 8.5f + (if (w) (1 - busy) * 1.6f + press * 2.6f else 0f), (r + f) * PI_ / 2) }
        "send" -> { val u = (t / 2.5f) % 1f; val press = sin(soft(u / .2f) * PI_); val back = soft((u - .2f) / .14f) * (1 - soft((u - .34f) / .08f)); val g = ((u - .34f) / .28f).coerceIn(0f, 1f); val out = g * g; val come = soft((u - .72f) / .2f); val away = u < .7f  // only while a mail is really sent: the star seals the envelope, and off it flies. Then the next round comes in
            val ex = if (away) out * 104 - back * 9 else -96 * (1 - come); val ey = if (away) -out * 26 + back * 3 else 10 * (1 - come); val tilt = if (away) -.26f * min(1f, g * 2) + back * .1f else -.16f * (1 - come); val see = if (away) 1 - soft((out - .14f) / .24f) else soft((come - .58f) / .4f)
            if (g > 0 && away) listOf(-9f, 2f, 13f).forEachIndexed { k, y -> val l = 12 + 26 * g - k * 3; line(gold, .8f * sin(min(1f, g * 1.15f) * PI_), 2.4f, ex - 33 - l, ey + y + l * .22f, ex - 33, ey + y) }
            translate(ex, ey) { rotate(tilt * 180 / PI_, Offset.Zero) { box(ink, .62f * see, 1.9f, -26f, -17f, 52f, 34f, 3.5f); drawPath(Path().apply { moveTo(-26f, -16f); lineTo(0f, 2f); lineTo(26f, -16f) }, c(ink, .62f * see), style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            return At(ex - sin(tilt) * 2, ey + 2 * cos(tilt), 9.5f + press * 3.5f, tilt + soft(u / .2f) * PI_ / 2, see) }
        "back" -> { val p = min(1f, t / .45f); val e = 1 - (1 - p).pow(3); val k = max(0f, t - .4f); val bump = if (t > .4f) exp(-k * 5) * sin(k * 20) else 0f; val x = 46 * (1 - e) - bump * 6; val y = -14 * (1 - e); val tilt = -.2f * (1 - e) + .1f * soft((t - .4f) / .5f) + bump * .1f; val d = ((t - .75f) / .4f).coerceIn(0f, 1f); val see = soft(t / .2f)  // a mail that was not sent, once: the envelope comes back, bumps to a stop and hangs crooked, and the star drops off it
            translate(x, y) { rotate(tilt * 180 / PI_, Offset.Zero) { box(ink, .6f * see, 1.9f, -26f, -17f, 52f, 34f, 3.5f); drawPath(Path().apply { moveTo(-26f, -16f); lineTo(0f, 2f); lineTo(26f, -16f) }, c(ink, .6f * see), style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            return At(x + d * 33, y + 2 + d * d * 25 - sin(d * PI_) * 9, 9.5f - d * 2, tilt + d * 1.9f, see * (1 - d * .45f)) }
        "shell" -> { val u = t / 2.8f; val n = floor(u).toInt(); val f = u - n; val sc = soft((f - .6f) / .3f); val gap = 10.5f; val l = -29f; val y0 = 17f; val x0 = l + 11; val k = min(1f, f / .46f) * (5 + n % 3); val back = soft((f - .56f) / .2f); val old = soft((f - .62f) / .34f)  // a small terminal: the star is the cursor, types a command, and the answer scrolls up
            box(ink, .55f, 1.8f, -40f, -30f, 80f, 58f, 6f); for (i in 0..2) drawCircle(c(if (i == 0) gold else ink, if (i == 0) .8f else .3f), 1.5f, Offset(-33f + i * 6, -23.5f))
            clipRect(-39f, -18.5f, 39f, 26.5f) { for (i in -4..3) { val y = y0 + i * gap - sc * 3 * gap; val r = Math.floorMod(i, 3); val now = i == 0; val m = n + Math.floorDiv(i, 3); if (y < -26 || i in 1..2 && f < .56f + i * .07f) continue; val see = soft((y + 25) / 9)
                if (r == 0) { val w = if (i == 3) 0f else if (now) k else 5f + Math.floorMod(m, 3); if (i < 3 || sc > .8f) for ((g, a1) in if (i == 3) listOf(gold to .9f * soft((sc - .8f) / .2f)) else if (now) listOf(ink to .4f * old, gold to .9f * (1 - old)) else listOf(ink to .4f)) { line(g, a1 * see, 2.1f, l, y - 3, l + 3.4f, y); line(g, a1 * see, 2.1f, l + 3.4f, y, l, y + 3) }
                    for (j in 0 until ceil(w).toInt()) line(ink, (if (now) .85f - .45f * old else .4f) * see * min(1f, w - j), 2.6f, x0 - 1 + j * 6, y, x0 + 1.6f + j * 6, y) }
                else line(ink, .26f * see * if (i > 0) soft((f - .56f - i * .07f) / .08f) else 1f, 2.6f, l + 1, y, l + PENS[Math.floorMod(m * 2 + r, 5)] * .85f, y) } }
            val x = x0 + 3 + k * 6; return At(x + (x0 + 1 - x) * back, y0 - sin(back * PI_) * 6 - if (f < .46f) abs(sin(k * PI_)) * 1.5f else 0f, 6.8f + sin(back * PI_) * 1.6f, (floor(k) + back) * PI_ / 2, if (f > .9f || f < .04f) .75f + .25f * cos(t * 9) else 1f) }
        "load" -> { val f = (t / 3.6f) % 1f; val out = soft((f - .93f) / .07f); val pulse = sin(soft((f - .7f) / .22f) * PI_); val cells = listOf(-1 to -1, 1 to 1, -1 to 0, 1 to 0, -1 to 1, 1 to -1, 0 to -1, 0 to 1); var inn = 0f  // a chip: blocks slide in from both sides, and with the last one the star in its middle lights up
            box(ink, .55f, 1.8f, -22f, -22f, 44f, 44f, 5f); val pin = if (pulse > .02f) gold else ink; for (k in -1..1) for (s in intArrayOf(-1, 1)) { val e = s * (31 + pulse * 2); line(pin, .45f + .5f * pulse, 2.2f, s * 26f, k * 12f, e, k * 12f); line(pin, .45f + .5f * pulse, 2.2f, k * 12f, s * 26f, k * 12f, e) }
            cells.forEachIndexed { k, (x, y) -> val g = soft((f - .03f - k * .073f) / .15f); val from = if (k % 2 == 1) 58f else -58f; inn += g; if (g > 0) { val there = soft((g - .8f) / .2f); val see = min(1f, g * 4) * (1 - out); val px = from + (x * 12 - from) * g - 4.5f; box(ink, .42f * there * (1 - pulse) * see, null, px, y * 12 - 4.5f, 9f, 9f, 2f); box(gold, (.85f * (1 - there) + .9f * there * pulse) * see, null, px, y * 12 - 4.5f, 9f, 9f, 2f) } }
            return At(0f, 0f, 5 + inn * .45f * (1 - out) + pulse * 3, t * .9f) }
        "hear" -> { val loud = if (far > 0) .35f + far * .9f else .85f; val sx = 40 * sin(t * .85f)  // the star rides on the sound of a voice. far: how loud it is, if that is known
            // How high the sound is at this place.
            fun high(x: Float) = 4 + (1 - (x / 62).pow(2)) * loud * (9 + 6 * sin(x * .13f + t * 4.2f) + 5 * sin(x * .07f - t * 2.9f))
            for (i in -6..6) { val x = i * 8f; val y = high(x); val near = max(0f, 1 - abs(x - sx) / 15); line(ink, .4f * (1 - near), 3.4f, x, 8 - y, x, 8 + y); if (near > .01f) line(gold, .9f * near, 3.4f, x, 8 - y, x, 8 + y) }
            return At(sx, 1 - high(sx), 8.5f, sx / 14) }
        "find" -> { val u = t / .95f; val n = floor(u).toInt(); val f = u - n; val way = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1); val a0 = way[Math.floorMod(n - 1, 8)]; val a1 = way[Math.floorMod(n, 8)]; val g = soft(f / .42f); val sx = -44 + 22 * (a0 + (a1 - a0) * g); val up = soft((f - .3f) / .22f)  // a row of folders: the star flies along and lights into one after the other
            for (k in 0..4) { val on = if (k == a1) up else if (k == a0) 1 - soft(f / .3f) else 0f; val x = -44f + 22 * k; val y = 6 - on * 6; val o = Path().apply { moveTo(x - 8, y - 5); lineTo(x - 2, y - 5); lineTo(x + 1, y); lineTo(x + 8, y); lineTo(x + 8, y + 19); lineTo(x - 8, y + 19); close() }; val st = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(o, c(ink, .5f * (1 - on)), style = st); if (on > .01f) { drawPath(o, c(gold, .95f * on), style = st); line(gold, .6f * on, 1.8f, x - 4, y + 6, x + 4, y + 6); line(gold, .6f * on, 1.8f, x - 4, y + 11, x + 1, y + 11) } }
            if (up > .01f) { val y = 6 - up * 6; drawPath(Path().apply { moveTo(sx - 1.5f, -20f); lineTo(sx + 1.5f, -20f); lineTo(sx + 9, y - 6); lineTo(sx - 9, y - 6); close() }, c(gold, .16f * up)) }
            return At(sx, -24 - sin(g * PI_) * 6, 8.2f, (n + g) * PI_ / 2 * if (a1 > a0) 1 else -1) }
        "chart" -> { val f = (t / 4.4f) % 1f; val hs = floatArrayOf(15f, 26f, 20f, 37f); val base = 25f; val see = 1 - soft((f - .92f) / .06f); val q = min(3.999f, f / .44f * 4); val k = floor(q).toInt(); val g = soft((q - k) / .55f); val hop = soft((q - k - .62f) / .38f); val bx = { i: Int -> -27f + 19 * i }; val lift = { i: Int -> base - hs[i] - 4 }; val p = List(4) { Offset(bx(it), base - hs[it] - 9) }; val z = ((f - .52f) / .3f * 3).coerceIn(0f, 3f); val e = min(2, floor(z).toInt()); val on = z - e; val tip = Offset(p[e].x + (p[e + 1].x - p[e].x) * on, p[e].y + (p[e + 1].y - p[e].y) * on)  // the star pulls up four bars, and then draws the line over them
            line(ink, .55f, 1.8f, -42f, -30f, -42f, base); line(ink, .55f, 1.8f, -42f, base, 44f, base); hs.forEachIndexed { i, h -> val w = if (f > .44f || i < k) 1f else if (i == k) g else 0f; if (w > .01f) box(ink, .36f * see, null, bx(i) - 6, base - 2 - (h - 2) * w, 12f, (h - 2) * w, 2f) }
            if (f > .52f) drawPath(Path().apply { moveTo(p[0].x, p[0].y); for (i in 1..e) lineTo(p[i].x, p[i].y); lineTo(tip.x, tip.y) }, c(gold, .95f * see), style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            var x: Float; var y: Float; val low = base - 6; if (f < .44f) { val j = min(3, k + 1); x = bx(k) + (bx(j) - bx(k)) * hop; y = low + (lift(k) - low) * g; y += ((if (k < 3) low else lift(3)) - y) * hop - if (k < 3) sin(hop * PI_) * 5 else 0f } else if (f < .52f) { val m = soft((f - .44f) / .08f); x = bx(3) + (p[0].x - bx(3)) * m; y = lift(3) + (p[0].y - lift(3)) * m - sin(m * PI_) * 9 } else { val m = soft((f - .9f) / .1f); x = tip.x + (bx(0) - tip.x) * m; y = tip.y + (low - tip.y) * m }
            return At(x, y, 7.6f, f * TAU * 2) }
        "down" -> { val u = t / 1.15f; val n = floor(u).toInt(); val f = u - n; val round = (u / 6) % 1f; val gone = if (far > 0) 0f else soft((round - .94f) / .06f); val full = if (far > 0) far else min(1f, round / .9f); val base = 27f; val top = base - 2 - 23 * full; val fall = min(1f, f / .5f); val rise = soft((f - .5f) / .5f); val hit = sin(soft((f - .46f) / .3f) * PI_)  // pieces fall into a box and fill it. far: how much has arrived, if that is known
            if (full > .01f) box(gold, .5f * (1 - gone), null, -22f, top - hit * .8f, 44f, base - 2 - top + hit * .8f, 2f); drawPath(Path().apply { moveTo(-34f, -3f); lineTo(-25f, 1f); lineTo(-25f, base); lineTo(25f, base); lineTo(25f, 1f); lineTo(34f, -3f) }, c(ink, .6f), style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (k in 0..2) { val v = u * .8f + k / 3f; val g = v % 1f; val x = floatArrayOf(-13f, 12f, -3f)[(floor(v).toInt() + k) % 3]; box(ink, .5f * soft(g / .15f) * soft((1 - g) / .12f), null, x - 2.6f, -36 + (top + 32) * g * g - 2.6f, 5.2f, 5.2f, 1.4f) }
            if (hit > .02f && f > .46f) for (s in intArrayOf(-1, 1)) line(gold, .8f * hit, 2f, s * (9 + 5 * f), top - 4, s * (12 + 7 * f), top - 7)
            return At(0f, if (f < .5f) -30 + (top + 25) * fall * fall else top - 5 + (-25 - top) * rise, 8.4f - hit * 1.4f, (n + rise) * PI_ / 2) }
        "clock" -> { val u = t / .9f; val n = floor(u).toInt(); val s = soft((u - n) / .42f); val f = (n + s) * TAU / 12 - PI_ / 2; val o = f / 12 - .6f; drawCircle(c(ink, .55f), 30f, Offset.Zero, style = Stroke(1.8f))  // a clock, with the star at the tip of its hand
            for (k in 0..11) { val g = k * TAU / 12 - PI_ / 2; val d = (((n + s - k) % 12) + 12) % 12; val r = if (k % 3 != 0) 26f else 24f; line(ink, .34f, if (k % 3 != 0) 1.4f else 2f, cos(g) * r, sin(g) * r, cos(g) * 27, sin(g) * 27); if (d < 4) line(gold, (1 - d / 4) * .95f, if (k % 3 != 0) 1.8f else 2.4f, cos(g) * r, sin(g) * r, cos(g) * 27, sin(g) * 27) }
            line(ink, .7f, 3f, 0f, 0f, cos(o) * 11, sin(o) * 11); line(ink, .5f, 2f, 0f, 0f, cos(f) * 17, sin(f) * 17); drawCircle(c(ink, .7f), 2.2f, Offset.Zero); return At(cos(f) * 18, sin(f) * 18, 8.8f + sin(s * PI_) * 1.2f, f + PI_ / 2) }
        "private" -> { val s = soft(far); val up = (1 - s) * 9; val hit = sin(soft((far - .8f) / .2f) * PI_)  // a padlock with the star as its keyhole. far: 0 is open, 1 is closed
            translate(11f, -5 - up) { rotate((1 - s) * .42f * 180 / PI_, Offset.Zero) { drawPath(Path().apply { moveTo(0f, 6 + up * .4f); lineTo(0f, -8f); arcTo(Rect(Offset(-11f, -8f), 11f), 0f, -180f, false); lineTo(-22f, 6 - (1 - s) * 5) }, c(ink, .6f), style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            box(ink, .1f + .06f * s, null, -20f, -4f, 40f, 33f, 6f); box(if (s > .5f) gold else ink, .5f + .4f * s, 1.9f, -20 - hit, -4 - hit * .6f, 40 + hit * 2, 33 + hit * 1.2f, 6f)
            return At(0f, 12 + sin(t * 2.2f) * .7f * (1 - s), 9 + hit * 2 - s * .8f, t * (.9f - .55f * s)) }
        "nomem" -> { val s = soft(far); drawPath(Path().apply { moveTo(20f, -14f); lineTo(20f, 22f); lineTo(52f, 22f); lineTo(52f, -14f) }, c(ink, .55f - .3f * s), style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)); for (k in 0..2) line(ink, .36f - .3f * s, 2.4f, 26f, 15f - k * 7, 46f, 15f - k * 7)  // notes fly from the star into a box. far: 1, and they fade away on the way
            if (s > .01f) for (y in -26 until 26 step 9) line(gold, .75f * s, 2.2f, 4f, y.toFloat(), 4f, y + 4.5f)
            for (k in 0..2) { val g = (t / 2.6f + k / 3f) % 1f; val x = -30 + 66 * g; val y = -2 - sin(g * PI_) * 22 + g * 10; val stay = soft(g / .12f) * soft((1 - g) / .1f) * (1 - s * soft((x + 14) / 16)); if (stay > .01f) translate(x, y) { rotate((g - .5f) * .5f * 180 / PI_, Offset.Zero) { box(gold, .9f * stay, 1.6f, -6f, -4.5f, 12f, 9f, 1.8f); line(gold, .6f * stay, 1.4f, -3f, 0f, 3f, 0f) } } }
            return At(-38f, 4 + sin(t * 2.4f) * 1.5f, 10f, t * .8f) }
        "nolesson" -> { val s = soft(far); val o = 1 - soft(far / .7f); val w = 17 + 13 * (1 - s); val e = 2 * (1 - s); val dip = 4 * (1 - s); val u = t / 1.25f; val n = floor(u).toInt(); val f = u - n; val row = n % 3; val go = soft(f / .75f)  // the star writes into a book. far: 1, and the book is shut: its front cover, with a ribbon and the star
            // The height of a line in the book.
            fun at(k: Int) = -9f + k * 9
            val cover = Path().apply { moveTo(0f, -18 + e); quadraticTo(-w * .5f, -18 + e - dip, -w, -18f); lineTo(-w, 20f); quadraticTo(-w * .5f, 20 + e - dip, 0f, 20 + e); quadraticTo(w * .5f, 20 + e - dip, w, 20f); lineTo(w, -18f); quadraticTo(w * .5f, -18 + e - dip, 0f, -18 + e); close() }; drawPath(cover, c(ink, .1f + .08f * s)); drawPath(cover, c(ink, .55f + .15f * s), style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (o > .01f) { line(ink, .55f * o, 1.9f, 0f, -16f, 0f, 22f); for (k in 0..2) { line(ink, .3f * o, 2.2f, -24 * w / 30, at(k), -7f, at(k)); val l = if (k < row) 1f else if (k == row) go else 0f; if (l > .02f) line(gold, (if (k == row) .95f else .5f) * o, 2.4f, 7f, at(k), 7 + 17 * l * w / 30, at(k)) } }
            val q = soft((far - .45f) / .55f); if (q > .01f) { val b = -18 + 46 * q; drawPath(Path().apply { moveTo(7f, -18f); lineTo(13f, -18f); lineTo(13f, b); lineTo(10f, b - 4 * q); lineTo(7f, b); close() }, c(gold, .9f * q)) }
            val back = soft((f - .75f) / .25f); val x = 7 + 17 * go - 17 * back; val y = at(row) + (at((row + 1) % 3) - at(row)) * back - 3; return At(x * (1 - s) - 4 * s, y * (1 - s) + s, 8 + s * 1.5f, (n + go) * PI_ / 2 * (1 - s) + t * .4f * s) }
        "nofiles" -> { val s = soft(far); val top = 5 - 13 * s; val lean = 5 * (1 - s); val u = t / 1.4f; val n = floor(u).toInt(); val g = soft((u - n - .65f) / .35f); val at = n % 3 + ((n + 1) % 3 - n % 3) * g  // sheets look out of a folder, and the star picks one. far: 1, and the folder is shut, with a strap and the star as its buckle
            // How much a sheet is picked.
            fun up(k: Int) = max(0f, 1 - abs(at - k))
            // How far a sheet looks out.
            fun high(k: Int) = (1 - s) * (17 + up(k) * 6 + sin(t * 1.5f + k * 1.4f) * .8f)
            val sheets = Path().apply { for (k in 0..2) if (high(k) > 1) addRect(Rect(Offset(-23f + k * 16, top - high(k)), Size(14f, high(k)))) }; val stroke = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            clipRect(-60f, -60f, 60f, top) { clipPath(sheets, ClipOp.Difference) { drawPath(Path().apply { moveTo(-30f, 24f); lineTo(-30f, -11f); quadraticTo(-30f, -14f, -27f, -14f); lineTo(-13f, -14f); lineTo(-8f, -8f); lineTo(30f, -8f); lineTo(30f, 24f) }, c(ink, .5f), style = stroke) }
                for (k in 0..2) { val x = -23f + k * 16; val y = top - high(k); val l = up(k); if (y > top - 1) continue; val col = if (l > .5f) gold else ink; box(col, .45f + .45f * l, 1.7f, x, y, 14f, 34f, 2f); for (d in listOf(6, 11)) line(col, .3f + .3f * l, 1.6f, x + 3.5f, y + d, x + 10.5f, y + d) } }
            val front = Path().apply { moveTo(-30 - lean, top); lineTo(30 + lean, top); lineTo(30f, 24f); lineTo(-30f, 24f); close() }; drawPath(front, c(ink, .1f + .08f * s)); drawPath(front, c(ink, .62f), style = stroke); if (s > .01f) line(gold, .9f * s, 2.6f, -30 * s, 8f, 30 * s, 8f)
            val x = -16 + at * 16; val y = top - high(at.roundToInt()) - 9; return At(x * (1 - s), y + (8 - y) * s, 7.5f + 2.5f * s, t * .7f * (1 - s) + g * 1.5f * (1 - s) + t * .35f * s) }
        "noscreen" -> { val s = soft(far); val spots = listOf(-15f to -13f, 15f to -9f, -6f to 6f); val u = t / 1.5f; val n = floor(u).toInt(); val f = u - n; val a1 = spots[n % 3]; val b1 = spots[(n + 1) % 3]; val g = soft(f / .5f); val hit = ((f - .52f) / .4f).coerceIn(0f, 1f); val sq = 1 - soft(far / .55f)  // the star goes from window to window on a screen and clicks. far: 1, and the screen goes dark, and the star sits beside it
            box(ink, .05f + .13f * s, null, -34f, -28f, 68f, 44f, 5f); box(ink, .6f, 1.9f, -34f, -28f, 68f, 44f, 5f); line(ink, .6f, 2.4f, 0f, 17f, 0f, 24f); line(ink, .6f, 2.4f, -12f, 25f, 12f, 25f)
            if (sq > .01f) scale(1f, sq, Offset(0f, -6f)) { listOf(Rect(-27f, -21f, -3f, -6f), Rect(3f, -21f, 27f, 2f), Rect(-27f, 0f, 13f, 10f)).forEachIndexed { k, w -> box(ink, .22f, null, w.left, w.top, w.width, w.height, 2f); if ((n + 1) % 3 == k && hit > 0) box(gold, (1 - hit) * .6f, null, w.left, w.top, w.width, w.height, 2f) } }
            val flash = sin(soft((far - .3f) / .6f) * PI_); if (flash > .02f) { val w = 27 * (1 - soft((far - .55f) / .4f)); line(gold, .9f * flash, 2.2f, -w, -6f, w, -6f) }; if (hit > 0 && hit < 1 && s < .5f) drawCircle(c(gold, (1 - hit) * .8f * (1 - s)), 5 + hit * 10, Offset(b1.first, b1.second), style = Stroke(1.6f))
            val x = a1.first + (b1.first - a1.first) * g; val y = a1.second + (b1.second - a1.second) * g - sin(g * PI_) * 5; return At(x + (46 - x) * s, y + (19 - y) * s, 7.5f - sin(min(1f, hit * 2.5f) * PI_) * 1.5f * (1 - s) + s * (.6f + sin(t * 1.8f) * .5f), (n + g) * PI_ / 2 * (1 - s) + t * .3f * s) }
        "nomail" -> { val p = soft(far / .6f); val q = soft((far - .45f) / .55f); val top = -31 + 44 * p; val u = t / 1.3f; val n = floor(u).toInt(); val f = u - n; val row = n % 2; val go = soft(f / .75f); val back = soft((f - .75f) / .25f); val tip = -29 + 39 * q; val stroke = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)  // the star reads a letter in an open envelope. far: 1, and the letter slides in, the flap shuts, and the star is its seal
            // The height of a line on the letter.
            fun at(k: Int) = top + 8 + k * 7
            // The flap, but not where the letter is in front of it.
            fun flap() = drawPath(Path().apply { moveTo(-28f, -8f); lineTo(0f, tip); lineTo(28f, -8f) }, c(ink, .5f), style = stroke)
            if (q < .99f) { if (top < -8) clipRect(-20f, top, 20f, top + 60, ClipOp.Difference) { flap() } else flap() }
            if (top < 10) clipPath(Path().apply { moveTo(-40f, -50f); lineTo(40f, -50f); lineTo(28f, -8f); lineTo(0f, 10f); lineTo(-28f, -8f); close() }) { box(ink, .6f, 1.7f, -20f, top, 40f, 50f, 2.5f); for (k in 0..2) { line(ink, .32f, 2.2f, -13f, at(k), if (k == 2) 4f else 13f, at(k)); val l = if (k < row) 1f else if (k == row) go else 0f; if (l > .02f && k < 2) line(gold, if (k == row) .95f else .6f, 2.4f, -13f, at(k), -13 + 26 * l, at(k)) } }
            drawPath(Path().apply { moveTo(-28f, -8f); lineTo(0f, 10f); lineTo(28f, -8f); lineTo(28f, 26f); lineTo(-28f, 26f); close() }, c(ink, .1f + .06f * q)); drawPath(Path().apply { moveTo(-28f, -8f); lineTo(0f, 10f); lineTo(28f, -8f); lineTo(28f, 23f); quadraticTo(28f, 26f, 25f, 26f); lineTo(-25f, 26f); quadraticTo(-28f, 26f, -28f, 23f); close() }, c(ink, .62f), style = stroke)
            if (q > .01f) { line(ink, .62f * q, 1.9f, -28f, -8f, 28f, -8f); drawCircle(c(gold, .3f * q), 10.5f * q, Offset(0f, 9f)); drawCircle(c(gold, .8f * q), 10.5f * q, Offset(0f, 9f), style = Stroke(1.5f)) }
            val x = -13 + 26 * (go - back); val y = at(row) + (if (row == 1) -7 else 7) * back - 1; val m = soft((far - .1f) / .7f); return At(x * (1 - m), y * (1 - m) + 9 * m, 7.5f - .5f * m, (n + go) * PI_ / 2 * (1 - m) + t * .3f * m) }
        "all" -> { val s = soft(far); val x = 16 - 32 * s; box(gold, .22f * (1 - s), null, -34f, -9f, 68f, 36f, 18f); box(ink, .1f * s, null, -34f, -9f, 68f, 36f, 18f); box(ink, .6f * s, 1.9f, -34f, -9f, 68f, 36f, 18f); box(gold, .95f * (1 - s), 1.9f, -34f, -9f, 68f, 36f, 18f)  // one large switch, with the star as its knob, and a small light for each thing. far: 0 is on, 1 is off
            for (k in 0..5) { val on = 1 - soft((far * 1.7f - (5 - k) * .14f) / .35f); val o = Offset(-30f + k * 12, -24f); drawCircle(c(ink, .3f), 3f, o, style = Stroke(1.5f)); if (on > .01f) { drawCircle(c(gold, on * (.75f + .25f * sin(t * 3 - k * .9f))), 3.2f, o); drawCircle(c(gold, on * .16f), 6 + sin(t * 3 - k * .9f), o) } }
            drawCircle(c(ink, .35f), 13.5f, Offset(x, 9f), style = Stroke(1.5f)); return At(x, 9f, 9.5f - s * 1.2f, -s * PI_ + t * .5f * (1 - s), 1 - .25f * s) }
        "gone" -> { val s = soft(far); val f = (t / 2.8f) % 1f; val g = soft((f - .28f) / .4f) * s; val lid = sin(((f - .3f) / .5f).coerceIn(0f, 1f) * PI_) * s; val see = 1 - s * (1 - soft(f / .16f) * (1 - soft((f - .58f) / .1f))); val stroke = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)  // a chat beside a bin. far: 0, and it stays. far: 1, and it flies in and is gone, again and again
            drawPath(Path().apply { moveTo(8f, 0f); lineTo(11f, 25f); quadraticTo(11.3f, 27f, 13.5f, 27f); lineTo(30.5f, 27f); quadraticTo(32.7f, 27f, 33f, 25f); lineTo(36f, 0f) }, c(ink, .5f + .15f * s), style = stroke); for (x in listOf(17f, 22f, 27f)) line(ink, .3f, 1.7f, x, 6f, 22 + (x - 22) * .85f, 21f)
            translate(39f, -5f) { rotate(lid * .75f * 180 / PI_, Offset.Zero) { line(ink, .62f, 2.2f, -34f, 0f, 0f, 0f) } }
            if (see > .01f) translate(-25 + 47 * g, -2 - sin(g * PI_) * 24 + 4 * g) { rotate(g * .5f * 180 / PI_, Offset.Zero) { scale(1 - .72f * g, 1 - .72f * g, Offset.Zero) {
                drawPath(Path().apply { moveTo(-15f, -14f); lineTo(15f, -14f); quadraticTo(19f, -14f, 19f, -10f); lineTo(19f, 7f); quadraticTo(19f, 11f, 15f, 11f); lineTo(-7f, 11f); lineTo(-14f, 18f); lineTo(-14f, 11f); lineTo(-15f, 11f); quadraticTo(-19f, 11f, -19f, 7f); lineTo(-19f, -10f); quadraticTo(-19f, -14f, -15f, -14f); close() }, c(if (s < .5f) ink else gold, .6f * see + .25f * see * s), style = stroke); line(ink, .34f * see * s, 2.2f, -11f, -5f, 11f, -5f); line(ink, .34f * see * s, 2.2f, -11f, 2f, 4f, 2f) } } }
            val rise = -5 - sin(lid * .75f) * 17; return At(-25 + 47 * s, -3 + (rise - 4) * s - sin(s * PI_) * 14, 9 - 2 * s, t * .6f) }
        "offline" -> { val s = soft(far); val r = 23f; val spin = t * .5f * (1 - s * .9f); val dim = 1 - .45f * s; drawCircle(c(ink, .55f * dim), r, Offset.Zero, style = Stroke(1.8f))  // the globe with the star around it. far: 1, and the star lands outside while a line goes through the globe
            val lat = Path(); for (y in listOf(-10f, 0f, 10f)) { val x = sqrt(r * r - y * y); lat.moveTo(-x, y); lat.quadraticTo(0f, y + 4, x, y) }; drawPath(lat, c(ink, .26f * dim), style = Stroke(1.3f, cap = StrokeCap.Round))
            for (i in 0..3) { val f = ((i / 4f + spin / PI_) % 1f) * PI_; val x = cos(f) * r; drawArc(c(ink, .34f * dim * sin(f).coerceAtLeast(0f).pow(.7f)), if (x > 0) -90f else 90f, 180f, false, Offset(-abs(x), -r), Size(2 * abs(x), 2 * r), style = Stroke(1.3f)) }
            if (s > .01f) line(gold, .95f, 3.2f, -19f, -19f, -19 + 38 * s, -19 + 38 * s)
            val f = t * 1.7f; val x = cos(f) * 40; val y = sin(f) * 13; return At(x + (46 - x) * s, y + (17 - y) * s, 9 + (1 - s) * sin(f) * 1.5f, t * (1.2f - .9f * s), 1f, s < .5f && sin(f) < 0) }
        "done" -> { val p = soft(t / .5f); val l1 = hypot(12f, 12f); val l2 = hypot(23f, 26f); val d = p * (l1 + l2); val x = if (d < l1) -17 + 12 * d / l1 else -5 + 23 * (d - l1) / l2; val y = if (d < l1) 1 + 12 * d / l1 else 13 - 26 * (d - l1) / l2; val k = (t - .45f) / .5f  // once, at the end of a long job: the star draws a tick
            drawPath(Path().apply { moveTo(-17f, 1f); if (d > l1) lineTo(-5f, 13f); lineTo(x, y) }, c(gold, .95f), style = Stroke(5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (k > 0 && k < 1) for (i in 0..5) { val g = i * TAU / 6 + .3f; val r = 11 + 11 * soft(k); val e = r + 4 * (1 - k); line(gold, .9f * (1 - k), 2f, 18 + cos(g) * r, -13 + sin(g) * r, 18 + cos(g) * e, -13 + sin(g) * e) }
            return At(x, y, 8.5f + 4 * sin((k * 1.2f).coerceIn(0f, 1f) * PI_) + soft(k) * 1.5f, p * PI_) }
        "wait" -> { val u = t / 3.8f; val n = floor(u).toInt(); val f = u - n; val p = min(1f, f / .8f); val flip = soft((f - .8f) / .2f) * PI_; val left = 23 * sqrt(1 - p); val up = 23 - left  // an hourglass: the sand runs through the star, and then it turns over
            val glass = Path().apply { moveTo(-15f, -24f); cubicTo(-15f, -10f, -2.6f, -7f, -2.6f, 0f); cubicTo(-2.6f, 7f, -15f, 10f, -15f, 24f); lineTo(15f, 24f); cubicTo(15f, 10f, 2.6f, 7f, 2.6f, 0f); cubicTo(2.6f, -7f, 15f, -10f, 15f, -24f); close() }
            rotate(flip * 180 / PI_, Offset.Zero) { clipPath(glass) { drawRect(c(gold, .62f), Offset(-20f, -left), Size(40f, left)); drawRect(c(gold, .62f), Offset(-20f, 24 - up), Size(40f, up + 1)) }
                if (p < 1) for (k in 0..3) { val g = (t * 1.7f + k / 4f) % 1f; val y = 4 + g * g * (18 - up); if (y < 23 - up) drawCircle(c(gold, .95f * soft(p / .06f) * soft((1 - p) / .06f)), 1.15f, Offset(sin(k * 2.4f) * .8f, y)) }
                drawPath(glass, c(ink, .55f), style = Stroke(1.8f, join = StrokeJoin.Round)); for (y in listOf(-26.5f, 26.5f)) drawLine(c(ink, .6f), Offset(-18f, y), Offset(18f, y), 2.8f, StrokeCap.Round) }
            return At(0f, 0f, 7.6f + sin(t * 5) * .5f, flip + n * PI_) }
        "code" -> { val u = t / 1.05f; val n = floor(u).toInt(); val f = u - n; val q = min(1f, f / .5f); val k = 1 - (1 - q).pow(3); val push = sin(((f - .12f) / .6f).coerceIn(0f, 1f) * PI_) * 4.5f  // brackets that breathe, with the star turning between them and bits flying out
            for (d in listOf(-1f, 1f)) { val x = d * (35 + push); drawPath(Path().apply { moveTo(x, -16f); lineTo(x + d * 13, 0f); lineTo(x, 16f) }, c(ink, .62f), style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            for (i in 0..5) { val d = if (i % 2 == 1) 1f else -1f; val y = listOf(-12f, -6f, 0f, 6f, 12f, 1f)[(i + n) % 6]; val g = ((f - i * .035f) / .62f).coerceIn(0f, 1f); if (g <= 0 || g >= 1) continue; val e = 1 - (1 - g).pow(2); val x = d * (9 + e * 21); val w = 3f + (i * 7 + n) % 5; line(gold, sin(g * PI_) * .9f, 2.6f, x, y * (.4f + .6f * e), x + d * w * (1 - g * .4f), y * (.4f + .6f * e)) }
            return At(0f, 0f, 13 * (1 + sin(q * PI_) * .16f), (n + k) * PI_ / 2) } }
    val u = t / 2.6f; val f = soft(min(1f, (u - floor(u)) / .7f)); return At(0f, 0f, 13 * (1 - .28f * sin(f * PI_)), (f + floor(u)) * PI_) }

private val GATES = setOf("private", "nomem", "nolesson", "offline", "nofiles", "noscreen", "nomail", "all", "gone")  // scenes with two ends: far 0 is allowed, 1 is switched off
/** The scene for a switch: it shows at once what the switch does. */
@Composable fun Gate(scene: String, name: String, step: String, off: Boolean) = Row(Modifier.fillMaxWidth().height(80.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) { Stage(scene, if (off && scene in GATES) 1f else 0f, false, Modifier.requiredSize(124.dp, 76.dp)) { }; Spacer(Modifier.width(12.dp))
    Column { Text(name, style = MaterialTheme.typography.titleMedium); Text(step, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }

/** The star and what it is doing. Short gaps between two steps don't make it jump, and one scene turns into the next. */
@Composable private fun Stage(want: String, far: Float, hide: Boolean, mod: Modifier, turned: (String) -> Unit) { val ink = MaterialTheme.colorScheme.onSurface; val gold = gold; val c = LocalContext.current; val still = remember { android.provider.Settings.Global.getFloat(c.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var t by remember { mutableFloatStateOf(1.5f) }; if (!still) LaunchedEffect(Unit) { val z = withFrameNanos { it }; while (true) withFrameNanos { t = (it - z) / 1e9f } }
    var old by remember { mutableStateOf("") }; var kind by remember { mutableStateOf("") }; val mix = remember { Animatable(1f) }
    var from by remember { mutableFloatStateOf(0f) }; val near by animateFloatAsState(far, tween(if (want in GATES) 650 else if (far > 0) 900 else 0), label = "far")
    LaunchedEffect(want) { if (want == kind) return@LaunchedEffect; kotlinx.coroutines.delay(60); mix.snapTo(0f); old = kind; kind = want; from = t; turned(want); mix.animateTo(1f, tween(480, easing = LinearEasing)) }
    Canvas(mod) { val u = density; withTransform({ translate(center.x, center.y); scale(u, u, Offset.Zero) }) { val m = if (still) 1f else soft(mix.value)
        // Draws one scene, a little smaller while it comes or goes.
        fun part(k: String, a: Float): At { var r: At? = null; val q = .86f + .14f * a; scale(q, q, Offset.Zero) { r = draws(k, if (k == "done" || k == "back") (if (still) 2f else t - from) else t, a, ink, gold, near) }; return r!! }
        val a = if (m < 1) part(old, 1 - m) else null; val b = part(kind, m); val quarter = PI_ / 2
        // A value between two scenes while one turns into the next.
        fun mid(x: Float, y: Float) = x + (y - x) * m
        val s = if (a == null) b else At(mid(a.x, b.x), mid(a.y, b.y), mid(a.size, b.size), a.turn + ((((b.turn - a.turn + quarter / 2) % quarter) + quarter) % quarter - quarter / 2) * m, mid(a.seen, b.seen), if (m < .5f) a.behind else b.behind)  // a quarter turn looks the same, so it takes the short way round
        // Draws the star with its glow.
        fun shine(al: Float) { val o = Offset(s.x, s.y); drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = .3f * al), gold.copy(alpha = 0f)), o, s.size * 2.5f), s.size * 2.5f, o); rotate(s.turn * 180 / PI_, o) { drawPath(starPath(s.size * 2, o), gold.copy(alpha = al)) } }
        if (!hide) { if (s.behind) behind({ shine(s.seen) }, { shine(s.seen * .28f) }) else shine(s.seen) } } } }

/** A scene by itself, outside of the conversation. */
@Composable fun Little(scene: String, step: String, far: Float = 0f) = CompositionLocalProvider(LocalFlight provides remember { Flight() }) { Doing(step, scene, "", false, far) { } }
/** A mail on its way. The envelope flies off at least once, and a tick says that it was sent, or it comes back. Shows nothing otherwise. */
@Composable fun Mailing(going: Boolean, sent: Boolean, to: String) { var scene by remember { mutableStateOf("") }; var since by remember { mutableLongStateOf(0L) }; val ok by rememberUpdatedState(sent)
    LaunchedEffect(going) { if (going) { scene = "send"; since = android.os.SystemClock.elapsedRealtime() } else if (scene == "send") { kotlinx.coroutines.delay(150); if (ok) { kotlinx.coroutines.delay((since + 2400 - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0)); scene = "done"; kotlinx.coroutines.delay(1700); scene = "" } else scene = "back" } }
    if (scene.isNotEmpty()) Little(scene, when (scene) { "done" -> "Sent"; "back" -> "Nothing is lost. You can try again."; else -> "To $to" }) }

/** What it is doing now, under everything that was said, with what comes out of it if you want to see that. */
@Composable fun Doing(step: String, scene: String, out: String, open: Boolean, far: Float = 0f, show: (Boolean) -> Unit) { var told by remember { mutableStateOf(scene to step) }; var since by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(scene, step) { if (told.first.isNotEmpty() && scene != told.first && scene != "ask" && scene != "done" && scene != "back" && told.first != "ask") kotlinx.coroutines.delay((since + (if (scene.isEmpty()) 2400 else 1100) - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0)); if (scene != told.first) since = android.os.SystemClock.elapsedRealtime(); told = scene to step }  // many steps take less than a second: a scene stays for a moment, while Juno already thinks about the next step
    Shown(told.second, told.first, out, open, if (told.first == scene) far else 0f, show) }
/** The line under the name of a scene: the step, or for a picture how far it is. */
private fun under(scene: String, step: String, far: Float): String = when { scene == "done" -> ""; scene in setOf("paint", "repaint", "film") -> listOf(if (Regex("^(Making|Changing) your").containsMatchIn(step)) step.substringAfter(". ", "") else step, if (far > .03f) "${(far * 100).roundToInt()}%" else "").filter { it.isNotEmpty() }.joinToString(", "); step.equals(NAMES[scene], true) -> ""; else -> step }
// The star, the name of the scene, the step in words, and the output below if it is open.
@Composable private fun Shown(step: String, scene: String, out: String, open: Boolean, far: Float, show: (Boolean) -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { val f = LocalFlight.current; DisposableEffect(Unit) { onDispose { f.to = null } }
    val name = if (scene == "done") step else NAMES[scene]; var on by remember { mutableStateOf("") }; val wide by animateDpAsState(if (on.isNotEmpty()) 112.dp else 34.dp, tween(280, if (on.isEmpty()) 330 else 0, FastOutSlowInEasing), label = "wide"); val quiet = MaterialTheme.colorScheme.onSurfaceVariant; val ink = MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().height(80.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(wide).height(76.dp), Alignment.Center) { Stage(if (name != null) scene else "", far, f.on, Modifier.requiredSize(124.dp, 76.dp)) { on = it }; Box(Modifier.size(26.dp).onGloballyPositioned { f.to = whole(it) }) }; Spacer(Modifier.width(14.dp))
        val x by rememberInfiniteTransition(label = "light").animateFloat(-1f, 2f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "x"); val light = Brush.linearGradient(listOf(quiet, ink, quiet), Offset(x * 400 - 120, 0f), Offset(x * 400 + 120, 0f))
        Column(Modifier.weight(1f)) { if (name != null) Text(name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), maxLines = 1); val line = under(scene, step, far); if (line.isNotEmpty()) Text(line, maxLines = if (name == null) 1 else 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(brush = light)) } }
    if (out.isNotEmpty()) { val turn by animateFloatAsState(if (open) 180f else 0f, label = "see"); val s = rememberScrollState(); LaunchedEffect(out, open) { if (s.maxValue - s.value < 120 || s.value == 0) s.scrollTo(s.maxValue) }
        TextButton({ show(!open) }, Modifier.offset(x = (-8).dp).semantics { stateDescription = if (open) "Shown" else "Hidden" }, contentPadding = PaddingValues(8.dp, 4.dp), colors = ButtonDefaults.textButtonColors(contentColor = quiet)) { Box(Modifier.size(18.dp).rotate(turn)) { Icon(R.drawable.ic_down, null) }; Spacer(Modifier.width(6.dp)); Text(if (open) "Hide output" else "Show output") }
        if (open) Text(out, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).heightIn(max = 240.dp).verticalScroll(s).padding(14.dp, 10.dp), style = mono) } }
