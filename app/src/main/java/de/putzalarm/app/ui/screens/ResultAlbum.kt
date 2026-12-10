package de.putzalarm.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import de.putzalarm.app.data.Child
import de.putzalarm.app.data.Monsters
import de.putzalarm.app.data.SessionOutcome
import de.putzalarm.app.data.Giants
import de.putzalarm.app.data.GiantStars
import de.putzalarm.app.data.ChestGear
import de.putzalarm.app.data.chestGear
import de.putzalarm.app.ui.art.GiantImage
import de.putzalarm.app.data.newRewards
import de.putzalarm.app.data.effectNow
import de.putzalarm.app.ui.art.CelebrationOverlay
import de.putzalarm.app.data.BossHp
import de.putzalarm.app.data.Bosses
import de.putzalarm.app.data.bossOfWeek
import de.putzalarm.app.ui.art.BossImage
import de.putzalarm.app.ui.art.BossBar
import de.putzalarm.app.ui.art.GermImage
import androidx.compose.animation.core.tween
import de.putzalarm.app.ui.art.MonsterImage
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.ui.art.JawResult
import de.putzalarm.app.ui.theme.softCard
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import de.putzalarm.app.ui.art.Star
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u

/** Ergebnis nach dem Putzen: Sterne, sauberes Gebiss, Monster-Zahl und der neue Sticker. */
@Composable
fun ResultScreen(
    child: Child, result: SessionResult, outcome: SessionOutcome, onHome: () -> Unit, onAlbum: () -> Unit, say: (String) -> Unit,
    sfx: de.putzalarm.app.audio.Sfx? = null,
) {
    val newSticker = outcome.sticker
    val earned = outcome.starsTotal
    val clean = result.zones.count { it }
    val stars = when { result.stars >= 10 -> 3; result.stars >= 6 -> 2; else -> 1 }
    val missed = result.zones.indexOfFirst { !it }
    // Gewinne (Ei, Schatzkiste, neuer Sticker, neue Sachen für Bürsti) verrät das Ergebnis noch nicht:
    // Die werden erst auf dem Startbildschirm ausgepackt (siehe Reveal.kt). Darum zählen hier auch nur die Putz-Sterne.
    val shown = (earned - outcome.eggStars - outcome.chestStars).coerceAtLeast(0)
    val surprise = newSticker != null || outcome.egg != null || outcome.eggStars > 0 || outcome.chest != null ||
        child.newRewards(child.stars - earned, child.stars).isNotEmpty()
    LaunchedEffect(Unit) {
        val starLine = if (shown == 1) " Ein Stern für dich!" else if (shown > 1) " $shown Sterne für dich!" else ""
        val reward = if (surprise) " Und gleich gibt es noch eine Überraschung für dich!" else ""
        val after = child.bossDamageNow
        val before = (after - earned).coerceAtLeast(0)
        // Besiegte Bosse sagt Bürsti gleich zuerst an, damit es nicht in der langen Ansage untergeht
        val boss = if (after / BossHp > before / BossHp) "Boss besiegt! Du hast ${bossOfWeek(before / BossHp).name} geschafft! Wahnsinn! " else ""
        val giant = result.giant?.let { Giants.getOrNull(it) }?.let { g ->
            if (result.giantBeaten) "" else " ${g.name} ist entkommen. Nächstes Mal schaffst du ihn!"
        } ?: ""
        val grown = outcome.levelUps.firstOrNull()?.let { (id, lv) -> " ${Monsters[id].name} ist gewachsen!" } ?: ""
        val giantWon = result.giant?.let { Giants.getOrNull(it) }?.takeIf { result.giantBeaten }?.let { "Riesen-Boss besiegt! ${it.name} ist weg! " } ?: ""
        say(boss + giantWon + (if (clean == 4) "Super geputzt! Du hast ${result.monsters} Monster verjagt!" else "Gut gemacht! ${result.monsters} Monster verjagt.") + starLine + giant + grown + reward)
    }
    BackHandler(onBack = onHome)
    Box(Modifier.fillMaxSize()) {
    // Glanz-Comic wie im Entwurf: Blau mit Licht von links oben, zarten Punkten und Strahlen hinter den Sternen
    Box(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(0f to Color(0xFF6F9DFF), 0.5f to M.Blue, 1f to Color(0xFF1F4FD6), center = Offset(500f, 300f), radius = 1500f))
            .drawBehind {
                val step = 4.2f * size.width / 100f
                var y = step / 2
                while (y < size.height) {
                    var x = step / 2
                    while (x < size.width) { drawCircle(Color.White.copy(alpha = 0.08f), step * 0.09f, Offset(x, y)); x += step }
                    y += step
                }
            },
    ) {
    de.putzalarm.app.ui.theme.HeroGlow(de.putzalarm.app.data.Backdrop.DOTS, Modifier.offset(x = (-6).u).size(60.u).alpha(0.5f))
    Box(Modifier.fillMaxSize().padding(horizontal = 5.u, vertical = 4.u)) {
        // Ohne Text: drei große Sterne über dem Gebiss sagen, wie gut es war
        Row(Modifier.align(Alignment.TopStart).fillMaxWidth(0.54f), horizontalArrangement = Arrangement.spacedBy(1.6.u, Alignment.CenterHorizontally)) {
            for (i in 0 until 3) {
                val pop = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300L + i * 350L)
                    pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
                }
                Star(i < stars, Modifier.width(if (i == 1) 9.u else 7.5.u).scale(pop.value))
            }
        }
        Row(Modifier.fillMaxSize().padding(top = 12.u), horizontalArrangement = Arrangement.spacedBy(4.u)) {
            Box(Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.fillMaxHeight(0.95f).aspectRatio(400f / 330f).padding(bottom = 0.7.u)
                        .comic(Color.White, 3.u, 0.32.u, 0.7.u).padding(2.u),
                ) {
                    JawResult(result.zones, Modifier.fillMaxSize())
                    // 0 bis 3 Sterne in der Ecke jeder Kieferzone (oben links, oben rechts, unten links, unten rechts)
                    val corners = listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)
                    result.zoneStars.forEachIndexed { zone, n -> ZoneStars(n, zone, Modifier.align(corners[zone]).fillMaxWidth(0.22f)) }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(1.4.u)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.u), verticalAlignment = Alignment.CenterVertically) {
                    val card = Modifier.height(8.5.u).padding(bottom = 0.55.u).comic(Color.White, 2.6.u, 0.32.u, 0.55.u).padding(horizontal = 1.8.u, vertical = 1.u)
                    Row(card.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.u)) {
                        GermImage(Color(0xFF7BDC5A), de.putzalarm.app.ui.art.GermKind.BLOB, Modifier.width(5.5.u))
                        BasicText("${result.monsters}", style = lilita(4.4))
                    }
                    Row(card.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.u)) {
                        Star(true, Modifier.width(5.u))
                        BasicText("+$shown", style = lilita(4.4))
                    }
                }
                BossHit(
                    child, earned,
                    Modifier.fillMaxWidth().padding(bottom = 0.55.u).comic(Color.White, 2.6.u, 0.32.u, 0.55.u).padding(horizontal = 2.u, vertical = 1.2.u),
                )
                // Was dazwischen passt, darf scrollen; die Knöpfe unten bleiben immer ganz
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(1.4.u),
                ) {
                    // Riesen-Boss dieser Runde: besiegt mit Sternen, sonst fliegt er davon
                    result.giant?.let { id ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 0.8.u).softCard(2.4.u, 0.7.u, if (result.giantBeaten) M.Mint else Color.White).padding(horizontal = 1.8.u, vertical = 0.8.u),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.6.u),
                        ) {
                            // Das echte, farbige Monster; besiegt mit dickem rotem Kreuz darüber
                            BossImage(Giants[id], Modifier.size(9.u), beaten = result.giantBeaten)
                            if (result.giantBeaten) repeat(GiantStars) { Star(true, Modifier.width(3.4.u)) }
                        }
                    }
                    // Monster, die durch erneutes Verjagen gewachsen sind
                    if (outcome.levelUps.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 0.8.u).softCard(2.4.u, 0.7.u).padding(horizontal = 1.8.u, vertical = 0.8.u),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.u),
                        ) {
                            outcome.levelUps.take(4).forEachIndexed { i, (id, lv) ->
                                val grow = remember { Animatable(levelScale(lv - 1)) }
                                LaunchedEffect(Unit) {
                                    kotlinx.coroutines.delay(2600L + i * 400L)
                                    grow.animateTo(levelScale(lv) * 1.25f, tween(250))
                                    grow.animateTo(levelScale(lv), spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
                                }
                                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(7.u), contentAlignment = Alignment.Center) {
                                        MonsterImage(Monsters[id], Modifier.fillMaxSize().scale(grow.value))
                                    }
                                    LevelStars(lv, star = 1.5.u)
                                }
                            }
                        }
                    }
                    // Schatzkarte: ein Feld weiter
                    MapStrip(
                        outcome.mapBefore,
                        Modifier.fillMaxWidth().padding(bottom = 0.55.u).comic(Color(0xFFD4F0FF), 2.6.u, 0.32.u, 0.55.u).padding(horizontal = 2.u, vertical = 0.8.u),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.u)) {
                    // Album als Bild statt Wort (nicht alle Kinder lesen schon)
                    ComicButton(onAlbum, Modifier.weight(1f), bg = Color.White) {
                        de.putzalarm.app.ui.theme.BookIcon(Modifier.size(7.u, 5.8.u))
                    }
                    ComicButton(onHome, Modifier.weight(1.4f), bg = Color(0xFF3EE0B0)) {
                        IconArt(Icon.CHECK, Modifier.size(5.u), color = Color.White)
                    }
                }
            }
        }
    }
    }
    // Freigeschalteter Feier-Effekt über allem (fängt keine Berührungen ab)
    CelebrationOverlay(child.effectNow)
    }
}

