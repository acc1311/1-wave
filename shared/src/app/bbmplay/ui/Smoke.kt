package app.bbmplay.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.*
import app.bbmplay.*
import dev.chrisbanes.haze.*

/** The smoked glass of the bars at the foot. It is one material with one look: no theme, light or dark, changes it. */
object Smoke {
    /**
     * How much of the light comes through. What is dark behind the glass passes almost whole and white is halved, so the page is plain to see on black and on white alike, and white signs keep three to one.
     * A pane with words on it holds back a little more: small words need four and a half to one.
     */
    const val SIGNS = 1.0f; const val WORDS = 0.87f
    /** The same for white where no program of ours can run on the graphics chip. */
    const val KEEPS = 0.50f; const val KEEPS_WORDS = 0.565f
    /** With the glass switched off, for those who want calm behind the signs. */
    val Solid = Color(0xFF17181B)

    /**
     * What a thick pane does to the picture behind it: near the rim it is bent inwards, as in a lens, a trace apart for red and blue, and colours stay rich though the glass is dark.
     * It only reads from inside the pane, so nothing beyond the bar has to be drawn for it. The same text runs as AGSL on Android and as SkSL on a desktop.
     */
    const val LENS = """
uniform shader content;
uniform float2 size;
uniform float edge;
uniform float depth;
uniform float through;
half4 main(float2 p) {
    float r = min(size.x, size.y) * 0.5;
    float2 c = p - size * 0.5;
    float2 q = abs(c) - (size * 0.5 - float2(r, r));
    float2 o = max(q, float2(0.0, 0.0));
    float inside = r - length(o) - min(max(q.x, q.y), 0.0);
    float t = clamp(1.0 - inside / edge, 0.0, 1.0);
    float bend = (1.0 - sqrt(max(1.0 - t * t, 0.0))) * depth;
    float2 n = o / max(length(o), 0.001) * sign(c);
    float2 low = float2(0.5, 0.5);
    float2 high = size - low;
    half4 g = content.eval(clamp(p - n * bend, low, high));
    half red = content.eval(clamp(p - n * bend * 0.94, low, high)).r;
    half blue = content.eval(clamp(p - n * bend * 1.06, low, high)).b;
    half3 x = half3(red, g.g, blue);
    half grey = dot(x, half3(0.2126, 0.7152, 0.0722));
    x = clamp(mix(half3(grey), x, 1.25), 0.0, 1.0) * half(through) / (1.0 + grey);
    return half4(min(x, half3(g.a)), g.a);
}
"""
}

/** Makes the lens for a pane of this size. It is asked again whenever the pane changes its size, so the program behind it is kept. */
fun interface GlassLens { fun of(width: Float, height: Float, edge: Float, depth: Float, through: Float): RenderEffect }

/** The colours of what stands on smoked glass: white on graphite in every theme. */
fun smoked(p: Paint): Paint = staged(p).copy(ground = Color(0xFF101114), panel = Color(0xFF1A1B1E), soft = Color.White.copy(0.95f), faint = Color.White.copy(0.66f), accent = if (p.accent.luminance() < 0.22f) Color.White else p.accent, onAccent = if (p.accent.luminance() < 0.22f) Color.Black else p.onAccent)

@Composable fun OnSmoke(content: @Composable () -> Unit) { val w = smoked(paint)
    CompositionLocalProvider(LocalPaint provides w) { ProvideTextStyle(LocalTextStyle.current.copy(color = Color.White), content) } }

/**
 * The pane itself, laid under what a bar holds. It steps down with the device: a live blur with a lens, a live blur, clear dark glass without either, and a solid pane when the glass is switched off.
 * It has a switch of its own and does not ask whether sheets are frosted.
 */
@Composable
fun BoxScope.SmokePane(/** Words stand on it: what lies behind melts further, so that the two are never read together. */ words: Boolean = false, lift: Dp = 10.dp, /** Milky instead of clear, for places where only soft colour lies behind: clear glass would not be seen there. */ frost: Boolean = false) {
    val app = LocalApp.current; val haze = LocalHaze.current; val d by app.library.data.collectAsState(); val glass = d.settings.navigationGlass
    val live = glass && haze != null && app.platform.blurs && !app.light && LocalForm.current != Form.Tv
    val lens = remember(live) { if (live) app.platform.lens() else null }
    if (live) Box(Modifier.matchParentSize().shadow(lift, CircleShape, clip = false).clip(CircleShape)
        .then(if (lens != null) Modifier.graphicsLayer { if (size.minDimension >= 2f) renderEffect = lens.of(size.width, size.height, size.minDimension * 0.40f, size.minDimension * 0.46f, if (words) Smoke.WORDS else Smoke.SIGNS) } else Modifier)
        .hazeEffect(haze!!) { blurRadius = (if (skiko) 0.8.dp else 2.2.dp) * if (frost) 9f else if (words) 3.4f else 1f; noiseFactor = 0f; inputScale = if (skiko) HazeInputScale.Fixed(0.5f) else HazeInputScale.Auto; backgroundColor = Color.Black; tints = if (lens != null) emptyList() else listOf(HazeTint(Color.Black.copy(if (words) Smoke.KEEPS_WORDS else Smoke.KEEPS))) })
    else Box(Modifier.matchParentSize().clip(CircleShape).background(if (glass) Color(0xFF060709).copy(if (words) Smoke.KEEPS_WORDS else Smoke.KEEPS) else Smoke.Solid))
    if (frost && glass) Box(Modifier.matchParentSize().clip(CircleShape).background(Frost))
    Box(Modifier.matchParentSize().smokeRim(frost && glass))
}

/** Light caught in the milk of the pane: most of it under the upper edge, a little rising again from below. */
private val Frost = Brush.verticalGradient(0f to Color.White.copy(0.25f), 0.45f to Color.White.copy(0.13f), 0.8f to Color.White.copy(0.11f), 1f to Color.White.copy(0.18f))

/** The body of the glass gets darker right before its edge, and the edge catches a hair of light, most of it above. */
private fun Modifier.smokeRim(bright: Boolean = false): Modifier = drawWithCache {
    val r = size.minDimension / 2; val fine = 0.9.dp.toPx(); val band = 4.5.dp.toPx()
    val light = Brush.verticalGradient(0f to Color.White.copy(if (bright) 0.68f else 0.42f), 0.35f to Color.White.copy(if (bright) 0.24f else 0.14f), 0.7f to Color.White.copy(if (bright) 0.16f else 0.10f), 1f to Color.White.copy(if (bright) 0.44f else 0.30f))
    val sheen = Brush.verticalGradient(0f to Color.White.copy(0.07f), 0.5f to Color.White.copy(0.015f), 1f to Color.Transparent)
    onDrawBehind {
        drawRoundRect(sheen, Offset.Zero, size, cornerRadius = CornerRadius(r))
        for (k in 1..3) { val w = band * k / 3; drawRoundRect(Color.Black.copy(0.10f), Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(r - w / 2), style = Stroke(w)) }
        drawRoundRect(light, Offset(fine / 2, fine / 2), Size(size.width - fine, size.height - fine), CornerRadius(r - fine / 2), style = Stroke(fine))
    }
}
