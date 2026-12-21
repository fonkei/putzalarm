package de.putzalarm.app.ui.screens

import de.putzalarm.app.ui.theme.softCard
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import de.putzalarm.app.data.CapeColors
import de.putzalarm.app.data.CapePatterns
import de.putzalarm.app.data.capeNow
import de.putzalarm.app.data.Backdrop
import de.putzalarm.app.data.BackdropReward
import de.putzalarm.app.data.Effect
import de.putzalarm.app.data.EffectReward
import de.putzalarm.app.data.JokesReward
import de.putzalarm.app.data.backdropNow
import de.putzalarm.app.data.backdropStars
import de.putzalarm.app.data.effectNow
import de.putzalarm.app.data.effectStars
import de.putzalarm.app.ui.art.BackdropPreview
import de.putzalarm.app.ui.art.EffectPreview
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import de.putzalarm.app.data.CapeReward
import de.putzalarm.app.data.Child
import de.putzalarm.app.data.CostumeReward
import de.putzalarm.app.data.MoveReward
import de.putzalarm.app.data.Reward
import de.putzalarm.app.data.capeStars
import de.putzalarm.app.data.costumeStars
import de.putzalarm.app.data.moveStars
import de.putzalarm.app.data.nextReward
import de.putzalarm.app.data.rewards
import de.putzalarm.app.data.outfit
import de.putzalarm.app.ui.art.Costume
import de.putzalarm.app.ui.art.Gear
import de.putzalarm.app.ui.art.GearSlot
import de.putzalarm.app.data.ChestGear
import de.putzalarm.app.data.chestGear
import de.putzalarm.app.data.gearStars
import de.putzalarm.app.data.hasGear
import de.putzalarm.app.data.wearing
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.ui.art.LocalOutfit
import de.putzalarm.app.ui.art.Mascot
import de.putzalarm.app.ui.art.Star
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.u

/**
 * Bürstis Schrank: Kostüme, Umhänge und Moves. Was schon frei ist, tippt das Kind einfach an;
 * Gesperrtes zeigt ein Schloss und wie viele Sterne man dafür insgesamt braucht.
 */
