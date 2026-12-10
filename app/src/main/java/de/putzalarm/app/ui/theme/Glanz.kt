package de.putzalarm.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import de.putzalarm.app.data.Backdrop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Glanz-Comic (Dezember 2026): dieselben Comic-Farben, aber mit Licht, Glanz und Tiefe.
 * Mockup: /mnt/project-files/ui-redesign/index.html (Konni hat Richtung A gewählt).
 */

fun Color.darker(f: Float = 0.74f) = Color(red * f, green * f, blue * (f + 0.04f).coerceAtMost(1f), alpha)
fun Color.lighter(f: Float = 0.3f) = lerp(this, Color.White, f)

/** Dunkler Grund für alles, was nur für Eltern ist. */
val ParentInk = Color(0xFF24123A)

@Composable
fun ParentBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(Color(0xFF3A2458), ParentInk, Color(0xFF170A26)), center = Offset(300f, 200f), radius = 1800f),
        ),
        content = content,
    )
}

/** Weiße Karte mit weichem Schatten statt dicker Tinte. */
fun Modifier.softCard(radius: Dp, shadow: Dp, bg: Color = Color.White): Modifier = drawBehind {
    val r = CornerRadius(radius.toPx())
    drawRoundRect(M.Ink.copy(alpha = 0.18f), topLeft = Offset(0f, shadow.toPx()), size = size, cornerRadius = r)
    drawRoundRect(bg, size = size, cornerRadius = r)
}

/** Glanzstreifen oben auf einem Knopf (zeichnet nur den Streifen). */
fun DrawScope.drawGloss(radius: Float, inset: Float) {
    val w = size.width - inset * 2
    val h = (size.height - inset * 2) * 0.34f
    if (w <= 0f || h <= 0f) return
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)), startY = inset, endY = inset + h),
        topLeft = Offset(inset + w * 0.04f, inset + size.height * 0.05f),
        size = Size(w * 0.92f, h),
        cornerRadius = CornerRadius((radius - inset).coerceAtLeast(0f)),
    )
}

// ------------------------------------------------------------------ Schein hinter Bürsti

/**
 * Licht hinter Bürsti, passend zum Hintergrund: Strahlen bei den gelben Punkten, lila Strahlen mit Hof im Weltraum,
 * Lichtstreifen unter Wasser, im Dschungel und beim Regenbogen ein weicher Lichthof. Steht still (schont das Tablet).
 */
@Composable
fun HeroGlow(backdrop: Backdrop, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height * 0.5f)
        val r = size.minDimension / 2
        when (backdrop) {
            Backdrop.DOTS -> rays(c, r, Color.White.copy(alpha = 0.42f))
            Backdrop.SPACE -> {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0.35f), Color.Transparent), c, r * 0.75f), r * 0.75f, c)
                rays(c, r, Color(0xFF9B7BFF).copy(alpha = 0.22f))
            }
            Backdrop.SEA -> shafts()
            Backdrop.JUNGLE -> drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFAC8).copy(alpha = 0.95f), Color(0xFFFFF096).copy(alpha = 0.45f), Color.Transparent), c, r * 0.8f), r * 0.8f, c)
            Backdrop.RAINBOW -> drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0.55f), Color.Transparent), c, r * 0.8f), r * 0.8f, c)
        }
    }
}

private fun DrawScope.rays(c: Offset, r: Float, color: Color) {
    val brush = Brush.radialGradient(listOf(color, color.copy(alpha = color.alpha * 0.5f), Color.Transparent), c, r)
    var a = 0f
    while (a < 360f) {
        drawArc(brush, a, 7f, useCenter = true, topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2))
        a += 18f
    }
}

private fun DrawScope.shafts() {
    val h = size.height
    for (i in 0 until 5) {
        val x = size.width * (0.05f + i * 0.2f)
        val w = size.width * 0.07f
        val p = Path().apply { moveTo(x, 0f); lineTo(x + w, 0f); lineTo(x + w + h * 0.18f, h); lineTo(x + h * 0.18f, h); close() }
        drawPath(p, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent), 0f, h * 0.85f))
    }
}