/** Karten für Schlüpflinge aus dem Überraschungsei: zartes Pastell. */
private val EggCard = Color(0xFFDDF5FF)
/** Karten für seltene Monster: Gold, gesperrt ein blasses Gold. */
private val RareGold = Color(0xFFFFE27A)
/** Gesperrte seltene Kachel: blass, damit sie nicht wie schon gefunden aussieht; die Krone als Umriss verrät das Besondere. */
private val RareLocked = Color(0xFFEDE6D6)

/** Der Boss der Woche bekommt die neuen Sterne ab: Er wackelt, und sein Lebensbalken schrumpft. Besiegt bekommt er ein rotes Kreuz. */
@Composable
private fun BossHit(child: Child, stars: Int, modifier: Modifier) {
    val after = child.bossDamageNow
    val before = (after - stars).coerceAtLeast(0)
    // Der Boss, der zu Beginn dieser Runde dran war
    val k = before / BossHp
    val boss = bossOfWeek(k)
    val wins = after / BossHp > k
    val left = remember { Animatable(1f - (before % BossHp).toFloat() / BossHp) }
    val hit = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(3400L)
        if (stars <= 0) return@LaunchedEffect
        hit.snapTo(1f)
        left.animateTo(if (wins) 0f else 1f - (after % BossHp).toFloat() / BossHp, tween(1100))
        hit.animateTo(0f, tween(500))
    }
    val beaten = left.value <= 0f
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.4.u)) {
        BossImage(boss, Modifier.width(7.u), beaten = beaten, hit = hit.value)
        Column(Modifier.weight(1f).padding(end = 0.6.u), verticalArrangement = Arrangement.spacedBy(1.u)) {
            BossBar(left.value, Modifier.fillMaxWidth().height(2.6.u))
            if (beaten) Row(horizontalArrangement = Arrangement.spacedBy(0.6.u)) { repeat(3) { Star(true, Modifier.width(2.6.u)) } }
        }
        // Gleich danach ist der nächste Boss dran
        if (beaten) BossImage(child.currentBoss, Modifier.width(5.u))
    }
}

