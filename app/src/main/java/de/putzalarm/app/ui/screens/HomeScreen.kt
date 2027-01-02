package de.putzalarm.app.ui.screens

import de.putzalarm.app.Marken
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import java.time.LocalDate
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import de.putzalarm.app.data.Child
import de.putzalarm.app.ui.art.Costume
import de.putzalarm.app.data.nextReward
import de.putzalarm.app.data.Monsters
import de.putzalarm.app.ui.art.GermImage
import de.putzalarm.app.ui.art.MonsterImage
import de.putzalarm.app.ui.art.BackdropBox
import de.putzalarm.app.data.backdropNow
import de.putzalarm.app.data.hasJokes
import de.putzalarm.app.data.outfit
import de.putzalarm.app.ui.art.BossImage
import de.putzalarm.app.ui.art.BossBar
import de.putzalarm.app.data.bossOfWeek
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.ui.art.Mascot
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.FloorShadow
import de.putzalarm.app.ui.theme.HeroGlow
import de.putzalarm.app.ui.theme.Pic
import de.putzalarm.app.ui.theme.PicArt
import de.putzalarm.app.ui.theme.drawPlayTriangle
import de.putzalarm.app.ui.theme.drawWeekTooth
import de.putzalarm.app.ui.theme.softCard
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u
import java.io.File
import java.time.LocalTime

