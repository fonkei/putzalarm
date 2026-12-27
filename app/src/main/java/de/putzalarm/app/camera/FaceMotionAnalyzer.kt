package de.putzalarm.app.camera

import android.graphics.PointF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

/**
 * Was die Kamera gerade sieht. Koordinaten sind normiert (0..1) im aufrechten, NICHT gespiegelten Bild.
 * [motion] ist 0 bei Stillstand und 1 bei kräftigem Schrubben rund um den Mund.
 */
data class FaceReading(
    val hasFace: Boolean = false,
    val mouthX: Float = 0.5f,
    val mouthY: Float = 0.62f,
    val faceW: Float = 0f,
    val faceH: Float = 0f,
    val motion: Float = 0f,
    /** Wie kräftig geschrubbt wird, mit viel mehr Spielraum nach oben als [motion] (0 bis 1). Für die Monster-Zahl. */
    val strength: Float = 0f,
    val imageW: Int = 640,
    val imageH: Int = 480,
    val timeMs: Long = 0L,
    /** Nur mit elektrischer Zahnbürste: Gerade ist eine Hand am Mund (kurz gehalten, falls die Erkennung ein Bild verpasst). */
    val handAtMouth: Boolean = false,
    /** Stand der Handerkennung (null = Handzahnbürste, keine Handerkennung). */
    val handStatus: HandDetector.Status? = null,
    /** Fehlertext, wenn die Handerkennung ausgefallen ist (für die Messanzeige). */
    val handError: String? = null,
)

/**
 * Wertet jedes Kamerabild nur im Speicher aus und verwirft es sofort:
 * ML Kit findet Gesicht und Mund, ein einfacher Bildvergleich misst die Bewegung um den Mund.
 */