/** Sterne einer Kieferzone, die nacheinander aufploppen. */
@Composable
private fun ZoneStars(n: Int, zone: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.3.u)) {
        for (i in 0 until 3) {
            val pop = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(1400L + zone * 450L + i * 160L)
                pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
            }
            Star(i < n, Modifier.weight(1f).scale(pop.value))
        }
    }
}

/** Monster-Album: jedes verjagte Monster wird ein Sticker. Gesperrte zeigen nur ihren Schatten. */
@Composable
fun AlbumScreen(child: Child, highlight: Int?, onBack: () -> Unit, say: (String) -> Unit = {}) {
    var shown by remember { mutableStateOf<de.putzalarm.app.data.Monster?>(null) }
    var shownBoss by remember { mutableStateOf<de.putzalarm.app.data.Boss?>(null) }
    // Weihnachtsbaum mit allen gesammelten Monstern und besiegten Bossen, nur vom 1. Dezember bis 6. Januar
    val xmas = remember { de.putzalarm.app.ui.art.isChristmasSeason() }
    var tree by remember { mutableStateOf(false) }
    if (tree && xmas) {
        ChristmasTreeScreen(child, onBack = { tree = false }, say = say)
        return
    }
    BackHandler { if (shown != null) shown = null else if (shownBoss != null) shownBoss = null else onBack() }
    Box(Modifier.fillMaxSize()) {
    // Glanz-Comic wie im Entwurf: lila Grund mit zarten Punkten, oben Reiter (Monster, Bosse, Baum) und Fortschritt
    var bossTab by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF6E46C9), Color(0xFF4A2A9A))))
            .drawBehind {
                val step = 4.2f * size.width / 100f
                var y = step / 2
                while (y < size.height) {
                    var x = step / 2
                    while (x < size.width) { drawCircle(Color.White.copy(alpha = 0.08f), step * 0.09f, Offset(x, y)); x += step }
                    y += step
                }
            }
            .padding(horizontal = 3.u, vertical = 2.6.u),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.6.u)) {
            RoundIconButton(Icon.BACK, onBack, size = 6.4.u)
            Row(
                Modifier.background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(4.u)).padding(0.5.u),
                horizontalArrangement = Arrangement.spacedBy(0.5.u),
            ) {
                AlbumTab(!bossTab, { bossTab = false }) { MonsterImage(Monsters[0], Modifier.size(4.2.u)) }
                AlbumTab(bossTab, { bossTab = true }) { BossImage(Bosses[0], Modifier.size(4.2.u)) }
                if (xmas) AlbumTab(false, { tree = true }) { IconArt(Icon.TREE, Modifier.size(4.2.u)) }
            }
            // Fortschritt: Balken und Zahl
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.2.u)) {
                Box(Modifier.weight(1f).height(2.u).background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(2.u))) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth((child.stickers.size.toFloat() / Monsters.size).coerceIn(0.03f, 1f))
                            .background(Brush.horizontalGradient(listOf(M.Yellow, M.Pink)), RoundedCornerShape(2.u)),
                    )
                }
                BasicText("${child.stickers.size}/${Monsters.size}", style = lilita(2.8, Color.White))
            }
        }
        Spacer(Modifier.height(2.u))
        if (bossTab) {
            // Bosse: besiegte in Farbe und antippbar, noch nie besiegte als Schatten mit Schloss
            LazyVerticalGrid(
                GridCells.Fixed(6), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 0.6.u, bottom = 2.u),
                horizontalArrangement = Arrangement.spacedBy(1.6.u), verticalArrangement = Arrangement.spacedBy(1.6.u),
            ) {
                items(Bosses, key = { it.id }) { b ->
                    val wins = child.bossWinsOf(b.id)
                    AlbumCard(
                        owned = wins > 0, rare = false, egg = false, fresh = false,
                        onClick = {
                            if (wins > 0) shownBoss = b
                            say(if (wins > 0) "${b.name}! Den hast du schon ${if (wins == 1) "einmal" else "$wins mal"} besiegt." else "Diesen Boss hast du noch nicht besiegt. Vielleicht kommt er bald!")
                        },
                    ) {
                        BossImage(b, Modifier.fillMaxWidth(0.78f), tint = if (wins > 0) null else Color.White.copy(alpha = 0.16f))
                        if (wins > 1) BasicText("×$wins", style = lilita(2), modifier = Modifier.align(Alignment.BottomEnd).padding(0.8.u))
                    }
                }
            }
        } else LazyVerticalGrid(
            GridCells.Fixed(6),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 0.6.u, bottom = 2.u),
            horizontalArrangement = Arrangement.spacedBy(1.6.u),
            verticalArrangement = Arrangement.spacedBy(1.6.u),
        ) {
            items(Monsters, key = { it.id }) { m ->
                val owned = m.id in child.stickers
                val fresh = m.id == highlight
                val lv = if (owned) child.level(m.id) else 1
                AlbumCard(
                    owned = owned, rare = m.rare, egg = m.egg, fresh = fresh,
                    onClick = {
                        shown = m
                        say(if (owned) "Das ist ${m.name}!" else "Den hast du noch nicht. Putz weiter, dann findest du ihn!")
                    },
                ) {
                    // Je öfter es verjagt wurde, desto größer ist es
                    MonsterImage(m, Modifier.fillMaxWidth(0.72f).scale(levelScale(lv)), tint = if (owned) null else Color.White.copy(alpha = 0.16f))
                    LevelStars(lv, Modifier.align(Alignment.TopStart).padding(0.8.u), star = 1.5.u)
                }
            }
        }
    }
    shown?.let { m -> MonsterCard(m, owned = m.id in child.stickers, level = child.level(m.id), onClose = { shown = null }) }
    shownBoss?.let { b -> BossCard(b, wins = child.bossWinsOf(b.id), onClose = { shownBoss = null }) }
    }
}