/** Start im Glanz-Comic: Super Bürsti im Licht, großer Los-Knopf, Woche als Zähne, Kacheln für Album, Schrank und Schatzkarte. */
@Composable
fun HomeScreen(
    child: Child,
    photoDir: File,
    onStart: () -> Unit,
    onAlbum: () -> Unit,
    onWardrobe: () -> Unit,
    onSwitch: () -> Unit,
    onMap: () -> Unit = {},
    greet: (String) -> Unit,
    /** Was nach dem Putzen neu ist: wird hier groß ausgepackt, danach [onRevealDone]. */
    reveal: Reveal? = null,
    say: (String) -> Unit = greet,
    sfx: de.putzalarm.app.audio.Sfx? = null,
    onRevealDone: () -> Unit = {},
) {
    var unpacking by remember { androidx.compose.runtime.mutableStateOf(reveal != null) }
    val suit = child.outfit.costume
    LaunchedEffect(child.id) {
        androidx.compose.runtime.withFrameNanos { }
        de.putzalarm.app.ui.art.Tempo.step("Startbildschirm erstes Bild")
        // Beim Auspacken redet Bürsti zu den Geschenken, die Begrüßung entfällt dann
        // Fliegt Bürsti gerade erst herein, spricht er erst nach dem Landen
        de.putzalarm.app.ui.art.Buersti3D.awaitArrival()
        if (!unpacking) greet(Greetings.next(child, suit))
    }
    BackHandler(onBack = onSwitch)
    val snow = remember { de.putzalarm.app.ui.art.snowToday() }
    BackdropBox(child.backdropNow) {
        // Licht hinter Bürsti, passend zum Hintergrund, und ein weicher Schatten unter ihm
        HeroGlow(child.backdropNow, Modifier.align(Alignment.CenterStart).offset(x = (-12).u).size(76.u))
        FloorShadow(Modifier.align(Alignment.BottomStart).padding(start = 9.u, bottom = 1.u).width(30.u).height(4.u))
        Mascot(Modifier.align(Alignment.BottomStart).padding(start = 4.u).fillMaxHeight(0.86f), onTap = { greet(Greetings.poke(child, suit)) })
        Row(Modifier.align(Alignment.TopStart).padding(3.5.u), verticalAlignment = Alignment.CenterVertically) {
            ComicButton(onSwitch, bg = Color.White, radius = 10.u, border = 0.45.u, shadow = 0.6.u, padding = 0.4.u) {
                ChildAvatar(child, photoDir, 7.6.u)
            }
            Spacer(Modifier.width(2.u))
            // Boss der Woche mit Lebensbalken; antippen erklärt ihn. Nach einem Sieg ist gleich der nächste Boss dran.
            val boss = child.currentBoss
            val beaten = child.bossesBeatenNow
            ComicButton(
                {
                    greet(
                        if (beaten > 0) "Super! ${if (beaten == 1) "Einen Boss" else "$beaten Bosse"} hast du diese Woche schon besiegt. Jetzt kommt ${boss.name}! Jeder Stern beim Putzen trifft ihn."
                        else "Das ist ${boss.name}, der Boss dieser Woche! Jeder Stern beim Putzen trifft ihn. Putz morgens und abends, dann schaffst du ihn!",
                    )
                },
                bg = Color.White, radius = 2.4.u, border = 0.45.u, shadow = 0.6.u, padding = 0.u,
            ) {
                Row(
                    Modifier.padding(start = 1.4.u, end = 2.4.u, top = 0.8.u, bottom = 0.8.u),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.8.u),
                ) {
                    BossImage(boss, Modifier.size(6.4.u))
                    BossBar(child.bossLeft, Modifier.width(14.u).height(2.4.u))
                }
            }
        }
        // Oben rechts nur die Flamme: an so vielen Tagen insgesamt geputzt (Sterne stehen auf der Schrank-Kachel)
        ComicButton(
            { greet(if (child.flameDays >= 2) "Du hast schon an ${child.flameDays} Tagen geputzt! Weiter so!" else "Putz jeden Tag, dann wird deine Flamme immer größer!") },
            Modifier.align(Alignment.TopEnd).padding(top = 3.5.u, end = 4.u),
            bg = Color.White, radius = 5.u, border = 0.35.u, shadow = 0.6.u, padding = 0.u,
        ) {
            Row(Modifier.padding(start = 1.2.u, end = 2.u, top = 0.6.u, bottom = 0.6.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.6.u)) {
                PicArt(Pic.FLAME, Modifier.size(4.u))
                BasicText("${child.flameDays}", style = lilita(3))
            }
        }
        Column(
            Modifier.fillMaxHeight().width(46.u).align(Alignment.CenterEnd).padding(top = 12.u, end = 4.u, bottom = 3.5.u),
            verticalArrangement = Arrangement.Top,
        ) {
            // Großer Glanz-Knopf: zwei Monster flüchten vor dem Spielknopf
            ComicButton(onStart, Modifier.fillMaxWidth().height(14.u), radius = 4.u, padding = 0.u) {
                Box(Modifier.fillMaxSize()) {
                    GermImage(Color(0xFF7ED957), de.putzalarm.app.ui.art.GermKind.STAR, Modifier.align(Alignment.CenterStart).padding(start = 3.u).size(8.5.u).rotate(-10f), seed = 3f)
                    GermImage(Color(0xFFFFB020), de.putzalarm.app.ui.art.GermKind.JELLY, Modifier.align(Alignment.CenterEnd).padding(end = 3.u).size(8.5.u).rotate(8f), seed = 7f)
                    // Weißer Kreis mit Dreieck, pulsiert sanft
                    val beat = rememberInfiniteTransition(label = "los")
                    val pulse by beat.animateFloat(1f, 1.07f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "puls")
                    Box(Modifier.align(Alignment.Center).size(9.u).scale(pulse).background(Color.White, CircleShape)) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawPlayTriangle(M.Pink) }
                    }
                }
            }
            Spacer(Modifier.height(4.6.u))
            // Woche als sieben Zähne mit Mo–So darin; darunter Sonne (morgens) und Mond (abends)
            val week = child.week
            val slots = child.weekSlots
            val today = LocalDate.now().dayOfWeek.value - 1
            Row(
                Modifier.fillMaxWidth().softCard(3.u, 0.7.u).padding(horizontal = 1.4.u, vertical = 1.u),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").forEachIndexed { i, d ->
                    val on = week[i]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.4.u)) {
                        Box(Modifier.width(4.8.u).height(5.2.u).scale(if (i == today) 1.18f else 1f), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawWeekTooth(on) }
                            BasicText(d, Modifier.offset(y = (-0.5).u), style = lilita(1.5, if (on) M.Ink else Color(0xFFB9A6D8), TextAlign.Center))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(0.2.u)) {
                            SlotMark(Icon.SUN, slots[i].morning, Color(0xFF8FD3FF))
                            SlotMark(Icon.MOON, slots[i].evening, M.Blue)
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.2.u))
            // Drei gleiche Kacheln wie im Entwurf: oben farbiges Bild, unten weißer Streifen
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(1.8.u)) {
                HomeTile(
                    onAlbum, Modifier.weight(1f), Color(0xFFE6F0FF), Color(0xFFCFE0FF),
                    top = {
                        val last = child.stickers.lastOrNull()?.let { Monsters.getOrNull(it) } ?: Monsters[0]
                        MonsterImage(last, Modifier.fillMaxHeight(0.62f))
                    },
                ) {
                    Box(Modifier.weight(1f).height(1.3.u).background(Color(0xFFEFE6F7), CircleShape)) {
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth((child.stickers.size.toFloat() / Monsters.size).coerceIn(0.04f, 1f))
                                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF3EE0B0), M.Blue)), CircleShape),
                        )
                    }
                    BasicText("${child.stickers.size}/${Monsters.size}", style = lilita(1.9))
                }
                HomeTile(
                    onWardrobe, Modifier.weight(1f), Color(0xFFFFE6EF), Color(0xFFFFD0DF),
                    top = {
                        PicArt(Pic.WARDROBE, Modifier.fillMaxHeight(0.7f).aspectRatio(1f))
                        // Was als Nächstes kommt, bleibt eine Überraschung: nur ein rosa Punkt
                        if (child.nextReward() != null) Box(
                            Modifier.align(Alignment.TopEnd).padding(0.9.u).size(3.u)
                                .border(0.3.u, Color.White, CircleShape).padding(0.3.u).background(M.Pink, CircleShape),
                        ) { GiftIcon(Modifier.align(Alignment.Center).fillMaxSize(0.62f), color = Color.White) }
                    },
                ) {
                    de.putzalarm.app.ui.art.Star(true, Modifier.size(2.4.u))
                    BasicText("${child.stars}", style = lilita(2.2))
                }
                HomeTile(
                    onMap, Modifier.weight(1f), Color(0xFFE2F8FF), Color(0xFFBFE8FF),
                    top = { PicArt(Pic.MAP, Modifier.fillMaxHeight(0.7f).aspectRatio(1f)) },
                ) {
                    // Wie weit es noch zur Kiste ist (gelbe Punkte = geschaffte Felder)
                    Column(verticalArrangement = Arrangement.spacedBy(0.35.u)) {
                        for (row in 0 until 2) Row(horizontalArrangement = Arrangement.spacedBy(0.35.u)) {
                            for (i in row * 5 until row * 5 + 5) Box(
                                Modifier.size(1.25.u).background(if (i < child.mapField) M.Yellow else Color(0xFFEFE6F7), CircleShape),
                            )
                        }
                    }
                }
            }
        }
        // Im Winter schneit es ab und zu (über allem, Tippen geht hindurch)
        if (snow) de.putzalarm.app.ui.art.SnowOverlay()
        // Zurück vom Putzen: alles Neue wird jetzt Stück für Stück ausgepackt
        if (unpacking && reveal != null) RevealShow(reveal, say, sfx) {
            unpacking = false
            onRevealDone()
        }
    }
}