/** Weicher Schatten unter einer Figur. */
@Composable
fun FloorShadow(modifier: Modifier, dark: Boolean = false) {
    Canvas(modifier) {
        val col = if (dark) Color(0x553C1E00) else M.Ink.copy(alpha = 0.25f)
        drawOval(Brush.radialGradient(listOf(col, Color.Transparent), center, size.width / 2), size = size)
    }
}

// ------------------------------------------------------------------ Bildchen aus SVG-Pfaden (Raster 100 × 100)

private class Part(val d: String, val fill: Color? = null, val stroke: Color? = null, val width: Float = 4f, val dash: Boolean = false)


private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

private val ink = M.Ink
private val Wood = Color(0xFFB86B34)
private val WoodLight = Color(0xFFCF8448)
private val WoodDark = Color(0xFF5A2F1A)

/** Offener Holzschrank mit Umhang und Heldenanzug (Konni, 10.12.2026). */
private val WardrobeParts = listOf(
    Part("M22 8h56a6 6 0 0 1 6 6v74a6 6 0 0 1-6 6H22a6 6 0 0 1-6-6V14a6 6 0 0 1 6-6z", Wood, ink),
    Part("M25 16h50a3 3 0 0 1 3 3v64a3 3 0 0 1-3 3H25a3 3 0 0 1-3-3V19a3 3 0 0 1 3-3z", WoodDark),
    Part("M26 22h48", null, Color(0xFFD9D9E6), 3f),
    Part("M44 26l-8 6v40l8 4 8-4V32z", M.Gum, ink, 3f),
    Part("M58 26c-7 0-9 6-9 10v34h18V36c0-4-2-10-9-10z", M.Blue, ink, 3f),
    Part("M54 40l4 5 4-5z", M.Yellow),
    Part("M16 14L4 20v68l12 6z", WoodLight, ink),
    Part("M84 14l12 6v68l-12 6z", WoodLight, ink),
    Part("M9.5 54a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0z", M.Yellow),
    Part("M85.5 54a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0z", M.Yellow),
)

/** Schatzkarte mit Weg und rotem X (Konni, 10.12.2026). */
private val MapParts = listOf(
    Part("M14 18c10-6 20-6 30 0s20 6 30 0 12-4 14 0v64c-2-4-6-6-14 0s-20 6-30 0-20-6-30 0z", Color(0xFFF6DC9C), ink),
    Part("M44 18v64M74 18v64", null, Color(0xFFD9B56A), 3f),
    Part("M22 72c8-6 10-18 22-20s18 8 26-4", null, Color(0xFFC4462E), 3.5f, dash = true),
    Part("M64 30l14 14M78 30L64 44", null, Color(0xFFFF3B30), 6f),
    Part("M17.5 72a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0-9 0z", M.Blue, ink, 2f),
    Part("M26 30l2 5 5 2-5 2-2 5-2-5-5-2 5-2z", M.Mint, ink, 1.5f),
)

private val FlameParts = listOf(
    Part("M50 8c4 17 25 25 25 50a25 25 0 0 1-50 0c0-12 8-21 12-25 0 8 4 12 8 12 0-12-4-25 5-37z", Color(0xFFFF7A2F), ink, 6.5f),
    Part("M50 54c6 6 12 10 12 19a12 12 0 0 1-24 0c0-6 6-12 12-19z", M.Yellow),
)

enum class Pic { WARDROBE, MAP, FLAME }

private val PicParts = mapOf(Pic.WARDROBE to WardrobeParts, Pic.MAP to MapParts, Pic.FLAME to FlameParts)
private val PicPaths: Map<Pic, List<Pair<Part, Path>>> by lazy { PicParts.mapValues { (_, l) -> l.map { it to path(it.d) } } }

