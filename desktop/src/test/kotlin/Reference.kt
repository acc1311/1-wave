package app.bbmplay

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import app.bbmplay.data.*
import app.bbmplay.ui.*
import dev.chrisbanes.haze.*

/** Two columns of covers with their titles, and the bar where it lies in the reference picture. */
@Composable internal fun Reference(app: Bbm, covers: List<String>) = CompositionLocalProvider(LocalApp provides app) { BbmTheme(app, Form.Phone, false, null, false) { val haze = remember { HazeState() }
    CompositionLocalProvider(LocalHaze provides haze, LocalMenu provides {}) { Box(Modifier.fillMaxSize()) {
        Column(Modifier.requiredHeight(420.dp).offset(y = (-76).dp).hazeSource(haze).background(Color(0xFF111112))) { for (r in 0..1) { Row { for (c in 0..1) Column(Modifier.weight(1f)) { Art(covers[r * 2 + c], Modifier.fillMaxWidth().height(if (r == 0) 122.dp else 200.dp), androidx.compose.ui.graphics.RectangleShape)
            Column(Modifier.padding(horizontal = 9.dp)) { T(listOf("Islam Makhachev's", "the audacity to complain")[c], Type.item, color = Color.White); T(listOf("EMOTIONAL Comeback", "when he wasn't ready for...")[c], Type.item, color = Color.White) } } } } }
        Box(Modifier.align(Alignment.TopCenter).offset(y = 27.dp)) { FootBar(app, remember { Fold(1f, true) }, tabs, Modifier.fillMaxWidth(0.9f)) { _, _ -> } } } } } }