/** Begrüßungen von Super Bürsti. Er sagt jedes Mal etwas anderes und wiederholt die letzten Sprüche nicht. */
private object Greetings {
    private val recent = ArrayDeque<String>()

    private fun all(c: Child): List<String> {
        val n = c.name
        val hour = LocalTime.now().hour
        return buildList {
            add("Hallo $n! Ich bin Super Bürsti. Die Monster warten schon.")
            add("Hey $n! Schön, dass du da bist. Bereit für die Monsterjagd?")
            add("Hallo $n! Ich höre schon die Zuckermonster kichern. Die verjagen wir!")
            add("Super Bürsti meldet sich zum Dienst! Los geht's, $n!")
            add("Da bist du ja, $n! Meine Borsten kribbeln schon vor Aufregung.")
            add("$n, weißt du was? Die Monster zittern schon vor Angst vor dir!")
            add("Achtung, Achtung! $n ist da. Alle Monster in Deckung!")
            add("Ich habe extra meine Muskeln trainiert. Zeig mir deine Putzkraft, $n!")
            add("Hallo $n! Bist du bereit? Ich bin bereit!")
            add("Juhu, $n ist da! Heute verjagen wir ganz viele Monster, oder?")
            add("Ich verrate dir ein Geheimnis, $n: Hinter deinen Backenzähnen verstecken sich Monster. Wir finden sie alle!")
            add("Hallo Putz-Held $n! Schnapp dir deine Bürste, und los!")
            add("Tschakka! $n und Super Bürsti, das stärkste Team der Welt!")
            add("Hallo $n! Ich habe schon Tanzschritte geübt. Und du die Putzbewegung?")
            add("Wer hat die saubersten Zähne der Stadt? Bald du, $n!")
            when {
                hour < 11 -> add("Guten Morgen, $n! Nach dem Frühstück kommen die Monster. Wir sind schneller!")
                hour >= 17 -> add("Guten Abend, $n! Vor dem Schlafen jagen wir noch schnell die Monster weg.")
            }
            val s = c.flameDays
            if (s >= 2) add("Wow, $n! Du hast schon an $s Tagen geputzt. Du bist ein echter Held!")
            if (c.stickers.isNotEmpty()) add("Hallo $n! Schon ${c.stickers.size} Monster im Album. Wer kommt heute dazu?")
            if (de.putzalarm.app.ui.art.isChristmasSeason()) {
                add("Ho ho ho, $n! Der Weihnachtsmann hat mir verraten: Er liebt blitzsaubere Zähne!")
                add("Hallo $n! Draußen ist Winter, und drinnen jagen wir Monster!")
                add("Aufgepasst, $n! Die Zuckermonster haben sich in den Plätzchen versteckt. Wir finden sie!")
                add("Hey $n! Nach den Weihnachtsplätzchen kommt Super Bürsti. Bereit?")
                add("Jingle Bells, Jingle Bells, Zähne putzen schnell! Los geht's, $n!")
                add("Weißt du, was Rentiere vor dem Schlafen machen, $n? Genau, Zähne putzen!")
                add("Hallo $n! Auf meinem Wunschzettel steht nur eins: saubere Zähne für $n!")
                add("Schneeweiße Zähne zu Weihnachten? Das schaffen wir, $n!")
            }
        }
    }