@Composable
fun PicArt(pic: Pic, modifier: Modifier) {
    val parts = remember(pic) { PicPaths.getValue(pic) }
    Canvas(modifier) {
        val s = size.minDimension / 100f
        translate((size.width - 100f * s) / 2, (size.height - 100f * s) / 2) {
            scale(s, s, Offset.Zero) {
                for ((p, path) in parts) {
                    p.fill?.let { drawPath(path, it) }
                    p.stroke?.let {
                        drawPath(
                            path, it,
                            style = Stroke(
                                p.width, cap = StrokeCap.Round, join = StrokeJoin.Round,
                                pathEffect = if (p.dash) PathEffect.dashPathEffect(floatArrayOf(1f, 7f)) else null,
                            ),
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Zahn für die Woche

private val ToothPath by lazy { path("M6 6c4-4 10-3 14 0 4-3 10-4 14 0 5 5 3 14 1 20-2 6-2 15-6 16-4 1-4-9-9-9s-5 10-9 9c-4-1-4-10-6-16C3 20 1 11 6 6z") }
private val ToothShine by lazy { path("M9 9c2-2 4-2 6-1") }

/** Ein Wochen-Zahn (Raster 40 × 44): geputzt weiß mit blauem Rand, sonst blass. */
fun DrawScope.drawWeekTooth(clean: Boolean) {
    val s = minOf(size.width / 40f, size.height / 44f)
    translate((size.width - 40f * s) / 2, (size.height - 44f * s) / 2) {
        scale(s, s, Offset.Zero) {
            drawPath(ToothPath, if (clean) Color.White else Color(0xFFF4EEFA))
            drawPath(ToothPath, if (clean) M.Blue else Color(0xFFD9CDE8), style = Stroke(2.6f, join = StrokeJoin.Round))
            if (clean) drawPath(ToothShine, Color(0xFF9CC0FF), style = Stroke(2.4f, cap = StrokeCap.Round))
        }
    }
}

/** Spielknopf-Dreieck mit runden Ecken. */
fun DrawScope.drawPlayTriangle(color: Color) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(w * 0.3f, h * 0.2f); lineTo(w * 0.3f, h * 0.8f); lineTo(w * 0.8f, h * 0.5f); close()
    }
    drawPath(p, color)
    drawPath(p, color, style = Stroke(w * 0.08f, join = StrokeJoin.Round))
}

/** Funkelnder Stern mit vier Zacken. */
fun DrawScope.drawSparkle4(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        for (i in 1..8) {
            val a = -PI / 2 + i * PI / 4
            val rr = if (i % 2 == 0) r else r * 0.3f
            lineTo(c.x + (rr * cos(a)).toFloat(), c.y + (rr * sin(a)).toFloat())
        }
        close()
    }
    drawPath(p, color)
}

/** Hellblaues Fliesen-Bad (Spülen und Ausspucken). */
@Composable
fun BathBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFBFE8FF), Color(0xFF8FD3FF))))
            .drawBehind {
                val step = size.width / 12f
                var x = step
                while (x < size.width) { drawLine(Color.White.copy(alpha = 0.3f), Offset(x, 0f), Offset(x, size.height), 2f); x += step }
                var y = step
                while (y < size.height) { drawLine(Color.White.copy(alpha = 0.3f), Offset(0f, y), Offset(size.width, y), 2f); y += step }
            },
        content = content,
    )
}

private val BookLeft by lazy { path("M4 6c8-3 14-2 20 2v30c-6-4-12-5-20-2z") }
private val BookRight by lazy { path("M44 6c-8-3-14-2-20 2v30c6-4 12-5 20-2z") }

/** Aufgeschlagenes Album (Raster 48 × 40): rosa und blaue Seite. */
@Composable
fun BookIcon(modifier: Modifier) {
    Canvas(modifier) {
        val s = minOf(size.width / 48f, size.height / 40f)
        translate((size.width - 48f * s) / 2, (size.height - 40f * s) / 2) {
            scale(s, s, Offset.Zero) {
                drawPath(BookLeft, M.Pink); drawPath(BookLeft, M.Ink, style = Stroke(3f, join = StrokeJoin.Round))
                drawPath(BookRight, M.Blue); drawPath(BookRight, M.Ink, style = Stroke(3f, join = StrokeJoin.Round))
            }
        }
    }
}
