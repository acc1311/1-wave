package app.bbmplay

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.*
import app.bbmplay.data.*
import app.bbmplay.ui.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.roundToInt

/** The player's panel, the double tap, the fonts and the numbers, touched as by a hand. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class PanelShots {
    init { Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).copyPixelsToBuffer(java.nio.ByteBuffer.allocateDirect(16)); androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(!BuildConfig.TV) }
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val app get() = (rule.activity.application as BbmApplication).bbm
    private fun pass(ms: Long) { rule.mainClock.autoAdvance = false; rule.mainClock.advanceTimeBy(ms); Thread.sleep(40) }
    private fun snap(n: String) { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b)); File(System.getProperty("java.io.tmpdir"), "bbm-android-$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } }
    private fun ui(f: () -> Unit) { rule.runOnUiThread(f); pass(700) }
    private fun song(i: Int, title: String = "Song $i") = Track("local$i-long", title, listOf(Ref("Ammy Virk", "UC$i")), seconds = 244)
    private fun ready() { Assume.assumeTrue(app.platform.form == Form.Phone); org.robolectric.Shadows.shadowOf(rule.activity.application).declareComponentUnbindable(android.content.ComponentName(rule.activity, PlayService::class.java))
        app.library.settings { it.copy(glass = false, navigationGlass = false, welcomed = true, look = Look.Dark, motion = false) }; pass(1200) }

    @Test fun thePlayersPanel() { ready()
        ui { app.player.play(listOf(song(1, "Qismat"), song(2)), 0, "Road trip"); app.nav.open = true }; pass(1200); snap("now")
        rule.onNodeWithContentDescription("Volume and controls").performClick(); pass(900); snap("controls")
        fun volume() = (app.library.data.value.settings.volume * 100).roundToInt()
        rule.onNodeWithText("Night").performClick(); pass(300); assertEquals(5, volume()); rule.onNodeWithContentDescription("Volume up one percent").performClick(); pass(300); assertEquals(6, volume())
        rule.onNodeWithText("Mute").performClick(); pass(300); assertEquals(0, volume()); rule.onNodeWithText("Unmute").performClick(); pass(300); assertEquals(6, volume())
        rule.onNodeWithContentDescription("1-wave volume").performTouchInput { swipe(Offset(width * 0.1f, centerY), Offset(width * 0.6f, centerY), 200) }; pass(300); assertEquals(60f, volume().toFloat(), 3f)
        assertTrue(rule.onAllNodesWithText("Reset").fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText("1.5×").performClick(); pass(500); assertEquals(1.5f, app.library.data.value.sound.speed); snap("controls-fast")
        rule.onNodeWithText("Reset").performClick(); pass(500); assertEquals(1f, app.library.data.value.sound.speed)
        app.library.sound { it.copy(speed = 1.25f) }; rule.onNodeWithContentDescription("Close").performClick(); pass(900); snap("now-fast")
        rule.onNodeWithText("1.25×, reset").performClick(); pass(500); assertEquals(1f, app.library.data.value.sound.speed) }

    @Test fun tapsOnTheCover() { ready()
        ui { app.player.play(listOf(song(1), song(2)), 0); app.nav.open = true }; pass(1000)
        val cover = rule.onNodeWithContentDescription("Show lyrics"); val shown = { s: String -> rule.onAllNodesWithText(s, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        fun taps(n: Int, x: Float) { cover.performTouchInput { repeat(n) { if (it > 0) advanceEventTime(110); down(Offset(width * x, centerY)); advanceEventTime(30); up() } }; pass(260) }
        taps(2, 0.8f); assertTrue(shown("10 seconds")); assertNotEquals("lyrics", app.nav.side); pass(1500)
        taps(4, 0.8f); assertTrue(shown("30 seconds")); snap("skip"); pass(1500)
        taps(3, 0.2f); assertTrue(shown("20 seconds")); snap("skip-back"); assertNotEquals("lyrics", app.nav.side); pass(1500)
        // One touch still opens the words, and a sweep still leads there.
        taps(1, 0.5f); pass(900); assertEquals("lyrics", app.nav.side); ui { app.nav.side = "cover" }; pass(500)
        cover.performTouchInput { swipe(Offset(width * 0.8f, centerY), Offset(width * 0.1f, centerY), 200) }; pass(700); assertEquals("lyrics", app.nav.side) }

    @Test fun numbersAndSweeps() { ready(); val songs = (1..14).map { song(it) }
        ui { songs.forEachIndexed { i, t -> repeat(1 + i % 4) { app.library.listened(t, 200 + 20 * i) } }
            // As if it had been going on for a year.
            val f = Library::class.java.getDeclaredField("_history").apply { isAccessible = true }; @Suppress("UNCHECKED_CAST") val h = f.get(app.library) as kotlinx.coroutines.flow.MutableStateFlow<List<Play>>; val now = System.currentTimeMillis()
            h.value = (0..400).map { k -> val back = if (k < 60) k * 11L else if (k < 160) k * 6L else k * 21L; Play(now - back * 3_600_000L, 90 + k * 37 % 200, songs[k % 14].id, songs[k % 14].title, "Singer ${k % 9}") }; app.nav.go(Page.Rotation) }; pass(1200); snap("numbers")
        fun at(name: String) = rule.onNodeWithContentDescription(name).assertIsSelected()
        fun sweep(left: Boolean) { rule.onRoot().performTouchInput { val a = Offset(width * 0.75f, height * 0.5f); val b = Offset(width * 0.2f, height * 0.5f); if (left) swipe(a, b, 220) else swipe(b, a, 220) }; pass(1200) }
        at("Month"); sweep(true); at("Year"); snap("numbers-year"); sweep(true); at("All time"); sweep(true); at("All time"); sweep(false); sweep(false); sweep(false); at("Week"); snap("numbers-week")
        ui { app.library.settings { it.copy(look = Look.Light) } }; snap("numbers-light"); sweep(false); assertNotEquals(Page.Rotation, app.nav.current.page) }

    @Test fun everyFont() { ready()
        ui { app.library.like(song(1, "ਕਿਸਮਤ Qismat")); app.library.like(song(2, "किस्मत बदल दी")); app.library.like(song(3, "قسمت")); app.library.like(song(4, "The Quick Brown Fox")); app.nav.part = "Look"; app.nav.go(Page.SettingsPage) }; pass(900)
        val seen = HashSet<Int>()
        for (f in AppFont.entries) { app.library.settings { it.copy(appFont = f) }; ui { app.nav.go(Page.Mine2("liked")) }; pass(600); snap("font-${f.name}")
            val b = android.graphics.BitmapFactory.decodeFile(File(System.getProperty("java.io.tmpdir"), "bbm-android-font-${f.name}.png").path); val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height); assertTrue("${f.name} looks like another font", seen.add(px.contentHashCode())) }
        ui { app.library.settings { it.copy(appFont = AppFont.Jakarta) }; app.nav.part = "Look"; app.nav.go(Page.SettingsPage) }; pass(900); rule.onNodeWithText("Poppins").performScrollTo(); pass(500); snap("fonts"); rule.onNodeWithText("Poppins").performClick(); pass(400); assertEquals(AppFont.Poppins, app.library.data.value.settings.appFont) }

    private fun sizes(n: String) { ready(); app.library.settings { it.copy(appFont = AppFont.Poppins) }; app.library.sound { it.copy(speed = 1.25f) }
        ui { app.player.play(listOf(song(1, "Qismat"), song(2)), 0, "A playlist with quite a long name for this place"); app.nav.open = true }; pass(1000); snap("now-$n")
        rule.onAllNodesWithContentDescription("Volume and controls").onFirst().let { x -> if (x.fetchSemanticsNodeOrNull() != null) x.performClick() else rule.onAllNodesWithContentDescription("Controls").onLast().performClick() }; pass(900); snap("controls-$n"); rule.onNodeWithText("Volume").assertIsDisplayed()
        rule.onNodeWithText("Reset").performScrollTo().assertIsDisplayed()
        ui { app.library.settings { it.copy(look = Look.Light) }; rule.activity.onBackPressedDispatcher.onBackPressed(); app.nav.open = false; app.nav.go(Page.Rotation) }; snap("numbers-$n"); app.library.sound { it.copy(speed = 1f) } }
    private fun SemanticsNodeInteraction.fetchSemanticsNodeOrNull() = runCatching { fetchSemanticsNode() }.getOrNull()
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun aSmallPhone() = sizes("small")
    @Test @Config(qualifiers = "w411dp-h891dp-xhdpi", fontScale = 1.3f) fun largeLetters() = sizes("large")
    @Test @Config(qualifiers = "w1280dp-h800dp-land-mdpi") fun aTablet() = sizes("tablet")
}