    /** Sprüche, wenn das Kind Super Bürsti antippt. */
    private fun pokes(c: Child): List<String> {
        val n = c.name
        return listOf(
            "Hihi, das kitzelt!",
            "Huch! Du hast mich angetippt, $n!",
            "Ich bin Super Bürsti, der stärkste Zahnputz-Held der Welt!",
            "Willst du meine Muskeln sehen? Oh, ich bin ja eine Zahnbürste. Egal!",
            "Weißt du was? Monster mögen keinen Zahnpasta-Schaum!",
            "Tipp auf den großen Knopf, dann jagen wir die Monster!",
            "Meine Borsten sind frisch gekämmt. Sehe ich gut aus?",
            "Zwei Minuten putzen, und deine Zähne blitzen wie Sterne!",
            "Hey, nicht so doll! Ich bin doch nur aus Plastik. Hihi!",
            "Die Monster verstecken sich gern hinten bei den Backenzähnen. Das bleibt aber unter uns!",
            "Ich kann tanzen, boxen und putzen. Und du?",
            "$n, du bist ein super Putz-Held!",
            "Jeden Morgen und jeden Abend putzen. Das ist unser Geheimplan!",
            "Bereit, $n? Ich bin so was von bereit!",
        ) + (if (de.putzalarm.app.ui.art.isChristmasSeason()) listOf(
            "Ho ho ho! Hihi, das kitzelt!",
            "Ich bin so sauber wie frischer Schnee!",
            "Hast du schon Plätzchen genascht? Dann putzen wir gleich doppelt gut!",
            "Zu Weihnachten wünsche ich mir nur eins: monsterfreie Zähne!",
            "Kling, Glöckchen, klingelingeling! Die Monster müssen raus!",
            "Ein Schneemann hat keine Zähne. Zum Glück hast du welche, $n!",
        ) else emptyList())
    }

    /** Witze, sobald sie freigeschaltet sind. */
    private val Jokes = listOf(
        "Wie nennt man einen Zahn, der nie putzt? Einen Faulenzahn!",
        "Welcher Zahn geht nie zur Schule? Der Weisheitszahn. Der weiß schon alles!",
        "Was ist grün und klopft an die Tür? Ein Klopfsalat!",
        "Warum hat die Zahnbürste immer gute Laune? Weil sie jeden Tag Schaumparty feiert!",
        "Treffen sich zwei Zahnbürsten. Sagt die eine: Na, alles sauber?",
        "Was ist orange und läuft durch den Wald? Eine Wanderine!",
        "Warum können Geister so schlecht lügen? Weil man durch sie hindurchsehen kann!",
        "Was sagt der große Zahn zum kleinen Zahn? Du bist aber ein süßer Milchzahn!",
        "Was macht ein Zahnmonster, wenn ich komme? Es packt die Koffer!",
        "Was ist das Lieblingsessen von Zahnmonstern? Karies-Kuchen. Aber nicht bei dir!",
        "Was liegt am Strand und spricht undeutlich? Eine Nuschel!",
        "Was ist braun, klebrig und läuft durch die Wüste? Ein Karamel!",
    )





    /** Sprüche der zwölf Kostüme vom 21.12.2026; dazu kommen die normalen Sprüche, damit er nicht nur davon redet. */
    /** White Bürsti (bis 26.12.2026 „Darth Bürsti“) spricht ein bisschen anders, seitdem ohne Star-Wars-Anspielungen. */
    private fun white(c: Child) = listOf(
        "Hallo ${c.name}, White Bürsti ist da! Heute wird alles strahlend weiß!",
        "Du und meine Zahnbürste, ${c.name}: Zusammen sind wir unschlagbar!",
        "Weiß wie Schnee, so sollen deine Zähne sein!",
        "Meine Super-Zahnbürste putzt heller als tausend Sonnen!",
        "Ich spüre was! Da sind Monster in deinem Mund!",
        "Gut gemacht, junger Putz-Held. Deine Zähne werden immer heller!",
        "Hör zu, Putz-Partner: Zwei Minuten putzen, dann gehört der Sieg uns!",
        "Schnell, nimm deine Bürste. Die Monster dürfen nicht entkommen!",
        "Du lernst schnell, ${c.name}. Bald bist du ein Meister der Zahnbürste!",
        "Rate mal, wer heute dein Zahnputz-Partner ist, ${c.name}? Ich!",
        "Ohne Zahnpasta? Nicht mit mir! Erst mal eine Erbse Zahnpasta drauf.",
        "Unterschätze nie die Kraft einer Zahnbürste!",
        "Putzen oder nicht putzen? Gar keine Frage: Wir putzen!",
        "Siehst du die Monster da? Genau die schnappen wir uns!",
        "Viel Schaum und viel Glück, ${c.name}!",
        "Du bist stark, ${c.name}. Und deine Zähne werden es auch!",
        "Ich habe ein gutes Gefühl dabei. Deine Zähne glänzen schon!",
        "Kein Monster entkommt mir. Nicht ein einziges!",
        "Mein Superhelm glänzt. Gleich glänzen auch deine Zähne!",
    )

