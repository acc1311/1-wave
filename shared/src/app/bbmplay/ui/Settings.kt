package app.bbmplay.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.bbmplay.*
import app.bbmplay.data.*
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import dev.chrisbanes.haze.*
import kotlin.math.*
import app.bbmplay.audio.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.*

interface CarOptions {
    val carStatus: String
    val manualCar: Boolean
    val bluetoothCar: Boolean
    val supportsCarAudio: Boolean
    fun useManualCar(on: Boolean)
    fun useBluetoothCar(on: Boolean)
}

/** A sign on a small lens of clear glass, drawn with the same fine line as those of the bar. [on] is on the bright field of what is chosen. */
@Composable internal fun Lens(i: ImageVector, size: Dp = 38.dp, on: Boolean = false, turn: () -> Float = { 0f }) { val p = paint; 
    val shape = RoundedCornerShape(30)
    val tones = if (p.dark && !on) listOf(Color(0xFF484A4D), Color(0xFF2C2D30), Color(0xFF202124))
        else listOf(Color.White, Color(0xFFF0F0F1), Color(0xFFE3E3E5))
    Box(Modifier.size(size).background(Brush.verticalGradient(tones), shape)
        .border(1.dp, if (p.dark) Color.White.copy(.22f) else Color.Black.copy(.12f), shape),
        contentAlignment = Alignment.Center) {
        Ic(i, size * .54f, if (p.dark && !on) Color.White else Color(0xFF191C21),
            Modifier.graphicsLayer { rotationZ = turn() })
    }
}

/** A look, seen before it is chosen: a small screen with a page, its cards and its bar. */
@Composable private fun LookCard(kind: Int, name: String, on: Boolean, modifier: Modifier, pick: () -> Unit) { val p = paint; val sh = RoundedCornerShape(15.dp); val lead = p.accent
    Column(modifier.tap(RoundedCornerShape(18.dp), sink = 0.95f, role = Role.RadioButton, label = name, onClick = pick).semantics { selected = on }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.widthIn(max = 92.dp).fillMaxWidth().aspectRatio(0.66f).clip(sh).border(if (on) 2.5.dp else 1.dp, if (on) lead else p.line, sh)) { val w = size.width; val h = size.height
            fun page(dark: Boolean, black: Boolean) { val ground = if (black) Color.Black else if (dark) Color(0xFF17181F) else Color(0xFFF1F2F7); val ink = if (dark) Color.White else Color(0xFF14161A); drawRect(ground); if (!black) drawCircle(Brush.radialGradient(listOf(Color(0xFFB03AFB).copy(if (dark) 0.55f else 0.34f), Color.Transparent), Offset(w * 0.9f, h * 0.06f), w * 0.9f), w * 0.9f, Offset(w * 0.9f, h * 0.06f))
                drawRoundRect(ink.copy(0.85f), Offset(w * 0.12f, h * 0.12f), Size(w * 0.44f, h * 0.055f), CornerRadius(h)); val card = if (dark) Color.White.copy(if (black) 0.11f else 0.13f) else Color.White
                drawRoundRect(card, Offset(w * 0.12f, h * 0.24f), Size(w * 0.76f, h * 0.25f), CornerRadius(w * 0.09f)); for (k in 0..1) drawRoundRect(card, Offset(w * (0.12f + 0.40f * k), h * 0.53f), Size(w * 0.36f, h * 0.17f), CornerRadius(w * 0.08f)); drawCircle(Color(0xFFB03AFB), w * 0.075f, Offset(w * 0.25f, h * 0.365f)); drawRoundRect(ink.copy(0.35f), Offset(w * 0.38f, h * 0.345f), Size(w * 0.36f, h * 0.035f), CornerRadius(h))
                drawRoundRect(if (dark) Color(0xFF34363F) else Color.White, Offset(w * 0.12f, h * 0.82f), Size(w * 0.76f, h * 0.10f), CornerRadius(h)) }
            when (kind) { 0 -> { page(false, false); clipPath(Path().apply { moveTo(w, 0f); lineTo(w, h); lineTo(0f, h); close() }) { page(true, false) } }; 1 -> page(true, false); 2 -> page(true, true); else -> page(false, false) } }
        Spacer(Modifier.height(9.dp)); T(name, Type.small.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium), color = if (on) p.text else p.soft); Spacer(Modifier.height(6.dp))
        Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) lead else Color.Transparent).border(1.5.dp, if (on) lead else p.faint.copy(0.6f), CircleShape), contentAlignment = Alignment.Center) { if (on) Ic(Icons.Rounded.Check, 14.dp, p.onAccent) } } }