@Composable
fun WardrobeScreen(child: Child, onPick: (Child) -> Unit, onBack: () -> Unit, say: (String) -> Unit) {
    BackHandler(onBack = onBack)
    val outfit = child.outfit
    var preview by remember { mutableStateOf<HeroPose?>(null) }
    fun locked(stars: Int) = say(if (stars - child.stars == 1) "Noch ein Stern, dann ist das frei!" else "Noch ${stars - child.stars} Sterne, dann ist das frei!")
    // Glanz-Comic: helles Lila mit Licht links, Bürsti steht im Strahlenkranz auf seiner Bühne
    Row(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(0f to Color.White, 0.4f to Color(0xFFEFE5FF), 1f to Color(0xFFD9C6FF), center = Offset(260f, 420f), radius = 1400f))
            .padding(horizontal = 4.u, vertical = 3.u),
        horizontalArrangement = Arrangement.spacedBy(3.u),
    ) {
        Box(Modifier.weight(0.75f).fillMaxHeight()) {
            de.putzalarm.app.ui.theme.HeroGlow(Backdrop.DOTS, Modifier.align(Alignment.Center).fillMaxWidth(1.3f).aspectRatio(1f))
            RoundIconButton(Icon.BACK, onBack, Modifier.align(Alignment.TopStart), size = 6.u)
            Mascot(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.u).fillMaxHeight(0.88f), pose = preview, onTap = { preview = null })
        }
        Column(
            Modifier.weight(1.25f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(1.6.u),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.u)) {
                StarChip(child.stars)
                NextRewardChip(child)
            }
            // Alle Anzüge in einer Reihe zum Wischen, nach Sternen geordnet (freie zuerst); etwa sechs passen, der nächste schaut an.
            LazyRow(
                Modifier.fillMaxWidth().softCard(2.4.u, 0.7.u).padding(1.2.u),
                horizontalArrangement = Arrangement.spacedBy(1.2.u),
            ) {
                items(Costume.entries.sortedBy { child.costumeStars(it) }) { c ->
                    val need = child.costumeStars(c)
                    Tile(
                        Modifier.fillParentMaxWidth(0.155f).aspectRatio(0.8f), need, child.stars, selected = outfit.costume == c,
                        onClick = { if (child.stars >= need) onPick(child.copy(costume = c.key)) else locked(need) },
                    ) { Mascot(Modifier.fillMaxSize(), pose = HeroPose.FLEX, outfit = outfit.copy(costume = c), still = true) }
                }
            }
            // Umhänge in einer Reihe zum Wischen, so groß wie die Anzüge, damit die Sternenzahl lesbar bleibt
            // (Konni, 11.12.2026: nach rechts scrollbar statt zwei Reihen).
            LazyRow(
                Modifier.fillMaxWidth().softCard(2.4.u, 0.7.u).padding(1.2.u),
                horizontalArrangement = Arrangement.spacedBy(1.2.u),
            ) {
                // nach Sternen geordnet (freie zuerst), wie die Anzüge
                items(CapeColors.indices.sortedBy { child.capeStars(it) }) { i ->
                    val need = child.capeStars(i)
                    Tile(
                        Modifier.fillParentMaxWidth(0.155f).aspectRatio(0.8f), need, child.stars, selected = child.capeNow == i,
                        onClick = { if (child.stars >= need) onPick(child.copy(cape = i)) else locked(need) },
                    ) { CapeSwatch(i, Modifier.fillMaxSize().padding(0.8.u)) }
                }
            }
            // Hüte und Helme, dann Brillen; das erste Feld zieht alles aus. Kisten-Teile gibt es nur auf der Schatzkarte.
            for (slot in GearSlot.entries) {
                val worn = if (slot == GearSlot.HAT) child.hat else child.glasses
                LazyRow(
                    Modifier.fillMaxWidth().height(15.u).softCard(2.4.u, 0.7.u).padding(1.2.u),
                    horizontalArrangement = Arrangement.spacedBy(1.2.u),
                ) {
                    item {
                        Tile(
                            Modifier.fillMaxHeight().aspectRatio(0.75f), 0, child.stars, selected = outfit.gear.none { it.slot == slot },
                            onClick = { onPick(if (slot == GearSlot.HAT) child.copy(hat = "") else child.copy(glasses = "")) },
                        ) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { IconArt(Icon.CLOSE, Modifier.fillMaxWidth(0.4f)) } }
                    }
                    items(Gear.entries.filter { it.slot == slot }.sortedBy { if (it in ChestGear) 10_000 + child.chestGear.indexOf(it) else child.gearStars(it) }) { g ->
                        val chestIdx = child.chestGear.indexOf(g)
                        val have = child.hasGear(g)
                        Tile(
                            Modifier.fillMaxHeight().aspectRatio(0.75f), if (chestIdx >= 0) -1 else child.gearStars(g), child.stars, selected = worn == g.key && have,
                            open = have,
                            onClick = {
                                when {
                                    have -> onPick(child.wearing(g))
                                    chestIdx >= 0 -> say("Das ist in einer Schatzkiste versteckt. Putz fleißig, dann findest du sie auf der Schatzkarte!")
                                    else -> locked(child.gearStars(g))
                                }
                            },
                        ) { GearPreview(g, Modifier.fillMaxSize()) }
                    }
                }
            }
            Shelf {
                Backdrop.entries.forEach { b ->
                    val need = child.backdropStars(b)
                    Tile(
                        Modifier.weight(1f).aspectRatio(1.2f), need, child.stars, selected = child.backdropNow == b,
                        onClick = { if (child.stars >= need) onPick(child.copy(backdrop = b.ordinal)) else locked(need) },
                    ) { BackdropPreview(b, Modifier.fillMaxSize().clip(RoundedCornerShape(1.u))) }
                }
            }
            Shelf {
                Effect.entries.forEach { e ->
                    val need = child.effectStars(e)
                    Tile(
                        Modifier.weight(1f).aspectRatio(1.2f), need, child.stars, selected = child.effectNow == e,
                        onClick = { if (child.stars >= need) onPick(child.copy(effect = e.ordinal)) else locked(need) },
                    ) {
                        if (e == Effect.NONE) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { IconArt(Icon.CLOSE, Modifier.fillMaxWidth(0.4f)) }
                        else EffectPreview(e, Modifier.fillMaxSize().clip(RoundedCornerShape(1.u)))
                    }
                }
            }
            LazyRow(
                Modifier.fillMaxWidth().height(18.u).softCard(2.4.u, 0.7.u).padding(1.2.u),
                horizontalArrangement = Arrangement.spacedBy(1.2.u),
            ) {
                items(HeroPose.entries.toList()) { p ->
                    val need = child.moveStars(p)
                    Tile(
                        Modifier.fillMaxHeight().aspectRatio(0.75f), need, child.stars, selected = preview == p,
                        onClick = { if (child.stars >= need) preview = p else locked(need) },
                    ) { Mascot(Modifier.fillMaxSize(), pose = p, still = true) }
                }
            }
        }
    }
}