    /** Werwolf Wuffi (seit 26.12.2026 statt des Fledermaus-Helden): ein freundlicher, verspielter Wolf, der den Mond anheult. */
    private fun werwolf(c: Child): List<String> {
        val n = c.name
        return listOf(
            "Auuuu! Hallo $n, ich bin Wuffi! Zeit für die Monsterjagd!",
            "Ich habe eine super Nase. Ich rieche jedes Zuckermonster, $n!",
            "Wenn der Mond scheint, heule ich. Und dann putze ich meine Zähne!",
            "Wölfe haben starke Zähne. Damit das so bleibt, putzen wir sie!",
            "Wuff! Ich meine: Los geht's, $n!",
            "Mein Fell ist flauschig, aber meine Zähne sind blitzblank.",
            "Ich wedle mit dem Schwanz, wenn du gut putzt, $n!",
            "Auuuu! Die Monster zittern, wenn sie mich heulen hören!",
            "Ein Wolf ist nie allein. Du und ich, wir sind ein Rudel, $n!",
            "Schnüffel, schnüffel. Da hinten am Backenzahn sitzt ein Monster!",
            "Ich bin ein Werwolf, aber ein ganz lieber. Ich mag nur keine Karies!",
            "Knochen kauen ist toll. Zähne putzen ist noch besser!",
            "Mein Lieblingsessen? Alles, außer Zuckermonster!",
            "Ich habe große Ohren. Ich höre die Monster kichern, $n!",
            "Bei Vollmond werde ich ein Wolf. Beim Putzen werde ich ein Held!",
            "Zwei Minuten putzen. Das schafft unser Rudel locker!",
            "Kratz, kratz! Nein, nicht kratzen, schrubben, $n!",
            "Auuuu! Saubere Zähne sind das Schönste für einen Wolf!",
            "Mein Heulen pustet die Monster weg. Und deine Bürste holt den Rest!",
            "Gute Arbeit, $n! Dafür gibt es ein ganz lautes Auuuu!",
        )
    }

    /** Der Fels-Riese Brocki (bis 26.12.2026 der grüne Riese) redet wie ein Höhlenmensch und nennt sich selbst Brocki. */
    private fun brocki(c: Child): List<String> {
        val n = c.name
        return listOf(
            "Brocki ist da! Brocki muss Monster jagen!",
            "Hallo $n! Brocki und $n jagen Monster. Zusammen!",
            "Brocki stark! $n auch stark! Monster nicht stark!",
            "Brocki hassen Zuckermonster! Brocki machen Monster zu Kieselstein!",
            "Brocki brummig! Monster in Zahn von $n! Grrr!",
            "Brocki putzen! Schrubb, schrubb, schrubb!",
            "$n Bürste nehmen. Brocki Monster hauen.",
            "Brocki mögen saubere Zähne. Brocki nicht mögen Karies!",
            "Grrr! Brocki riechen Monster hinten bei Backenzahn!",
            "Brocki haben große Fäuste. $n haben große Zahnbürste!",
            "Brocki nicht kitzeln! Brocki sonst lachen! Hahaha!",
            "Brocki froh. $n gut putzen. Brocki stolz!",
            "Monster rennen weg! Brocki und $n gewinnen!",
            "Brocki müde. Aber erst Zähne putzen. Dann Brocki schlafen.",
            "Brocki Hunger! Aber Brocki nicht essen Zucker. Zucker macht Monster!",
            "Brocki zählen Zähne. Eins, zwei, viele! Alle sauber machen!",
            "Brocki nicht mögen Sockenmonster. Brocki nicht mögen Zahnmonster. Brocki mögen $n!",
            "Brocki ganz groß. Monster ganz klein. Hahaha!",
            "Brocki hören Monster lachen. Brocki nicht lachen. Brocki putzen!",
            "Bürste klein. Brocki groß. Trotzdem Brocki Bürste lieb!",
            "Brocki Zahnpasta essen? Nein! Zahnpasta für Zähne! Brocki lernen.",
            "Brocki aus Stein. Stein ist hart. Zähne auch hart. Brocki passen auf Zähne auf!",
            "Brocki hauen Boss-Monster! Bumm! Boss weg!",
            "Brocki Freund von $n. Freunde putzen zusammen!",
            "Wer stärkster Putzer? $n stärkster Putzer! Brocki sagen das!",
            "Brocki Kristall leuchten! Kristall sagen: Zähne putzen!",
            "Brocki brüllen: Raaah! Monster weglaufen!",
            "Erst oben putzen. Dann unten putzen. Brocki schlau!",
        )
    }

    /** Graf Zahnula (seit 26.12.2026 statt des Monster-Trainers) ist ein freundlicher Vampir, der blitzblanke Zähne liebt. */
    private fun zahnula(c: Child): List<String> {
        val n = c.name
        val count = c.stickers.size
        return buildList {
            add("Guten Abend, $n! Ich bin Graf Zahnula, und ich liebe blitzblanke Zähne!")
            add("Siehst du meine zwei Zähnchen? Die glänzen, weil ich jeden Abend putze.")
            add("Ich putze nur bei Mondschein. Und heute putzt du mit mir, $n!")
            add("Knoblauch mag ich nicht. Zuckermonster mag ich noch weniger!")
            add("Mein Umhang ist rot wie Erdbeeren. Aber Zucker? Nein danke!")
            add("Ich schlafe den ganzen Tag. Aber vorher putze ich meine Zähne!")
            add("Muhahaha! Keine Sorge, das ist nur mein freundliches Lachen.")
            add("Ein Graf braucht ein strahlendes Lächeln. Zeig mir deins, $n!")
            add("Ich wittere Monster! Sie verstecken sich hinter deinem Backenzahn!")
            add("Mein Schloss hat hundert Zimmer. Und in jedem liegt eine Zahnbürste.")
            add("Fledermäuse sind meine Freunde. Zuckermonster sind es nicht!")
            add("Mitternacht ist Putzzeit. Na gut, jetzt gerade ist auch Putzzeit!")
            add("Ich trinke nur Tomatensaft. Und danach putze ich die Zähne!")
            add("Zwei Minuten putzen, $n. Für einen Grafen ist das Ehrensache.")
            add("Ich habe kein Spiegelbild, $n. Sag du mir, ob meine Zähne glänzen!")
            add("Bitte nicht so viel Süßes! Davon bekommen sogar Vampire Löcher in den Zähnen.")
            add("Huii, ich flattere los! Zusammen verjagen wir die Monster, $n!")
            add("Ein echter Graf putzt oben, unten, vorne und hinten.")
            add("Gute Nacht, Monster! Hallo, saubere Zähne!")
            add("Mein Umhang wirbelt die Monster weg. Und deine Bürste schrubbt den Rest!")
            if (count > 0) add("Schon $count Monster im Album, $n! In meinem Schloss ist noch viel Platz.")
        }
    }