/** The settings. On a phone a list of subjects, each with a page of its own; where there is room the subjects stay at the side. */
/** A font shown in its own letters. */
@Composable private fun FontCard(app: Bbm, family: AppFont, on: Boolean, modifier: Modifier, pick: () -> Unit) { val p = paint; val sh = RoundedCornerShape(18.dp); val face = appTypeface(app, family)
    Column(modifier.tap(sh, sink = 0.97f, role = Role.RadioButton, label = family.label, onClick = pick).semantics { selected = on }.clip(sh).background(p.text.copy(if (on) 0.13f else 0.055f)).border(if (on) 2.dp else 1.dp, if (on) p.accent else p.line, sh).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { T("Aa", Type.title.copy(fontFamily = face, letterSpacing = 0.sp), Modifier.weight(1f)); if (on) Ic(Icons.Rounded.Check, 20.dp, p.accent) }
        Spacer(Modifier.height(4.dp)); T(family.label, Type.item.copy(fontFamily = face, fontSize = 15.sp), lines = 2)
        T(family.about, Type.small.copy(fontFamily = face, fontSize = 12.5.sp, lineHeight = 16.sp), color = p.soft, lines = 2)
    } }

@Composable
fun SettingsView() {
    val p = paint
    CompositionLocalProvider(LocalPaint provides p.copy(accent = p.text, onAccent = p.ground, glow = p.soft, second = p.faint)) {
        SettingsContent()
    }
}

