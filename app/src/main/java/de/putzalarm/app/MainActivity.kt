package de.putzalarm.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import de.putzalarm.app.audio.Sfx
import de.putzalarm.app.audio.Voice
import de.putzalarm.app.data.ProfileStore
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
            PutzalarmTheme { App(store, teilen, voice, sfx) }
        }
        // Die erste WebView im Prozess startet erst die ganze Browser-Engine und braucht lange. Das passiert jetzt
        // gleich nach dem Start, während das Kind noch sein Bild sucht, und nicht erst beim Öffnen des Startbildschirms.
        window.decorView.postDelayed({
            if (!isFinishing) runCatching {
                val t0 = android.os.SystemClock.uptimeMillis()
                android.webkit.WebView(this).destroy()
                android.util.Log.i(de.putzalarm.app.ui.art.Tempo.TAG, "WebView vorgewärmt in ${android.os.SystemClock.uptimeMillis() - t0} ms")
            }
        }, 1200)
    }

    override fun onResume() {
        super.onResume()
        // Geteilte Kinder mit den anderen Tablets abgleichen (still im Hintergrund, ohne Internet passiert einfach nichts)
        teilen.abgleichen()
    }

    override fun onDestroy() {
        voice.shutdown()
        sfx.release()
        super.onDestroy()
    }
}