    private val KostuemeNeu = setOf(Costume.ASTRONAUT, Costume.NINJA, Costume.DINO, Costume.ROBOTER, Costume.RITTER, Costume.HAI,
        Costume.MAGIER, Costume.FEUERWEHR, Costume.PHARAO, Costume.EISCREME, Costume.BLITZ, Costume.PILOT,
        Costume.SCHNEEMANN, Costume.PINGUIN, Costume.DRACHE, Costume.BIENE, Costume.POLIZEI, Costume.LOEWE, Costume.RENNFAHRER)

    private fun kostuem(c: Child, suit: Costume): List<String> {
        val n = c.name
        return when (suit) {
            Costume.ASTRONAUT -> listOf(
                "Houston, wir haben ein Problem: Zuckermonster an Bord!",
                "Drei, zwei, eins, Start! Ab zur Monsterjagd, $n!",
                "Im Weltall gibt es keine Zahnbürsten. Darum habe ich meine mitgebracht!",
                "Ein kleiner Schritt für dich, ein großer Schritt für saubere Zähne!",
                "Ich schwebe schon ganz leicht vor Freude, $n!",
                "Funkspruch an $n: Monster hinter den Backenzähnen gesichtet!",
            )
            Costume.NINJA -> listOf(
                "Übrigens, $n: Ninjas putzen ganz leise. Die Monster merken nichts.",
                "Schnell wie der Wind, leise wie ein Schatten: der Zahnputz-Ninja!",
                "Hai-ja! Ein Wurfstern für jedes Zuckermonster!",
                "Ein wahrer Ninja putzt jeden Zahn. Auch die ganz hinten.",
                "Ich verstecke mich hinter dem Zahn. Siehst du mich, $n?",
                "Ninja-Regel Nummer eins: niemals das Zähneputzen vergessen!",
            )
            Costume.DINO -> listOf(
                "Roooaar! Ich bin der Zahnputz-Saurier!",
                "Dinos hatten riesige Zähne, $n. Stell dir vor, wie lange die putzen mussten!",
                "Mein Schwanz wackelt, weil ich mich so freue!",
                "Ich fresse keine Monster. Ich putze sie weg! Roar!",
                "Selbst ein T-Rex putzt sich abends die Zähne, $n!",
                "Stampf, stampf! Der Dino kommt zur Monsterjagd!",
            )
            Costume.ROBOTER -> listOf(
                "Piep. Bop. Zahnputz-Programm wird gestartet.",
                "Meine Lichter blinken. Das heißt: Ich freue mich, $n!",
                "Scanne Zähne. Monster gefunden. Putz-Modus an!",
                "Ich bin ein Roboter. Ich vergesse nie das Zähneputzen. Piep!",
                "Akku voll, Bürste bereit, $n!",
                "Bieep. Fehler: Zu viele Zuckermonster. Lösung: Putzen!",
            )
            Costume.RITTER -> listOf(
                "Zu Befehl, $n! Ich verteidige deine Zähne!",
                "Mit Schild und Zahnbürsten-Schwert gegen die Zuckerbande!",
                "Für die Burg der sauberen Zähne! Attacke!",
                "Ein edler Ritter putzt zweimal am Tag, $n.",
                "Hebt die Zugbrücke! Die Monster kommen nicht durch!",
                "Ich schlage dich zum Ritter der blitzblanken Zähne, $n!",
            )
            Costume.HAI -> listOf(
                "Haie haben ganz viele Zähne, $n. Und alle sind blitzsauber!",
                "Dadum, dadum, dadum... da kommt der Zahnputz-Hai!",
                "Ich schwimme durch deinen Mund und jage Monster!",
                "Haie bekommen immer wieder neue Zähne. Du nicht. Also gut putzen!",
                "Meine Rückenflosse zeigt: Hier wird geputzt!",
                "Schnapp! Wieder ein Zuckermonster weniger, $n!",
            )
            Costume.MAGIER -> listOf(
                "Abrakadabra, Zuckermonster weg, da!",
                "Ich kenne einen Zauberspruch für weiße Zähne: Putzen!",
                "Mein Zauberstab leuchtet. Er spürt Monster in deinem Mund, $n!",
                "Hokuspokus, Fidibus, sauber ist der Zahn zum Schluss!",
                "Der große Zauberer braucht deine Hilfe, $n!",
                "Simsalabim! Heute verzaubern wir die Zuckerbande.",
            )
            Costume.FEUERWEHR -> listOf(
                "Tatü tata, die Zahnputz-Feuerwehr ist da!",
                "Alarm, $n! Zuckermonster im Mund gemeldet!",
                "Wasser marsch! Gleich spülen wir die Monster weg!",
                "Helm auf, Schlauch bereit, los geht die Monsterjagd!",
                "Die Feuerwehr hilft immer. Auch beim Zähneputzen, $n!",
                "Einsatz erfolgreich, wenn alle Zähne glänzen!",
            )
            Costume.PHARAO -> listOf(
                "Ich bin der große Pharao Bürstamun!",
                "In meiner Pyramide gibt es keine Zuckermonster, $n.",
                "Der Pharao befiehlt: Zähne putzen!",
                "Meine Krone ist aus Gold. Deine Zähne sollen so glänzen!",
                "Selbst die Mumien putzen sich die Zähne. Glaube ich.",
                "Willkommen im alten Ägypten, $n! Hier jagen wir Monster.",
            )
            Costume.EISCREME -> listOf(
                "Ich sehe lecker aus, aber ich mag die Zuckermonster gar nicht!",
                "Brrr, ganz schön kalt hier oben auf meinem Kopf!",
                "Nach dem Eis kommt immer das Zähneputzen, $n!",
                "Erdbeere, Minze und eine Kirsche. Und danach ganz viel putzen!",
                "Die Zuckermonster denken, ich bin echtes Eis. Reingefallen!",
                "Pass auf, ich tropfe gleich vor Freude, $n!",
            )
            Costume.BLITZ -> listOf(
                "Zack! Schneller als der Blitz ist der Zahn sauber!",
                "Ich bin so schnell, die Monster sehen nur noch Streifen!",
                "Blitz-Alarm, $n! Ab ins Bad!",
                "Mit Blitzgeschwindigkeit gegen die Zuckerbande!",
                "Aber beim Putzen nicht zu schnell, $n. Schön gründlich!",
                "Wusch! Schon bin ich bei dir.",
            )
            Costume.PILOT -> listOf(
                "Hier spricht dein Pilot. Wir fliegen zur Monsterjagd!",
                "Bitte anschnallen, $n. Gleich heben wir ab!",
                "Raketen-Stiefel an, Brille auf, los!",
                "Kurs auf die Backenzähne, volle Kraft voraus!",
                "Pilot an $n: Zuckermonster auf drei Uhr!",
                "Landung geglückt. Jetzt wird geputzt!",
            )
            // 30.12.2026
            Costume.SCHNEEMANN -> listOf(
                "Brrr, ist das schön kalt! Genau richtig für einen Schneemann.",
                "Meine Nase ist eine Möhre. Und meine Zähne putze ich trotzdem jeden Tag, $n!",
                "Achtung, Schneeball-Alarm für alle Zuckermonster!",
                "Ich schmelze nur bei einem: deinem strahlenden Lächeln, $n!",
                "Schnee ist weiß, und deine Zähne gleich auch!",
                "Mein Zylinder ist schick, oder? Jetzt ab ins Bad!",
            )
            Costume.PINGUIN -> listOf(
                "Watschel, watschel! Ich komme zum Zähneputzen, $n!",
                "Pinguine lieben Fisch. Zuckermonster lieben wir gar nicht!",
                "Zack, ein Bauchrutscher! Und schon bin ich bei dir.",
                "Im Eis ist es kalt, aber sauber putzen hält warm!",
                "Mit Fliege und Frack putzt es sich am feinsten, $n!",
                "Fliegen kann ich nicht. Aber Monster verjagen kann ich super!",
            )
            Costume.DRACHE -> listOf(
                "Fauch! Ich bin ein freundlicher Drache, $n. Nur Monster mag ich nicht!",
                "Drachen bewachen Schätze. Deine Zähne sind mein größter Schatz!",
                "Meine Flügel sind bereit. Ab zur Monsterjagd!",
                "Ein bisschen Feuer, und die Zuckermonster rennen weg!",
                "Auch Drachen putzen zweimal am Tag, $n!",
                "Hast du meinen Schwanz gesehen? Der wedelt vor Freude!",
            )
            Costume.BIENE -> listOf(
                "Summ, summ! Fleißige Bienen putzen fleißig Zähne, $n!",
                "Honig ist süß. Darum putzen wir danach ganz gründlich!",
                "Ich fliege von Zahn zu Zahn, wie von Blume zu Blume!",
                "Bienen arbeiten im Team. Du und ich, $n, wir sind ein Super-Team!",
                "Summ! Die Monster hören mich schon kommen.",
                "Gelb und schwarz, und gleich blitzeblank!",
            )
            Costume.POLIZEI -> listOf(
                "Halt, Polizei! Alle Zuckermonster sofort stehen bleiben!",
                "Achtung, $n! Wir haben eine Monster-Bande im Mund gemeldet bekommen.",
                "Ich passe auf deine Zähne auf. Das ist mein Job!",
                "Trillerpfeife bereit! Gleich geht der Einsatz los.",
                "Die Zuckermonster sind verhaftet, wenn du gut putzt, $n!",
                "Einsatz beendet, wenn alle Zähne glänzen!",
            )
            Costume.LOEWE -> listOf(
                "Roaaar! Ich bin der König der Zahnbürsten, $n!",
                "Meine Mähne ist wild, aber meine Zähne sind sauber!",
                "Ein Löwe hat starke Zähne. Und du gleich auch!",
                "Die Monster zittern schon, wenn sie mich brüllen hören!",
                "Zeig mal deine Löwenzähne, $n!",
                "Auf in den Dschungel, auf zur Monsterjagd!",
            )
            Costume.RENNFAHRER -> listOf(
                "Auf die Plätze, fertig, putzen!",
                "Brumm, brumm! Ich gebe Vollgas gegen die Monster, $n!",
                "Boxenstopp im Bad: Zähne putzen und weiter geht's!",
                "Die Zielflagge gibt es erst, wenn alle Zähne sauber sind!",
                "Schnell fahren ja, schnell putzen nein. Schön gründlich, $n!",
                "Mein Helm sitzt, die Bürste ist bereit. Start!",
            )
            else -> emptyList()
        }
    }