@Composable
private fun SettingsContent() { val app = LocalApp.current; val d by app.library.data.collectAsState(); val s = d.settings; val p = paint; val menu = LocalMenu.current; val form = LocalForm.current; val still = LocalStill.current; fun set(f: (Settings) -> Settings) = app.library.settings(f)
    val sc = rememberCoroutineScope(); val both = LocalWide.current
    val subjects = Subject.entries.filter { it.here(form) }; val outer = LocalSeek.current; val seek = remember { outer ?: Seek() }
    var open by app.nav::part; val here = subjects.firstOrNull { it.id == open } ?: if (both) subjects[0] else null
    @Composable fun Group(title: String, foot: String? = null, body: @Composable () -> Unit) { Column(Modifier.widthIn(max = 720.dp + side() * 2).fillMaxWidth().padding(horizontal = side(), vertical = 10.dp).found(title, group = true)) { T(title, Type.small.copy(fontWeight = FontWeight.SemiBold), Modifier.padding(start = 18.dp, bottom = 8.dp).semantics { heading() }, p.soft); Grouped(Modifier, radius = 24.dp) { body() }; if (foot != null) T(foot, Type.small, Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp), p.soft, 2) } }
    @Composable fun Go(name: String, about: String?, i: ImageVector, f: () -> Unit) = Row(Modifier.fillMaxWidth().found(name).tap(RoundedCornerShape(16.dp), sink = 0.985f, onClick = f).padding(vertical = 14.dp, horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) { Lens(i, 36.dp); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { T(name, Type.item); if (about != null) T(about, Type.small, color = p.soft, lines = 3) }; Ic(Icons.AutoMirrored.Rounded.KeyboardArrowRight, 22.dp, p.faint) }
    // One subject: nothing to wade through.
    @Composable fun Body(part: String) { key(part) {
            @Composable fun item(what: @Composable () -> Unit) = what()
            if (part == "Look") {
                item { Group("Theme") { Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf(0, 3, 1, 2).forEach { i -> LookCard(i, Looks[i], s.look.ordinal == i, Modifier.weight(1f)) { set { it.copy(look = Look.entries[i]) } } } }
                    if (s.look == Look.Black) T("Dark pixels are switched off on an AMOLED screen", Type.small, Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally), p.soft) } } }
                item {
                    Group("Font", "Used on every page, in the player and in lyrics. Punjabi, Hindi and other letters a font lacks come from your device.") {
                        BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
                            val columns = if (maxWidth > 560.dp) 3 else if (LocalDensity.current.fontScale > 1.4f && maxWidth < 420.dp) 1 else 2
                            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppFont.entries.chunked(columns).forEach { row -> Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { family -> FontCard(app, family, s.appFont == family, Modifier.weight(1f).fillMaxHeight()) { set { it.copy(appFont = family) } } }
                                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                                } }
                            }
                        }
                    }
                }
                item { Group("Accent colour", if (s.accent == null) "Monochrome controls adapt to light and dark themes" else null) { BoxWithConstraints(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) { val n = if (maxWidth > 500.dp) 10 else 5; Column(Modifier.focusGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) { Accents.indices.chunked(n).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { r.forEach { i -> val c = Accents[i]; val on = s.accent == c; val z by animateDpAsState(if (on) 32.dp else 40.dp, spring(0.6f, 500f), label = "dot"); val ring = c?.let { Color(it) } ?: p.text
                    Box(Modifier.size(48.dp).tap(CircleShape, label = if (c == null) "Monochrome" else "Colour $i") { set { it.copy(accent = c) } }.semantics { selected = on }.drawBehind { if (on) drawCircle(ring, size.minDimension / 2 - 2.5.dp.toPx(), style = Stroke(2.5.dp.toPx())) }, contentAlignment = Alignment.Center) { Box(Modifier.size(z).clip(CircleShape).background(if (c == null) Brush.linearGradient(listOf(Color.White, Color.DarkGray, Color.Black)) else Brush.verticalGradient(listOf(lerp(ring, Color.White, 0.18f), ring)))) } } } } } } } }
                item { Group("Effects") { if (form != Form.Tv) Toggle("Frosted glass", "Blur behind sheets and panels", s.glass) { set { it.copy(glass = !it.glass) } }; if (form != Form.Tv) Toggle("Navigation glass", "Smoked glass for the bottom bar and mini-player in every theme. Off makes them solid", s.navigationGlass) { set { it.copy(navigationGlass = !it.navigationGlass) } }; Toggle("3D touch", if (form == Form.Tv) "What the remote is on lifts and catches the light" else "Buttons, cards and covers tilt under your touch", s.touch3d) { set { it.copy(touch3d = !it.touch3d) } }; Toggle("Animated reactions", "Show a face when you like, unlike or dislike a song", s.kiss) { set { it.copy(kiss = !it.kiss) } } } }
            }
            if (part == "Player") {
                item { Group("Player") {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) { T("Player", Type.item); T("What stands in the middle while a song plays", Type.small, color = p.soft); Spacer(Modifier.height(10.dp)); Segments(listOf("Cover", "Record", "Orbit"), s.stage.ordinal, Modifier.fillMaxWidth()) { i -> set { it.copy(stage = Stage.entries[i]) } } }
                    if (form != Form.Tv) Toggle("Living background", "The cover's colours and a wave of sound move behind the player", s.motion) { set { it.copy(motion = !it.motion) } }
                    if (form == Form.Phone && app.platform.floats) Toggle("Small player when you leave", "A floating window appears while music plays", s.autoFloat) { set { it.copy(autoFloat = !it.autoFloat) } }
                    if (form == Form.Phone && app.platform.floats) Choice("Shape of the small player", listOf("Cover", "Wide", "Lyrics"), s.floatShape) { i -> set { it.copy(floatShape = i) } }
                } }
                if (app.platform.locks) item { Group("Lock screen") { Toggle("Full-screen player", "Show cover art when Android allows it. Standard media controls remain available.", s.lockPlayer) { set { it.copy(lockPlayer = !it.lockPlayer, lockAsked = true) } }; if (s.lockPlayer && !app.platform.lockAllowed) Go("Optional display access", "If Android blocks this, use the standard lock screen instead", Icons.AutoMirrored.Rounded.OpenInNew) { app.platform.allowLock() } } }
            }
            if (part == "Lyrics") {
                item { Group("Lyrics") { if (form != Form.Tv) Toggle("Show lyrics in Player", "The words being sung, on the player itself", s.playerLyrics) { set { it.copy(playerLyrics = !it.playerLyrics) } }; if (form != Form.Tv) Toggle("Show lyrics in media controls", "Include the current line in notifications", s.lockLyrics) { set { it.copy(lockLyrics = !it.lockLyrics) } }; Choice("Punjabi, Hindi and Urdu songs", listOf("Original script", "Hinglish", "Both"), s.letters.ordinal) { i -> set { it.copy(letters = Letters.entries[i]) } }; Knob("Size", "${(s.lyricsSize * 100).roundToInt()} %", s.lyricsSize, 0.7f..1.5f, step = 0.05f) { v -> set { it.copy(lyricsSize = round20(v)) } }; Knob("Timing", if (s.lyricsOffset == 0) "As written" else "${if (s.lyricsOffset > 0) "Earlier" else "Later"} by ${abs(s.lyricsOffset)} ms", s.lyricsOffset.toFloat(), -1500f..1500f, 0f, 50f) { v -> set { it.copy(lyricsOffset = (v / 50).roundToInt() * 50) } } } }
            }
            if (part == "Sound") {
                item { Group("Playback") { AppVolume(Modifier.padding(horizontal = 6.dp, vertical = 14.dp)) } }
                item { Group("Master mode") {
                Toggle("Master preset", if (d.masterRestore == null)
                    "Best quality including mobile data. Bypass Studio, levelling and crossfade. Lossless requires a lossless source."
                    else "Preset applied. Turning it off restores your previous quality and Studio settings.", d.masterRestore != null) {
                    app.library.toggleMaster()
                }
            } }
            item { Group("Quality") { Go("Studio", app.soundNow()?.let { "Now: $it" } ?: "Your own sound", Icons.Rounded.Tune) { app.nav.go(Page.Studio) }; Choice(if (form == Form.Phone) "Streaming on Wi-Fi" else "Streaming", Quality.entries.map { it.label }, s.quality.ordinal, "Best takes the richest sound that YouTube Music has for a song") { i -> set { it.copy(quality = Quality.entries[i]) } }; if (form == Form.Phone) Choice("Streaming on mobile data", Quality.entries.map { it.label }, s.mobile.ordinal) { i -> set { it.copy(mobile = Quality.entries[i]) } } } }
            }
            if (part == "Car") {
                val options = app.platform as? CarOptions
                item {
                    Group("Car mode") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Lens(Icons.Rounded.DirectionsCar)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                T(options?.carStatus ?: if (app.car) "Connected" else "No car detected", Type.item)
                                T("Android Auto connects automatically.", Type.small, color = p.soft, lines = 2)
                            }
                        }
                        if (options != null) {
                            if (options.supportsCarAudio) Toggle("Detect Bluetooth car audio",
                                "Only devices identified as car kits. Nearby devices access may be required.",
                                options.bluetoothCar) { options.useBluetoothCar(!options.bluetoothCar) }
                            Toggle("Manual car mode", "Use car settings until switched off or the app restarts.",
                                options.manualCar) { options.useManualCar(!options.manualCar) }
                        }
                    }
                }
                item { Group("Playback") { val names = listOf("Same as usual") + app.sounds()
                    Choice("Sound in the car", names, if (s.carSound.isEmpty()) 0 else names.indexOf(s.carSound).coerceAtLeast(0), "Switches with the car, and back when you leave") { i -> set { it.copy(carSound = if (i == 0) "" else names[i]) } }
                    Toggle("Resume playback in the car", "Starts the last song when the car connects", s.carPlay) { set { it.copy(carPlay = !it.carPlay) } } } }
                item { Group("Android Auto") {
                    T("While parked, open Android Auto settings on your phone. Choose Customise launcher and select 1-wave. If your car only supports audio, use Bluetooth or manual car mode.",
                        Type.body, Modifier.padding(18.dp), color = p.soft, lines = 8)
                } }
            }
            if (part == "Music") {
                item { Group("Your music") {
                    Go("Your music server", if (s.serverHost.isEmpty()) "Navidrome and other Subsonic servers, lossless" else s.serverHost.substringAfter("://"), Icons.Rounded.Dns) { menu(Menu.ServerMenu) }
                    if (form != Form.Tv) Go("Bring playlists", "From Spotify, Apple Music, Deezer, Tidal, JioSaavn or a file", Icons.Rounded.FileDownload) { app.nav.go(Page.ImportPage()) }
                    Toggle("Find missing covers", "Looks up the title of your own file when it has no picture or no singer", s.findCovers) { set { it.copy(findCovers = !it.findCovers) } }
                } }
                item { Group("Discover") {
                    val r = s.region ?: app.platform.country
                    Choice("Country", Regions.map { it.second }, Regions.indexOfFirst { it.first == r }, "For charts, new releases and radio") { i -> YtMusic.region = Regions[i].first; forgetPages(); set { it.copy(region = Regions[i].first) } }
                    Toggle("Learn what I love", "From what you play, finish, repeat, like and leave. It never leaves this device", s.learns) { set { it.copy(learns = !it.learns) } }
                    Toggle("Leave out explicit songs", "Filter explicit songs from recommendations", s.hideExplicit) { set { it.copy(hideExplicit = !it.hideExplicit) } }
                } }
            }
            if (part == "Downloads") {
                item { Group("Downloads") {
                    Choice("Quality of downloads", Quality.entries.map { it.label }, s.downloads.ordinal) { i -> set { it.copy(downloads = Quality.entries[i]) } }
                    if (form == Form.Phone) Toggle("Only on Wi-Fi", "", s.downloadWifi) { set { it.copy(downloadWifi = !it.downloadWifi) } }
                    run { val menu = LocalMenu.current; val now by produceState("", s.downloadPlace) { value = withContext(Dispatchers.IO) { app.platform.placed(s.downloadPlace).name } }; Go("Download location", now, Icons.Rounded.Folder) { menu(Menu.Where) } }
                    Choice("Simultaneous downloads", listOf("1", "2", "3", "4"), s.downloadMany - 1, "More is quicker on a fast line") { i -> set { it.copy(downloadMany = i + 1) } }
                } }
                item { Group("Playback cache") {
                    val sizes = listOf(256, 512, 1024, 2048, 5120, 10240)
                    Choice("Playback cache size", sizes.map { if (it < 1024) "$it MB" else "${it / 1024} GB" }, sizes.indexOf(s.cacheMb), "Songs you heard play again without the network") { i -> set { it.copy(cacheMb = sizes[i]) } }
                    var used by remember { mutableStateOf<Long?>(null) }
                    LaunchedEffect(Unit) { used = withContext(Dispatchers.IO) { app.songs.size } }
                    Go("Clear playback cache", used?.let { "${it shr 20} MB in use" }, Icons.Rounded.CleaningServices) { app.songs.clear(); used = 0; app.say("Emptied") }
                } }
            }
            if (part == "Network") {
                item {
                    Group("Name resolution") {
                        Choice("DNS", DnsMode.entries.map { it.label }, s.dns.ordinal) { i ->
                            app.library.settings { it.copy(dns = DnsMode.entries[i]) }
                        }
                        T("Applies to new app lookups. HTTPS shares public hostnames with the selected provider. Local names use device DNS.",
                            Type.small, Modifier.padding(horizontal = 20.dp, vertical = 14.dp), color = p.soft, lines = 8)
                    }
                }
            }
            if (part == "Backup") {
                item { Group("Your data") { Go("Clear listening history", "Reset recommendations and statistics. Keep likes and playlists", Icons.Rounded.History) { menu(Menu.Quick("Forget my listening?", "Likes and playlists stay", acts = listOf(QuickAct(Icons.Rounded.Close, "Keep it") { }, QuickAct(Icons.Rounded.DeleteOutline, "Forget it all") { app.library.clearHistory(); app.say("Forgotten") }))) }; if (form != Form.Tv) { Go("Save a backup", "Likes, playlists, listening and settings in one file", Icons.Rounded.Save) { app.platform.saveText("1-wave backup.json", app.library.export()) { ok -> app.say(if (ok) "Backup saved" else "The backup wasn't saved") } }; Go("Restore a backup", "Adds to what is here and removes nothing", Icons.Rounded.SettingsBackupRestore) { app.platform.pickText { t -> runCatching { app.library.import(t) }.onSuccess { app.say("Done: $it added") }.onFailure { app.say("This isn't a 1-wave backup") } } } }  } }
            }
            if (part == "App") {
                item { val u = app.updates; Column(Modifier.widthIn(max = 720.dp + side() * 2).fillMaxWidth()) { if (u.found != null) UpdateRow(Modifier.padding(horizontal = side(), vertical = 8.dp))
                    Group("New versions", "Every file is checked before it is installed, and your library stays") { if (u.found == null) Go("Check now", u.note ?: "You have ${app.platform.version}", Icons.Rounded.SystemUpdateAlt) { sc.launch { u.look(false) } }
                        Toggle("Check for updates automatically", if (form == Form.Desk) "At the start and every few hours" else "At the start and twice a day, also when the app is closed", s.updates) { set { it.copy(updates = !it.updates) } }
                        Toggle("Download in the background", if (form == Form.Phone) "On Wi-Fi. You only have to touch Install" else "You only have to choose Install", s.updateLoad) { set { it.copy(updateLoad = !it.updateLoad) } } } } }
            }
    } }
    @Composable fun panelInsets() = if (both) pads() else PaddingValues(
        top = 4.dp, bottom = LocalFoot.current + 24.dp
    )
    /** The head of a category where the list stays at the side: its sign, its name, and what is in it. */
    @Composable fun Head(x: Subject) = Row(Modifier.fillMaxWidth().padding(horizontal = side(), vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Lens(x.icon, 46.dp); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { T(x.title, Type.title.copy(fontSize = 28.sp), Modifier.semantics { heading() }); T(x.about, Type.small, color = p.soft, lines = 2) }
    }
    @Composable fun Detail(x: Subject, modifier: Modifier) = key(x.id) {
        Rows(modifier, contentPadding = panelInsets()) {
            if (both) item { Head(x) }
            item { Column { Body(x.id) } }
        }
    }
    val tv = form == Form.Tv; val byKeys = LocalKeys.current.value || tv
    var query by rememberSaveable { mutableStateOf("") }
    val asked = query.isNotBlank()
    val found = remember(query, form, s, app.updates.found) { seekSettings(query, subjects, allSettings(app, form)) }
    val focus = LocalFocusManager.current
    val jump = remember { mutableStateOf<Pair<Int, Long>?>(null) }; val going = remember { mutableStateOf(false) }
    fun choose(x: Subject) {
        if (open == x.id && both) { if (!tv) jump.value = subjects.indexOf(x) to System.nanoTime(); return }
        open = x.id
        if (both && !tv) jump.value = subjects.indexOf(x) to System.nanoTime()
    }
    fun choose(x: Found) {
        if (!byKeys) focus.clearFocus()
        val go = x.place?.go; if (go != null) return go(app)
        choose(x.subject); seek.wanted = x.place
    }
    // A row that isn't there on this device is not waited for.
    LaunchedEffect(seek.wanted) { if (seek.wanted != null) { delay(4000); seek.wanted = null } }
    OnBack(asked && (both || here == null)) {
        query = ""
        focus.clearFocus()
    }
    val searchFocus = remember { FocusRequester() }
    var find by remember { mutableStateOf(false) }
    @Composable fun SearchSettings(modifier: Modifier) {
        LaunchedEffect(find) {
            if (find) {
                withFrameMillis { }
                runCatching { searchFocus.requestFocus() }
                find = false
            }
        }
        Field(query, "Search settings", modifier.fillMaxWidth().onPreviewKeyEvent { e -> e.key == Key.DirectionDown && e.type == KeyEventType.KeyDown && focus.moveFocus(FocusDirection.Down) }, focus = searchFocus, onDone = {
            if (tv) focus.moveFocus(FocusDirection.Down)
            else if (found.isNotEmpty() && (form == Form.Desk || found.size == 1)) choose(found.first())
            else focus.clearFocus()
        }, onChange = { query = it })
    }
    @Composable fun Brand(modifier: Modifier) {
        val shape = RoundedCornerShape(24.dp)
        Row(modifier.fillMaxWidth().tap(shape, sink = 0.985f, label = "About 1-wave") { app.nav.go(Page.About) }.raisedCard(shape).padding(if (both) 10.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(if (both) 38.dp else 50.dp)
            Spacer(Modifier.width(if (both) 11.dp else 14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) { T("1-wave", if (both) Type.item else Type.head, Modifier.weight(1f, false)); Spacer(Modifier.width(9.dp)); Premium(size = if (both) 10f else 11f) }
                T("Made by $MAKER", Type.small, Modifier.padding(top = 2.dp), p.soft, lines = 2)
            }
            Ic(Icons.AutoMirrored.Rounded.KeyboardArrowRight, 21.dp, p.faint)
        }
    }
    /** The row of the list one was on last, and the one that is open: the ways back into the list. */
    val last = remember { mutableStateOf<FocusRequester?>(null) }; val chosenRow = remember { mutableStateOf<FocusRequester?>(null) }
    /** The ways into a category: where they stand below one another, each has its own. */
    val into = remember { FocusRequester() }; val sections = remember { Subject.entries.associateWith { FocusRequester() } }
    fun enter() = runCatching { (if (tv) into else sections.getValue(here!!)).requestFocus() }
    val spot = LocalSpot.current
    /** One line of the list: a category, or something the search found. */
    @Composable fun Line(icon: ImageVector, name: String, about: String?, now: String, chosen: Boolean, end: Boolean, reached: (() -> Unit)?, pick: () -> Unit) {
        val shape = RoundedCornerShape(if (both) 16.dp else 20.dp); val handle = remember { FocusRequester() }
        if (chosen) DisposableEffect(Unit) { chosenRow.value = handle; if (tv && spot != null && spot.value == null) spot.value = handle; onDispose { if (chosenRow.value === handle) chosenRow.value = null } }
        DisposableEffect(Unit) { onDispose { if (last.value === handle) last.value = null } }
        var on by remember { mutableStateOf(false) }
        // A remote and the arrow keys show a category as soon as they are on it; those who only pass by open nothing.
        if (reached != null && byKeys && on && !chosen) LaunchedEffect(Unit) { delay(180); reached() }
        Row(
            Modifier.fillMaxWidth().focusRequester(handle).onFocusChanged { on = it.isFocused; if (it.isFocused) last.value = handle }
                .tap(shape, sink = 0.985f, role = if (both && reached != null) Role.Tab else Role.Button, label = name, onClick = pick)
                .semantics { if (both && reached != null) selected = chosen }
                .then(if (chosen) Modifier.background(p.text.copy(.10f), shape) else Modifier)
                .heightIn(min = if (tv) 54.dp else if (both) 48.dp else 68.dp).padding(start = if (both) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Lens(icon, if (tv) 36.dp else if (both) 32.dp else 40.dp, on = chosen)
            Spacer(Modifier.width(if (both) 11.dp else 14.dp))
            Row(Modifier.weight(1f).drawBehind {
                if (!end && !both) drawLine(p.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }.heightIn(min = if (both) 0.dp else 68.dp).padding(vertical = 8.dp).padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(name, Type.item, lines = 2)
                    if (about != null) T(about, Type.small, Modifier.padding(top = 1.dp), color = p.soft, lines = 2)
                }
                if (now.isNotEmpty() && LocalDensity.current.fontScale < 1.3f) T(now, Type.small, Modifier.padding(start = 8.dp).widthIn(max = 96.dp), if (chosen) p.text else p.soft)
                if (!both) { Spacer(Modifier.width(3.dp)); Ic(Icons.AutoMirrored.Rounded.KeyboardArrowRight, 20.dp, p.faint) }
            }
        }
    }
    @Composable fun Panel(title: String, modifier: Modifier = Modifier, body: @Composable () -> Unit) {
        Column(modifier.fillMaxWidth().padding(vertical = if (both) 6.dp else 8.dp)) {
            T(title, Type.small.copy(fontWeight = FontWeight.SemiBold), Modifier.padding(start = 14.dp, bottom = 6.dp).semantics { heading() }, p.soft)
            Column(Modifier.fillMaxWidth().background(p.panel, RoundedCornerShape(if (both) 20.dp else 24.dp)).padding(4.dp)) { body() }
        }
    }
    @Composable fun Shelf(title: String, entries: List<Subject>, modifier: Modifier = Modifier) = Panel(title, modifier) {
        entries.forEachIndexed { i, x -> key(x.id) { Line(x.icon, x.title, if (both) null else x.about, x.now(app, s), both && x == here, i == entries.lastIndex, if (both) ({ choose(x) }) else null) {
            if (both && tv) { if (open != x.id) choose(x); enter() } else choose(x)
        } } }
    }
    @Composable fun Results(modifier: Modifier = Modifier) {
        if (found.isEmpty()) Column(modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Lens(Icons.Rounded.Search, 46.dp); T("No settings found", Type.item, Modifier.padding(top = 12.dp)); T("Try a different word", Type.small, color = p.soft)
        } else Panel(if (found.size == 1) "1 result" else "${found.size} results", modifier) {
            found.forEachIndexed { i, x -> key(x.key) { Line(x.subject.icon, x.name, x.place?.let { it.at.ifEmpty { x.subject.title } } ?: x.subject.about, "", false, i == found.lastIndex, null) { choose(x) } } }
        }
    }
    // Android moves the focus with the arrow keys by itself; a window only does so with Tab.
    val arrows = if (form != Form.Desk) Modifier else Modifier.onKeyEvent { e ->
        val way = when (e.key) { Key.DirectionUp -> FocusDirection.Up; Key.DirectionDown -> FocusDirection.Down; Key.DirectionLeft -> FocusDirection.Left; Key.DirectionRight -> FocusDirection.Right; else -> null }
        way != null && !e.isCtrlPressed && !e.isMetaPressed && !e.isAltPressed && e.type == KeyEventType.KeyDown && focus.moveFocus(way)
    }
    if (both) CompositionLocalProvider(LocalSeek provides seek) { var within by remember { mutableStateOf(false) }
        if (form == Form.Desk) DisposableEffect(Unit) { val f = { !within && runCatching { chosenRow.value?.requestFocus() == true }.getOrDefault(false) }; app.nav.begin = f; onDispose { if (app.nav.begin === f) app.nav.begin = null } }
        Row(Modifier.fillMaxSize().onFocusChanged { within = it.hasFocus }.then(arrows)) {
        val edge = side()
        Column(
            Modifier.width(if (tv) 336.dp else 316.dp).fillMaxHeight()
                // Right leads into the category, and Left out of it to where it stands in the list.
                .focusProperties { onExit = { if (requestedFocusDirection == FocusDirection.Right) enter() } }
                .focusGroup().roll().padding(pads()).padding(start = edge)
        ) {
            T("Settings", Type.title, Modifier.padding(vertical = 10.dp, horizontal = 4.dp).semantics { heading() })
            SearchSettings(Modifier.padding(bottom = 8.dp))
            if (asked) Results() else {
                if (app.updates.found != null) UpdateRow(Modifier.padding(bottom = 8.dp), slim = true)
                subjects.groupBy { it.shelf }.forEach { (name, entries) -> key(name) { Shelf(name, entries) } }
                Brand(Modifier.padding(top = 10.dp))
            }
        }
        var inDetails by remember { mutableStateOf(false) }
        fun toList() = listOf(last.value, chosenRow.value).any { it != null && runCatching { it.requestFocus() }.getOrDefault(false) } || runCatching { searchFocus.requestFocus() }.getOrDefault(false)
        val page = Modifier.weight(1f).fillMaxHeight().onFocusChanged { inDetails = it.hasFocus }.focusRequester(into)
            .focusProperties { onExit = { if (requestedFocusDirection == FocusDirection.Left) (last.value ?: chosenRow.value)?.requestFocus() } }.focusGroup()
        // With a mouse or a finger all of it is one page: whoever goes on moving comes to the next section, and the list at the side keeps up. A remote has one section at a time.
        if (!tv) { val st = rememberLazyListState(subjects.indexOf(here).coerceAtLeast(0))
            // The section that has reached the upper third is the one that is read; at the very end it is the last.
            LaunchedEffect(st) { snapshotFlow { if (!st.isScrollInProgress) null else if (!st.canScrollForward) subjects.lastIndex else { val i = st.layoutInfo; val line = i.viewportStartOffset + (i.viewportEndOffset - i.viewportStartOffset) / 3; i.visibleItemsInfo.lastOrNull { it.offset <= line }?.index ?: 0 } }.collect { i -> if (i != null && !going.value && seek.wanted == null) subjects.getOrNull(i)?.let { open = it.id } } }
            LaunchedEffect(jump.value) { val i = jump.value?.first ?: return@LaunchedEffect; going.value = true; try { if (still || kotlin.math.abs(i - st.firstVisibleItemIndex) > 1) st.scrollToItem(i) else st.animateScrollToItem(i) } finally { going.value = false } }
            Rows(page, st, pads()) { items(subjects.size, key = { subjects[it].id }) { i -> Column((if (i == subjects.lastIndex) Modifier.fillParentMaxHeight(0.6f) else Modifier.padding(bottom = 26.dp)).focusRequester(sections.getValue(subjects[i])).focusGroup()) { Head(subjects[i]); Body(subjects[i].id) } } } }
        else {
            OnBack(inDetails) { toList() }
            AnimatedContent(here!!.id, page, transitionSpec = { if (still) EnterTransition.None togetherWith ExitTransition.None else (fadeIn(tween(160)) + slideInVertically(spring(1f, 600f)) { it / 40 }) togetherWith fadeOut(tween(60)) }, label = "subject") { id -> Detail(subjects.first { it.id == id }, Modifier.fillMaxSize()) }
        }
    } }
    else CompositionLocalProvider(LocalSeek provides seek) {
        val list = rememberLazyListState()
        OnBack(here != null) { open = "" }
        // Keep the top level and search reachable even inside a long settings page.
        Column(Modifier.fillMaxSize().then(arrows).padding(top = LocalHead.current)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = side(), vertical = 6.dp)
                    .heightIn(min = 54.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundB(Icons.AutoMirrored.Rounded.ArrowBack,
                    if (here != null) "Back to settings" else if (query.isNotEmpty()) "Clear search" else "Back",
                    48.dp, 24.dp, color = p.text, fill = p.panel) {
                    focus.clearFocus()
                    when {
                        here != null -> open = ""
                        query.isNotEmpty() -> query = ""
                        else -> app.nav.back()
                    }
                }
                Spacer(Modifier.width(14.dp))
                T(here?.title ?: "Settings", Type.head.copy(fontSize = 23.sp, lineHeight = 28.sp), Modifier.weight(1f).padding(vertical = 4.dp).semantics { heading() }, lines = 2)
                if (here != null) RoundB(Icons.Rounded.Search, "Find a setting", 48.dp, 23.dp, color = p.text) {
                    open = ""
                    find = true
                }
            }
            LaunchedEffect(find, here?.id) {
                if (find && here == null) list.scrollToItem(0)
            }
            AnimatedContent(here?.id.orEmpty(), Modifier.fillMaxWidth().weight(1f).sweep(steps = false) { w -> w < 0 && app.nav.back() }, transitionSpec = { if (still) EnterTransition.None togetherWith ExitTransition.None else { val w = if (targetState.isEmpty()) -1 else 1; (slideInHorizontally(spring(0.95f, 420f)) { (if (w > 0) it else it / 4) * w } + fadeIn(tween(160))) togetherWith (slideOutHorizontally(spring(1f, 420f)) { -(if (w > 0) it / 4 else it) * w } + fadeOut(tween(180))) } }, label = "subject") { id -> val x = subjects.firstOrNull { it.id == id }
                if (x != null) Detail(x, Modifier.fillMaxSize()) else Rows(Modifier.fillMaxSize(), list, panelInsets()) {
                    item("search") { SearchSettings(Modifier.padding(horizontal = side(), vertical = 8.dp)) }
                    if (asked) item("results") { Results(Modifier.padding(horizontal = side())) } else {
                        if (app.updates.found != null) item("update") { UpdateRow(Modifier.padding(horizontal = side(), vertical = 6.dp)) }
                        item("about") { Brand(Modifier.padding(horizontal = side(), vertical = 6.dp)) }
                        subjects.groupBy { it.shelf }.forEach { (title, entries) ->
                            item(title) { Shelf(title, entries, Modifier.padding(horizontal = side())) }
                        }
                    }
                }
            }
        }
    }
}