/** Reiter oben im Album: weiß, wenn gewählt. */
@Composable
private fun AlbumTab(on: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(7.u, 5.4.u).background(if (on) Color.White else Color.Transparent, RoundedCornerShape(3.u))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * Sammelkarte im Album (Glanz-Comic): weiß mit Schatten, seltene in Goldfolie, Ei-Monster pastell,
 * neue mit pulsierendem gelbem Rand, fehlende als heller Schatten mit Schloss.
 */
@Composable
private fun AlbumCard(owned: Boolean, rare: Boolean, egg: Boolean, fresh: Boolean, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val r = 2.4.u
    val sh = 0.6.u
    val ring = 0.5.u
    val pulse = if (fresh) {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "neu")
        t.animateFloat(0.4f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(800), androidx.compose.animation.core.RepeatMode.Reverse), label = "puls").value
    } else 0f
    val bg: Brush = when {
        !owned -> androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.12f))
        rare -> Brush.linearGradient(listOf(Color(0xFFFFF4B8), Color(0xFFFFD23F), Color(0xFFFFF2A0), Color(0xFFE8A900)))
        egg -> androidx.compose.ui.graphics.SolidColor(EggCard)
        else -> androidx.compose.ui.graphics.SolidColor(Color.White)
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f)
            .drawBehind {
                if (owned) drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(0f, sh.toPx()), size, CornerRadius(r.toPx()))
                drawRoundRect(bg, size = size, cornerRadius = CornerRadius(r.toPx()))
                if (fresh) {
                    val g = ring.toPx()
                    drawRoundRect(
                        M.Yellow.copy(alpha = pulse), Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g),
                        CornerRadius(r.toPx() + g), style = androidx.compose.ui.graphics.drawscope.Stroke(g),
                    )
                }
            }
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (!owned) IconArt(Icon.LOCK, Modifier.fillMaxWidth(0.26f).alpha(0.55f), color = Color.White)
    }
}