class FaceMotionAnalyzer(
    /** Elektrische Zahnbürste: zusätzlich nach einer Hand am Mund suchen (sonst läuft die Handerkennung gar nicht). */
    private val hands: HandDetector? = null,
) : ImageAnalysis.Analyzer {
    val latest = AtomicReference(FaceReading())

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.15f)
            .build(),
    )

    private val gx = 28
    private val gy = 18
    private var motion = 0f
    private var strength = 0f
    private var lastFaceMs = 0L
    private var mx = 0.5f
    private var my = 0.62f
    private var fw = 0f
    private var fh = 0f

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (media == null) {
            image.close()
            return
        }
        val rot = image.imageInfo.rotationDegrees
        val upW = if (rot % 180 == 0) image.width else image.height
        val upH = if (rot % 180 == 0) image.height else image.width
        val now = System.currentTimeMillis()
        // Beim Putzen verdecken Hand und Bürste oft den Mund, dann verliert ML Kit das Gesicht kurz.
        // Deshalb gilt das zuletzt gesehene Gesicht noch 3 Sekunden weiter.
        // Elektrisch: Ist die Hand noch am Mund, gilt das Gesicht bis zu 10 Sekunden weiter, auch wenn sie es verdeckt.
        val handNow = hands != null && hands.lastAtMouthMs > 0 && now - hands.lastAtMouthMs < 1200
        val hasFace = lastFaceMs > 0 && (now - lastFaceMs < 3000 || (handNow && now - lastFaceMs < 10000))

        // Ohne Gesicht gilt keine Bewegung als Putzen.
        if (hasFace) {
            // Mundbereich (Bürste, Hand, Kinn) und zum Vergleich die Stirn/Augenpartie.
            // Bewegt sich der ganze Kopf oder ändert sich das Licht, ändern sich beide gleich stark.
            // Breit genug, dass auch die Hand mit dem Bürstengriff neben dem Mund drin ist.
            val rw = (fw * 1.6f).coerceIn(0.15f, 0.8f)
            val rh = (fh * 0.7f).coerceIn(0.1f, 0.6f)
            val mouth = measureMotion(image, rot, upW, upH, mx - rw / 2, my - rh * 0.4f, rw, rh, mouthGrid)
            val refW = (fw * 0.7f).coerceIn(0.08f, 0.5f)
            val refH = (fh * 0.3f).coerceIn(0.05f, 0.3f)
            val ref = measureMotion(image, rot, upW, upH, mx - refW / 2, my - fh * 0.75f, refW, refH, refGrid)
            // Kräftiges Schrubben wackelt auch den Kopf mit, darum wird die Stirn nur zur Hälfte abgezogen.
            val local = mouth - ref * 0.5f
            val level = ((local - 2.5f) / 8f).coerceIn(0f, 1f)
            // Schnell rauf, etwas langsamer runter, damit kurze Pausen im Schrubb-Rhythmus nicht abbrechen.
            motion = if (level > motion) motion * 0.5f + level * 0.5f else motion * 0.75f + level * 0.25f
            // [motion] ist bei kräftigem Putzen schnell ganz voll; [strength] reicht viel weiter und zeigt den Unterschied
            val wide = ((local - 2.5f) / 30f).coerceIn(0f, 1f)
            strength = strength * 0.85f + wide * 0.15f
        } else {
            mouthGrid.reset()
            refGrid.reset()
            motion *= 0.5f
            strength *= 0.5f
        }
        latest.set(FaceReading(hasFace, mx, my, fw, fh, motion, strength, upW, upH, now, handNow && hasFace, hands?.status, hands?.error))
        // Höchstens etwa viermal pro Sekunde und nur, wenn die letzte Suche fertig ist (das Tablet ist langsam)
        if (hands != null && lastFaceMs > 0) hands.offer(image, rot, mx, my, fw, fh)

        detector.process(InputImage.fromMediaImage(media, rot))
            .addOnSuccessListener { faces ->
                val f = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return@addOnSuccessListener
                val b = f.boundingBox
                val pts = listOf(FaceLandmark.MOUTH_BOTTOM, FaceLandmark.MOUTH_LEFT, FaceLandmark.MOUTH_RIGHT)
                    .mapNotNull { f.getLandmark(it)?.position }
                val m = if (pts.isNotEmpty()) PointF(pts.map { it.x }.average().toFloat(), pts.map { it.y }.average().toFloat())
                else PointF(b.exactCenterX(), b.top + b.height() * 0.75f)
                val k = if (System.currentTimeMillis() - lastFaceMs > 1000) 1f else 0.5f
                mx += (m.x / upW - mx) * k
                my += (m.y / upH - my) * k
                fw += (b.width().toFloat() / upW - fw) * k
                fh += (b.height().toFloat() / upH - fh) * k
                lastFaceMs = System.currentTimeMillis()
            }
            .addOnCompleteListener { image.close() }
    }

    /** Hält das letzte Raster eines Bereichs, um Bild für Bild zu vergleichen. */
    private class Grid {
        var prev: IntArray? = null
        fun reset() { prev = null }
    }

    private val mouthGrid = Grid()
    private val refGrid = Grid()

    /**
     * Mittlere Helligkeitsänderung zum letzten Bild auf einem groben Raster im Bereich.
     * Die gemeinsame Änderung aller Punkte (Belichtung) wird vorher abgezogen.
     */
    private fun measureMotion(image: ImageProxy, rot: Int, upW: Int, upH: Int, left: Float, top: Float, w: Float, h: Float, grid: Grid): Float {
        val plane = image.planes[0]
        val buf = plane.buffer
        val rs = plane.rowStride
        val ps = plane.pixelStride
        val rawW = image.width
        val rawH = image.height
        val cur = IntArray(gx * gy)
        for (j in 0 until gy) for (i in 0 until gx) {
            val ux = ((left + (i + 0.5f) / gx * w).coerceIn(0f, 0.999f) * upW).toInt()
            val uy = ((top + (j + 0.5f) / gy * h).coerceIn(0f, 0.999f) * upH).toInt()
            val (rx, ry) = when (rot) {
                90 -> uy to (rawH - 1 - ux)
                180 -> (rawW - 1 - ux) to (rawH - 1 - uy)
                270 -> (rawW - 1 - uy) to ux
                else -> ux to uy
            }
            var sum = 0
            for ((dx, dy) in Neighbours) {
                val x = (rx + dx).coerceIn(0, rawW - 1)
                val y = (ry + dy).coerceIn(0, rawH - 1)
                val idx = y * rs + x * ps
                if (idx < buf.limit()) sum += buf.get(idx).toInt() and 0xFF
            }
            cur[j * gx + i] = sum / Neighbours.size
        }
        val p = grid.prev
        grid.prev = cur
        if (p == null) return 0f
        var mean = 0f
        for (n in cur.indices) mean += cur[n] - p[n]
        mean /= cur.size
        var d = 0f
        for (n in cur.indices) d += abs(cur[n] - p[n] - mean)
        return d / cur.size
    }

    fun close() {
        detector.close()
        hands?.close()
    }

    private companion object {
        val Neighbours = listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2)
    }
}
