package de.putzalarm.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import de.putzalarm.app.audio.Sfx
import de.putzalarm.app.audio.Voice
import de.putzalarm.app.data.ProfileStore
import de.putzalarm.app.data.outfit
import de.putzalarm.app.ui.theme.PutzalarmTheme

class MainActivity : ComponentActivity() {
    private lateinit var voice: Voice
    private lateinit var sfx: Sfx
    private lateinit var teilen: de.putzalarm.app.data.Teilen

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Beim Beenden lebt der Prozess oft weiter (und mit ihm Buersti3D). Jeder neue App-Start soll aber wieder
        // mit Bürstis Reinflug beginnen, und die Begrüßung soll auf ihn warten
        de.putzalarm.app.ui.art.Buersti3D.introShown = false
        de.putzalarm.app.ui.art.Buersti3D.lastChild = null
        de.putzalarm.app.ui.art.Buersti3D.arriving = true
        // Vollbild wie ein Spiel, und der Bildschirm bleibt beim Putzen an.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        de.putzalarm.app.ui.art.Sprites.init(resources, packageName)
        Thread { de.putzalarm.app.ui.art.Sprites.preload(de.putzalarm.app.ui.art.Costume.GOLD) }.start()
        val store = ProfileStore(applicationContext)
        teilen = de.putzalarm.app.data.Teilen(applicationContext, store)
        voice = Voice(this)
        sfx = Sfx(this)
        voice.renderScreams(java.io.File(cacheDir, "rufe"), de.putzalarm.app.ui.screens.BrushGame.Screams) { shown, file ->
            sfx.addWord(shown, file)
        }
        setContent {
            PutzalarmTheme {
                // Beim Start lädt Bürsti (vor allem seine Shader); so lange färbt sich die Zahnbürste des Ladebildschirms bunt
                var loadingScreen by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(de.putzalarm.app.ui.art.Buersti3D.enabled)
                }
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    App(store, teilen, voice, sfx)
                    if (loadingScreen) de.putzalarm.app.ui.screens.LoadingScreen { loadingScreen = false }
                }
            }
        }
        // Die erste WebView im Prozess startet erst die ganze Browser-Engine, und Bürstis Szene braucht beim ersten Mal
        // (Shader übersetzen) auf dem Tablet viele Sekunden. Darum lädt sie gleich nach dem Start unsichtbar hinter der App,
        // während der Ladebildschirm läuft; der erste Bürsti übernimmt sie dann fertig.
        window.decorView.postDelayed({
            if (!isFinishing) runCatching {
                de.putzalarm.app.ui.art.Buersti3D.prewarm(this, store.children.map { it.outfit })
            }
        }, 300)
    }

    override fun onResume() {
        super.onResume()
        // Geteilte Kinder mit den anderen Tablets abgleichen (still im Hintergrund, ohne Internet passiert einfach nichts)
        teilen.abgleichen()
    }

    override fun onDestroy() {
        de.putzalarm.app.ui.art.Buersti3D.dropWarm()
        voice.shutdown()
        sfx.release()
        super.onDestroy()
    }
}
