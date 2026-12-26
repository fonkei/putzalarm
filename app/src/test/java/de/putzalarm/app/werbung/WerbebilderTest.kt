package de.putzalarm.app.werbung

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import de.putzalarm.app.audio.Sfx
import de.putzalarm.app.audio.Voice
import de.putzalarm.app.data.Child
import de.putzalarm.app.data.Sensitivity
import de.putzalarm.app.data.outfit
import de.putzalarm.app.data.chestTreasure
import de.putzalarm.app.ui.art.Buersti3D
import de.putzalarm.app.ui.art.LocalOutfit
import de.putzalarm.app.ui.art.Outfit
import de.putzalarm.app.ui.screens.BrushDemo
import de.putzalarm.app.ui.screens.BrushScreen
import de.putzalarm.app.ui.screens.LocalBrushDemo
import de.putzalarm.app.ui.theme.PutzalarmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Rendert Werbebilder (Playstore, Videos) aus den echten Bildschirmen der App, ohne Tablet und ohne Kamera.
 * Aufruf: WERBEBILDER=/pfad ./gradlew :app:testDebugUnitTest --tests '*WerbebilderTest*'
 * Beim Putzen zeigt eine gezeichnete Platzhalter-Figur ([Platzhalter]) statt des Kamerabilds.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-xhdpi")
class WerbebilderTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val out = File(System.getenv("WERBEBILDER") ?: "build/werbebilder").apply { mkdirs() }
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun shot(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("Bild: $name")
    }

    private fun advance(ms: Long) {
        var left = ms
        while (left > 0) { val s = minOf(16L, left); rule.mainClock.advanceTimeBy(s); left -= s }
    }

    private fun show(outfit: Outfit = Outfit(), content: @Composable () -> Unit) {
        Buersti3D.enabled = false
        de.putzalarm.app.ui.art.Sprites.init(ctx.resources, ctx.packageName)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            PutzalarmTheme { CompositionLocalProvider(LocalOutfit provides outfit) { content() } }
        }
    }

    private val voice by lazy { Voice(ctx) }
    private val sfx by lazy { Sfx(ctx) }
    private val day = 86_400_000L
    /** Beispielkind mit viel Fortschritt (erfundene Daten, kein echtes Kind). */
    private fun sample(name: String = "Lena", costume: String = "gold") = Child(
        id = "werbung", name = name, age = 5,
        avatar = 0, stickers = (0 until 40).toList() + listOf(64, 66), monsters = 1480,
        sessions = (0 until 30).map { System.currentTimeMillis() - it * day / 2 }, stars = System.getenv("WERBE_STERNE")?.toIntOrNull() ?: 900, costume = costume, cape = 0,
        bossWins = listOf(0, 1, 2), giantWins = listOf(0, 1, 2, 3, 8, 9), mapSteps = 14,
        chases = (0 until 20).associateWith { it * 2 },
    )

    private fun brushing(child: Child, giant: de.putzalarm.app.data.Giant? = null, prefix: String, every: Long, total: Long, keep: (de.putzalarm.app.ui.screens.SuperMove) -> Boolean = { true }) {
        val prefs = ctx.getSharedPreferences("supermove_test", android.content.Context.MODE_PRIVATE)
        System.getenv("WERBE_START")?.toIntOrNull()?.let { prefs.edit().putInt("next", it).commit() }
        show(child.outfit) {
            CompositionLocalProvider(LocalBrushDemo provides BrushDemo(Offset(0.5f, 0.56f)) { Platzhalter() }) {
                BrushScreen(child, cameraAllowed = true, sensitivity = Sensitivity.NORMAL, showMeter = false, music = false,
                    superMoves = true, voice = voice, sfx = sfx, giant = giant, onFinished = {}, onQuit = {})
            }
        }
        var t = 0L
        while (t < total) {
            advance(every); t += every
            val all = de.putzalarm.app.ui.screens.SuperMove.entries.filter { it.costume in de.putzalarm.app.ui.art.Costume.Available }
            val move = all[(prefs.getInt("next", 0) - 1).mod(all.size)]
            if (keep(move)) shot("%s_%s_%06d".format(prefix, move.costume.key, t))
        }
    }

    @Test fun putzen() = brushing(sample(), prefix = "putzen", every = 1000, total = (System.getenv("WERBE_DAUER") ?: "40000").toLong())

    @Test fun riesenboss() = brushing(sample(), de.putzalarm.app.data.Giants[8], prefix = "riesenboss", every = 1000, total = 90000)

    /** Testprofil „Test“ zeigt alle Signature-Moves nacheinander (in der Playstore-Version ohne Marken-Figuren: -Pplaystore). */
    @Test fun attacken() {
        brushing(sample("Test"), prefix = "attacke", every = (System.getenv("WERBE_TAKT") ?: "400").toLong(), total = (System.getenv("WERBE_DAUER") ?: "118000").toLong(),
            keep = { m -> m.costume in de.putzalarm.app.ui.art.Costume.Available })
    }

    @Test fun start() {
        val c = sample()
        show(c.outfit) { de.putzalarm.app.ui.screens.HomeScreen(c, ctx.filesDir, {}, {}, {}, {}, {}, greet = {}) }
        for (t in listOf(1500L, 2500L, 4000L)) { advance(if (t == 1500L) t else 1000L); shot("start_$t") }
    }

    @Test fun auspacken() {
        val c = sample()
        val r = de.putzalarm.app.ui.screens.Reveal(sticker = 41, chest = true, chestGear = c.chestTreasure(0))
        show(c.outfit) { de.putzalarm.app.ui.screens.HomeScreen(c, ctx.filesDir, {}, {}, {}, {}, {}, greet = {}, reveal = r, sfx = sfx) }
        var t = 0L
        while (t < 14000) { advance(700); t += 700; shot("auspacken_%05d".format(t)) }
    }

    @Test fun kleiderschrank() {
        run { val k = System.getenv("WERBE_KOSTUEM") ?: "gold"
            val c = sample(costume = k)
            show(c.outfit) { de.putzalarm.app.ui.screens.WardrobeScreen(c, onPick = {}, onBack = {}, say = {}) }
            for (t in 1..4) { advance(1000); shot("kleiderschrank_${k}_$t") }
        }
    }

    @Test fun album() {
        val c = sample()
        show(c.outfit) { de.putzalarm.app.ui.screens.AlbumScreen(c, null, onBack = {}) }
        advance(1500); shot("album")
    }

    @Test fun schatzkarte() {
        val c = sample()
        show(c.outfit) { de.putzalarm.app.ui.screens.TreasureMapScreen(c, onBack = {}, say = {}) }
        advance(1500); shot("schatzkarte_1"); advance(1500); shot("schatzkarte_2")
    }

    @Test fun ergebnis() {
        val c = sample()
        val res = de.putzalarm.app.ui.screens.SessionResult(monsters = 46, zones = List(4) { it != 2 }, zoneStars = List(4) { if (it == 2) 1 else 3 })
        show(c.outfit) { de.putzalarm.app.ui.screens.ResultScreen(c, res, de.putzalarm.app.data.SessionOutcome(starsTotal = 11, mapBefore = 14), {}, {}, say = {}) }
        for (t in 1..4) { advance(1000); shot("ergebnis_$t") }
    }

    @Test fun ausspuelen() {
        show { de.putzalarm.app.ui.screens.RinseScreen(voice, sfx, {}, {}) }
        for (t in 1..4) { advance(1000); shot("ausspuelen_$t") }
    }

    @Test fun profile() {
        val kids = listOf(sample("Lena"), sample("Max").copy(id = "m", avatar = 3, costume = "astronaut"), sample("Emma").copy(id = "e", avatar = 4, costume = "eiscreme"))
        show { de.putzalarm.app.ui.screens.ProfilePickerScreen(kids, ctx.filesDir, false, {}, {}, {}, {}) }
        advance(1500); shot("profile")
    }
}