    fun poke(c: Child, suit: Costume = Costume.GOLD): String = pickFresh(
        when (suit) {
            Costume.FLEDERMAUS -> Marken.fledermaus(c)
            Costume.RIESE -> Marken.riese(c)
            Costume.TRAINER -> Marken.trainer(c)
            Costume.WERWOLF -> werwolf(c)
            Costume.BROCKI -> brocki(c)
            Costume.ZAHNULA -> zahnula(c)
            in KostuemeNeu -> kostuem(c, suit) + kostuem(c, suit) + pokes(c)
            else -> pokes(c) + (if (c.hasJokes) Jokes + Jokes else emptyList()) +
                (if (suit == Costume.DARTH) Marken.darth(c).drop(1) else if (suit == Costume.WHITE) white(c).drop(1) else emptyList())
        },
    )

    /** Darth Bürsti und White Bürsti begrüßen immer mit ihrem ersten Spruch; die Helden-Anzüge reden auf ihre Art. */
    fun next(c: Child, suit: Costume = Costume.GOLD): String = when (suit) {
        Costume.DARTH -> Marken.darth(c).firstOrNull() ?: pickFresh(all(c))
        Costume.FLEDERMAUS -> pickFresh(Marken.fledermaus(c).ifEmpty { all(c) })
        Costume.RIESE -> pickFresh(Marken.riese(c).ifEmpty { all(c) })
        Costume.TRAINER -> pickFresh(Marken.trainer(c).ifEmpty { all(c) })
        Costume.WHITE -> white(c).first()
        Costume.WERWOLF -> pickFresh(werwolf(c))
        Costume.BROCKI -> pickFresh(brocki(c))
        Costume.ZAHNULA -> pickFresh(zahnula(c))
        in KostuemeNeu -> pickFresh(kostuem(c, suit) + all(c))
        else -> pickFresh(all(c))
    }

