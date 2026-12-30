package app.bbmplay

import androidx.compose.ui.graphics.*
import app.bbmplay.ui.*
import app.bbmplay.ui.Paint
import org.junit.Assert.*
import org.junit.Test

/** Names of songs, albums and singers can be read with every theme, every accent and any cover. */
class ReadTest {
    private fun each(f: (String, Paint) -> Unit) { val hues = (0 until 360 step 15).flatMap { h -> listOf(0.0f, 0.4f, 0.7f, 1f).flatMap { s -> listOf(0.15f, 0.35f, 0.5f, 0.65f, 0.9f).map { l -> Color.hsl(h.toFloat(), s, l) } } }
        for ((i, c) in hues.withIndex()) for (second in listOf(hues[(i * 7 + 31) % hues.size], hues[(i * 13 + 5) % hues.size])) for ((n, d, b, tv) in listOf(L("light", false, false, false), L("dark", true, false, false), L("black", true, true, false), L("tv", true, false, true)))
            f("$n ${Integer.toHexString(c.toArgb())}", paintOf(d, b, tv, c, second, lerp(c, Color.Black, 0.8f), c)) }
    private data class L(val n: String, val d: Boolean, val b: Boolean, val tv: Boolean)
    @Test fun namesOnEveryPage() { var least = 99f; each { n, p -> for (g in grounds(p.dark, p.pure, p.ground, p.high, p.text, p.glow, p.second) + p.panel) { for ((w, c, m) in listOf(Triple("title", p.text, 4.5f), Triple("singer", p.name, 4.5f), Triple("album", p.soft, 4.4f), Triple("accent", p.accent, 4.4f), Triple("faint", p.faint, 3f))) { val k = contrast(c, g); if (w == "album" || w == "singer") least = minOf(least, k); assertTrue("$n: $w has $k", k >= m) } } }; println("least contrast of a name: $least") }
    @Test fun namesOnPlates() { var least = 99f; each { n, p -> for (q in listOf(p, staged(p))) { val (a, b) = plate(q); for (g in listOf(a, b)) { val k = contrast(q.text, g); least = minOf(least, k); assertTrue("$n: plate has $k", k >= 4.5f) } } }; println("least contrast on a plate: $least") }
    @Test fun whiteWordsOnThePlayer() { each { n, p -> for (c in listOf(p.glow, p.second)) { val g = lerp(calm(c), Color.Black, 0.16f); for (a in listOf(1f, 0.90f)) { val k = contrast(lerp(g, Color.White, a), g); assertTrue("$n: player has $k", k >= 4.4f) } } } }

    private val looks = listOf(L("light", false, false, false), L("dark", true, false, false), L("black", true, true, false), L("tv", true, false, true))
    /** The page as the app paints it: neutral, with one accent. */
    private fun page(l: L, accent: Long?): Paint { val glow = pageGlow(l.d); return paintOf(l.d, l.b, l.tv, glow, pageShade(l.d), Color.Black, glow).accented(accent) }
    @Test fun everyAccentInEveryTheme() { assertEquals(10, Accents.size); assertEquals(10, Accents.map { it.key }.toSet().size)
        for (l in looks) for (a in Accents.map { it.key } + null) { val p = page(l, a); val n = "${l.n} ${accentOf(a)?.name}"
            for (g in p.accentGrounds()) assertTrue("$n on ${Integer.toHexString(g.toArgb())}: ${contrast(p.accent, g)}", contrast(p.accent, g) >= 4.4f)
            assertTrue("$n: words on the accent", contrast(p.onAccent, p.accent) >= 4.5f); assertTrue("$n: words on a button", contrast(p.onFill, p.fill) >= 4.5f)
            if (l.d) assertTrue("$n: a button on the page", contrast(p.fill, p.ground) >= 3f) } }
    @Test fun anOldAccentFindsItsSuccessor() { for (old in listOf(0xFFFF7A45, 0xFFFF4D6D, 0xFFE0368C, 0xFFA855F7, 0xFF5B6CFF, 0xFF1FA2FF, 0xFF14B8A6, 0xFF22B455, 0xFFE5B100)) assertTrue(accentOf(old) in Accents); assertNull(accentOf(null)) }
    @Test fun moodsCanBeRead() { for (h in 0 until 360 step 15) for (s in listOf(0f, 0.5f, 1f)) for (v in listOf(0.2f, 0.5f, 0.8f)) for (l in looks) { val p = page(l, null); val (a, b) = moodGround(Color.hsl(h.toFloat(), s, v), l.d); for (g in listOf(a, b)) assertTrue("${l.n} $h $s $v: ${contrast(p.text, g)}", contrast(p.text, g) >= 4.5f) } }
}