@Composable
private fun Shelf(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().softCard(2.4.u, 0.7.u).padding(1.2.u),
        horizontalArrangement = Arrangement.spacedBy(1.2.u),
        content = content,
    )
}

/**
 * Eine Kachel im Schrank (Glanz-Comic): hell mit zarter Kante, gewählt blau leuchtend,
 * gesperrt lila mit Geschenk und Sternenzahl.
 */
@Composable
private fun Tile(
    modifier: Modifier, need: Int, have: Int, selected: Boolean, onClick: () -> Unit,
    /** Ob frei; sonst nach Sternen. [need] < 0 = steckt in einer Schatzkiste (Kiste statt Sternenzahl). */
    open: Boolean = have >= need,
    content: @Composable () -> Unit,
) {
    val r = 1.8.u
    val edge = 0.25.u
    val selEdge = 0.5.u
    val glow = 0.8.u
    val shape = RoundedCornerShape(r)
    val bg = when {
        !open -> Brush.verticalGradient(listOf(Color(0xFFCDB8F2), Color(0xFFA98AE0)))
        selected -> Brush.verticalGradient(listOf(Color(0xFFEEF4FF), Color(0xFFD7E5FF)))
        else -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF3ECFF)))
    }
    Box(
        modifier
            .drawBehind {
                if (selected) drawRoundRect(
                    M.Blue.copy(alpha = 0.3f), Offset(-glow.toPx(), -glow.toPx()),
                    Size(size.width + 2 * glow.toPx(), size.height + 2 * glow.toPx()), CornerRadius(r.toPx() + glow.toPx()),
                )
            }
            .background(bg, shape)
            .then(
                when {
                    !open -> Modifier
                    selected -> Modifier.border(selEdge, M.Blue, shape)
                    else -> Modifier.border(edge, Color(0xFFE4D8F5), shape)
                },
            )
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
            .padding(0.5.u),
        contentAlignment = Alignment.Center,
    ) {
        if (open) Box(Modifier.fillMaxSize()) { content() }
        else {
            // Noch nicht gewonnen: wirklich versteckt. Man sieht nur ein verpacktes Geschenk
            // (bzw. eine verschlossene Schatzkiste), nicht was drin ist (Konni, 07.12.2026).
            // Geschenk oben, darunter eine dunkle Pille mit den fehlenden Sternen. Die Schrift passt sich der
            // Kachelbreite an, damit sie auch auf den kleinen Umhang-Kacheln lesbar bleibt (Konni, 11.12.2026).
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                val unit = 1.u
                val digits = "$need".length.coerceAtLeast(1)
                val text = minOf(1.9f, (maxWidth / unit) / (1.6f + 0.62f * digits)).coerceAtLeast(1.1f)
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        if (need < 0) ChestIcon(Modifier.fillMaxWidth(0.8f))
                        else GiftIcon(Modifier.fillMaxWidth(0.6f).heightIn(max = 9.u), color = GiftTint)
                    }
                    if (need >= 0) Row(
                        Modifier.background(M.Ink.copy(alpha = 0.8f), RoundedCornerShape(2.u))
                            .padding(horizontal = (text * 0.35f).u, vertical = (text * 0.1f).u),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((text * 0.15f).u),
                    ) {
                        Star(true, Modifier.width((text * 0.95f).u))
                        BasicText("$need", style = lilita(text, Color.White), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

/** Gesperrte Kacheln: ein ruhiges Lila-Geschenk, damit der Schrank nicht zu bunt wird. */
private val GiftTint = Color(0xFF8A63D2)

/** Ein Umhang als kleines Bild in seiner Farbe oder mit seinem Muster (Nummer wie Child.cape). */
@Composable
fun CapeSwatch(cape: Int, modifier: Modifier = Modifier) {
    val color = CapeColors.getOrElse(cape) { CapeColors[0] }
    val ctx = LocalContext.current
    val pattern = remember(cape) {
        CapePatterns.getOrNull(cape)?.let { k ->
            val id = ctx.resources.getIdentifier("capemuster_$k", "drawable", ctx.packageName)
            if (id == 0) null else ImageBitmap.imageResource(ctx.resources, id)
        }
    }
    Canvas(modifier.aspectRatio(0.8f)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.32f, h * 0.1f); lineTo(w * 0.68f, h * 0.1f)
            cubicTo(w * 0.8f, h * 0.45f, w * 0.92f, h * 0.75f, w * 0.95f, h * 0.92f)
            quadraticBezierTo(w * 0.5f, h * 0.82f, w * 0.05f, h * 0.92f)
            cubicTo(w * 0.08f, h * 0.75f, w * 0.2f, h * 0.45f, w * 0.32f, h * 0.1f)
            close()
        }
        if (pattern != null) clipPath(p) {
            // mittlerer Ausschnitt des Musters, etwa im Seitenverhältnis der Kachel (nicht verzerrt)
            val sh = (pattern.width * 1.25f).toInt().coerceAtMost(pattern.height)
            drawImage(
                pattern, srcOffset = IntOffset(0, (pattern.height - sh) / 2), srcSize = IntSize(pattern.width, sh),
                dstOffset = IntOffset(0, (h * 0.08f).toInt()), dstSize = IntSize(w.toInt(), (h * 0.9f).toInt()),
            )
        } else drawPath(p, color)
        drawPath(p, M.Ink, style = Stroke(w * 0.05f, join = StrokeJoin.Round))
        drawCircle(M.Yellow, w * 0.08f, Offset(w * 0.32f, h * 0.12f))
        drawCircle(M.Yellow, w * 0.08f, Offset(w * 0.68f, h * 0.12f))
    }
}

@Composable
fun StarChip(stars: Int, size: Dp = 4.u, text: Double = 3.2) {
    Row(
        Modifier.softCard(3.u, 0.6.u).padding(horizontal = 1.4.u, vertical = 0.6.u),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.8.u),
    ) {
        Star(true, Modifier.size(size))
        BasicText("$stars", style = lilita(text))
    }
}