/** Großansicht eines besiegten Bosses aus dem Album (zappelt, ohne Kreuz); antippen schließt sie wieder. */
@Composable
internal fun BossCard(b: de.putzalarm.app.data.Boss, wins: Int, onClose: () -> Unit) {
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(b) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
    Box(
        Modifier.fillMaxSize().background(M.Ink.copy(alpha = 0.55f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.scale(pop.value).fillMaxHeight(0.86f).aspectRatio(0.8f)
                .comic(RareGold, 4.u, 0.7.u, 1.2.u).padding(3.u),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Das Bild nimmt nur den Platz, der nach Name und Siegen übrig bleibt, damit lange Namen nie abgeschnitten werden
            BossImage(b, Modifier.weight(1f, fill = false).fillMaxWidth())
            Spacer(Modifier.height(1.u))
            BasicText(b.name, style = lilita(5.4, align = TextAlign.Center), maxLines = 2)
            if (wins > 1) BasicText("×$wins", style = lilita(4))
        }
    }
}

/** Großansicht eines Monsters aus dem Album; antippen schließt sie wieder. */
@Composable
internal fun MonsterCard(m: de.putzalarm.app.data.Monster, owned: Boolean, level: Int = 1, onClose: () -> Unit) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "hüpfen")
    val bounce by t.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "k",
    )
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(m) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
    Box(
        Modifier.fillMaxSize().background(M.Ink.copy(alpha = 0.55f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.scale(pop.value).fillMaxHeight(0.86f).aspectRatio(0.8f)
                .comic(if (!owned) (if (m.rare || m.egg) RareLocked else M.LockPink) else if (m.rare) RareGold else if (m.egg) EggCard else Color.White, 4.u, 0.7.u, 1.2.u).padding(3.u),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            MonsterImage(
                m,
                // Das Bild nimmt nur den Platz, der nach Sternen und Name übrig bleibt, damit lange Namen nie abgeschnitten werden
                Modifier.weight(1f, fill = false).fillMaxWidth(0.9f).offset(y = (-2 * bounce).u).scale(1f + 0.04f * bounce, 1f - 0.04f * bounce),
                tint = if (owned) null else M.Ink.copy(alpha = 0.25f),
            )
            if (owned) LevelStars(level, star = 4.u)
            Spacer(Modifier.height(2.u))
            if (owned) BasicText(m.name, style = lilita(5.4, align = TextAlign.Center), maxLines = 2)
            else IconArt(Icon.LOCK, Modifier.size(7.u), color = M.Ink.copy(alpha = 0.3f))
        }
    }
}