    private fun pickFresh(list: List<String>): String {
        val pick = list.filter { it !in recent }.ifEmpty { list }.random()
        recent.addLast(pick)
        while (recent.size > 6) recent.removeFirst()
        return pick
    }

}

/** Kachel auf dem Start-Bildschirm: weiße Karte, oben ein farbiges Bild, unten ein weißer Streifen. */
@Composable
private fun HomeTile(
    onClick: () -> Unit, modifier: Modifier, topA: Color, topB: Color,
    top: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    bottom: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(3.u)
    Column(
        modifier.fillMaxHeight().softCard(3.u, 0.7.u)
            .then(Modifier.clip(shape))
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = onClick),
    ) {
        Box(
            Modifier.fillMaxWidth().weight(1f).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(topA, topB))),
            contentAlignment = Alignment.Center,
            content = top,
        )
        Row(
            Modifier.fillMaxWidth().padding(start = 1.u, end = 1.u, top = 0.8.u, bottom = 1.1.u),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.7.u, Alignment.CenterHorizontally),
            content = bottom,
        )
    }
}

/** Kleines Tageszeit-Zeichen unter einem Wochentag: farbig, wenn zu der Zeit geputzt wurde, sonst ganz blass. */
@Composable
private fun SlotMark(icon: Icon, done: Boolean, color: Color) {
    Box(
        Modifier.size(2.6.u).alpha(if (done) 1f else 0.22f)
            .background(if (done) color else Color.Transparent, CircleShape)
            .border(0.25.u, M.Ink, CircleShape).padding(0.4.u),
    ) { IconArt(icon, Modifier.fillMaxSize(), color = M.Ink) }
}