/** Was als Nächstes frei wird: kleines Bild und ein Balken, der sich mit Sternen füllt. */
@Composable
fun NextRewardChip(child: Child, modifier: Modifier = Modifier) {
    val stars = child.stars
    val next = child.nextReward() ?: return
    val prev = child.rewards.lastOrNull { it.stars <= stars }?.stars ?: 0
    val k = ((stars - prev).toFloat() / (next.stars - prev)).coerceIn(0f, 1f)
    Row(
        modifier.softCard(3.u, 0.6.u).padding(horizontal = 1.2.u, vertical = 0.5.u),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.u),
    ) {
        Box(Modifier.width(14.u).height(1.8.u).comic(M.Lilac, 1.u, 0.3.u)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(k.coerceAtLeast(0.08f)).comic(M.Yellow, 1.u, 0.3.u))
        }
        // Was es ist, bleibt bis zum Auspacken geheim
        GiftIcon(Modifier.height(5.u))
    }
}

/** Bild einer Belohnung: Super Bürsti mit dem Move oder Kostüm, oder der Umhang. */
@Composable
fun RewardImage(r: Reward, modifier: Modifier = Modifier) {
    val look = LocalOutfit.current
    when (r) {
        is MoveReward -> Mascot(modifier, pose = r.pose, still = true)
        is CostumeReward -> Mascot(modifier, pose = HeroPose.FLEX, outfit = look.copy(costume = r.costume), still = true)
        is CapeReward -> CapeSwatch(r.cape, modifier)
        is BackdropReward -> BackdropPreview(r.backdrop, modifier.aspectRatio(1.2f).clip(RoundedCornerShape(1.u)))
        is EffectReward -> EffectPreview(r.effect, modifier.aspectRatio(1.2f).clip(RoundedCornerShape(1.u)))
        is JokesReward -> JokeBubble(modifier)
        is de.putzalarm.app.data.GearReward -> GearPreview(r.gear, modifier.aspectRatio(0.75f))
    }
}

/** Sprechblase mit „Haha“: Super Bürsti erzählt Witze. */
@Composable
fun JokeBubble(modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(1.3f).comic(Color.White, 2.u, 0.35.u), contentAlignment = Alignment.Center) {
        BasicText("Haha", style = lilita(2.2))
    }
}
