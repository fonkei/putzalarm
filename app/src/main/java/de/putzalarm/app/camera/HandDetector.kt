package de.putzalarm.app.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Für die elektrische Zahnbürste (26.12.2026): Damit wird nicht geschrubbt, also sucht die App stattdessen
 * eine Hand am Mund. Läuft komplett auf dem Gerät (MediaPipe-Handmodell in den Assets), die Bilder werden
 * nur im Speicher ausgewertet und sofort verworfen.
 *
 * Gesucht wird nur in einem Ausschnitt um den Mund, höchstens etwa viermal pro Sekunde und in einem eigenen
 * Thread, damit Gesichtserkennung und Spiel auf dem langsamen Tablet flüssig bleiben.
 */
class HandDetector(private val context: Context) {
    /** Für die Messanzeige: lädt noch, läuft oder ist ausgefallen. */
    enum class Status { STARTING, RUNNING, FAILED }

    @Volatile var status = Status.STARTING
        private set

    /** Wann zuletzt eine Hand am Mund war (Uhrzeit in ms, 0 = noch nie). */
    @Volatile var lastAtMouthMs = 0L
        private set

    private val worker = Executors.newSingleThreadExecutor()
    private val busy = AtomicBoolean(false)
    @Volatile private var closed = false
    @Volatile private var failed = false
    private var landmarker: HandLandmarker? = null
    private var lastOfferMs = 0L
    private var runs = 0
    private var runMs = 0L

    init {
        // Modell gleich beim Start laden (nicht erst beim ersten Gesicht): so steht in der Messanzeige schnell fest,
        // ob die Erkennung läuft, und der Status steht einmal deutlich im Log.
        worker.execute {
            try {
                landmarker()
            } catch (e: Throwable) {
                fail(e)
            }
        }
    }

    private fun fail(e: Throwable) {
        // Ohne Handerkennung bleibt die normale Bewegungserkennung, die App stürzt nicht ab
        Log.e(Tag, "Handerkennung AUSGEFALLEN (${android.os.Build.SUPPORTED_ABIS.joinToString()}, Android ${android.os.Build.VERSION.RELEASE})", e)
        failed = true
        status = Status.FAILED
    }

    /** Gibt ein Kamerabild zur Handsuche ab. Muss vor dem Schließen von [image] aufgerufen werden. */
    fun offer(image: ImageProxy, rot: Int, mx: Float, my: Float, fw: Float, fh: Float) {
        if (closed || failed) return
        val now = SystemClock.uptimeMillis()
        if (now - lastOfferMs < 220 || !busy.compareAndSet(false, true)) return
        lastOfferMs = now
        val raw = try { image.toBitmap() } catch (e: Exception) { busy.set(false); return }
        worker.execute {
            try {
                if (!closed) detect(raw, rot, mx, my, fw, fh)
            } catch (e: Throwable) {
                fail(e)
            } finally {
                raw.recycle()
                busy.set(false)
            }
        }
    }

    private fun landmarker(): HandLandmarker = landmarker ?: run {
            val t0 = SystemClock.uptimeMillis()
            Log.i(Tag, "Handerkennung startet (${android.os.Build.SUPPORTED_ABIS.joinToString()}, Android ${android.os.Build.VERSION.RELEASE})")
            HandLandmarker.createFromOptions(
            context,
            HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetPath(Model).setDelegate(Delegate.CPU).build())
                .setRunningMode(RunningMode.VIDEO)
                .setNumHands(2)
                // Eine Faust um den Bürstengriff ist schwerer zu erkennen als eine offene Hand
                .setMinHandDetectionConfidence(0.4f)
                .setMinHandPresenceConfidence(0.4f)
                .setMinTrackingConfidence(0.4f)
                .build(),
            ).also {
                landmarker = it
                status = Status.RUNNING
                Log.w(Tag, "Handerkennung LÄUFT, Modell geladen in ${SystemClock.uptimeMillis() - t0} ms")
            }
        }

    private fun detect(raw: Bitmap, rot: Int, mx: Float, my: Float, fw: Float, fh: Float) {
        val lm = landmarker()
        val t1 = SystemClock.uptimeMillis()

        // Aufrechtes Bild (wie FaceReading), dann ein Quadrat um Mund und Kinn, verkleinert auf höchstens 256 Pixel
        val upW = if (rot % 180 == 0) raw.width else raw.height
        val upH = if (rot % 180 == 0) raw.height else raw.width
        val side = (2.6f * max(fw * upW, fh * upH)).coerceIn(96f, minOf(upW, upH).toFloat())
        val cx = (mx * upW).coerceIn(side / 2, upW - side / 2)
        val cy = ((my + fh * 0.15f) * upH).coerceIn(side / 2, upH - side / 2)
        val left = cx - side / 2
        val top = cy - side / 2
        val out = minOf(256, side.roundToInt())
        val k = out / side
        // Rohbild -> aufrecht -> Ausschnitt verschieben -> verkleinern, alles in einem Schritt
        val m = Matrix().apply {
            postRotate(rot.toFloat())
            when (rot) {
                90 -> postTranslate(raw.height.toFloat(), 0f)
                180 -> postTranslate(raw.width.toFloat(), raw.height.toFloat())
                270 -> postTranslate(0f, raw.width.toFloat())
            }
            postTranslate(-left, -top)
            postScale(k, k)
        }
        val crop = Bitmap.createBitmap(out, out, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(crop).drawBitmap(raw, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        val result = lm.detectForVideo(BitmapImageBuilder(crop).build(), SystemClock.uptimeMillis())
        crop.recycle()

        // Hand am Mund: genug Punkte der Hand im Bereich um Mund und Kinn (der Griff hält die Faust etwas darunter)
        val x0 = mx - fw * 0.8f
        val x1 = mx + fw * 0.8f
        val y0 = my - fh * 0.4f
        val y1 = my + fh * 0.6f
        val atMouth = result.landmarks().any { hand ->
            hand.count { p ->
                val ux = (left + p.x() * side) / upW
                val uy = (top + p.y() * side) / upH
                ux in x0..x1 && uy in y0..y1
            } >= 4
        }
        if (atMouth) lastAtMouthMs = System.currentTimeMillis()
        // Alle 40 Suchen (etwa alle 10 Sekunden) ins Log: wie lange eine Suche dauert und was gefunden wurde
        runs++
        runMs += SystemClock.uptimeMillis() - t1
        if (runs == 1 || runs % 40 == 0) {
            Log.w(Tag, "Handerkennung: ${runMs / (if (runs == 1) 1 else 40)} ms pro Suche, Hände: ${result.landmarks().size}, am Mund: $atMouth")
            runMs = 0
        }
    }

    fun close() {
        closed = true
        worker.execute { runCatching { landmarker?.close() }; landmarker = null }
        worker.shutdown()
    }

    private companion object {
        const val Model = "hand_landmarker.task"
        const val Tag = "PutzalarmHand"
    }
}
