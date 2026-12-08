package de.putzalarm.app.ui.screens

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
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u
import java.io.File
import java.time.LocalTime

/** Start: Super Bürsti, großer Los-Knopf, Wochen-Serie und Zugang zum Album. */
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
        Mascot(Modifier.align(Alignment.BottomStart).padding(start = 4.u).fillMaxHeight(0.86f), onTap = { greet(Greetings.poke(child, suit)) })
        Row(Modifier.align(Alignment.TopStart).padding(3.5.u), verticalAlignment = Alignment.CenterVertically) {
            ComicButton(onSwitch, bg = Color.White, radius = 10.u, border = 0.45.u, shadow = 0.6.u, padding = 0.4.u) {
                ChildAvatar(child, photoDir, 6.u)
            }
            Spacer(Modifier.width(2.u))
            // Boss der Woche mit Lebensbalken; antippen erklärt ihn. Nach einem Sieg ist gleich der nächste Boss dran
            // (die besiegten zeigt das Album mit rotem Kreuz).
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
                // Innen genug Luft, damit Boss und Lebensbalken nicht am Rand kleben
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
        Column(
            Modifier.fillMaxHeight().fillMaxWidth(0.5f).align(Alignment.CenterEnd).padding(end = 5.u),
            verticalArrangement = Arrangement.Center,
        ) {
            BasicText("Hallo ${child.name}!", style = lilita(7.6), maxLines = 2)
            Spacer(Modifier.height(1.6.u))
            BasicText("Die Monster warten schon. ${if (child.brushSeconds < 120) "90 Sekunden" else "2 Minuten"}, 4 Zonen.", style = nunito(2.4, weight = androidx.compose.ui.text.font.FontWeight.ExtraBold))
            Spacer(Modifier.height(2.6.u))
            ComicButton(onStart, Modifier.fillMaxWidth(), padding = 2.2.u) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.6.u)) {
                    IconArt(Icon.PLAY, Modifier.size(5.u), color = Color.White)
                    BasicText("Monster verjagen!", style = lilita(4.4, Color.White, TextAlign.Center))
                }
            }
            Spacer(Modifier.height(2.6.u))
            val week = child.week
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.u)) {
                val slots = child.weekSlots
                val today = LocalDate.now().dayOfWeek.value - 1
                listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").forEachIndexed { i, d ->
                    val on = week[i]
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.6.u)) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).comic(if (on) M.Blue else Color.White, 10.u, if (i == today) 0.7.u else 0.45.u),
                            contentAlignment = Alignment.Center,
                        ) { BasicText(d, style = lilita(2, if (on) Color.White else M.Ink)) }
                        // Darunter: Sonne = morgens geputzt, Mond = abends geputzt; nicht geputzt ganz blass
                        Row(horizontalArrangement = Arrangement.spacedBy(0.3.u)) {
                            SlotMark(Icon.SUN, slots[i].morning, Color(0xFF8FD3FF)) // Taghimmel, damit die Sonne gut leuchtet
                            SlotMark(Icon.MOON, slots[i].evening, M.Blue)
                        }
                    }
                }
            }
            Spacer(Modifier.height(1.u))
            val s = child.streak
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    when (s) { 0 -> "Heute geht's los!"; 1 -> "1 Tag geputzt"; else -> "$s Tage in Folge geputzt" },
                    style = nunito(2),
                    modifier = Modifier.weight(1f),
                )
                // Schatzkarte: Kiste und wie weit es noch ist (gefüllte Punkte = geschaffte Felder)
                ComicButton(onMap, bg = Color(0xFFBFE8FF), radius = 2.u, border = 0.45.u, shadow = 0.7.u, padding = 1.u) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.8.u)) {
                        ChestIcon(Modifier.width(5.u))
                        androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(0.3.u)) {
                            for (row in 0 until 2) Row(horizontalArrangement = Arrangement.spacedBy(0.3.u)) {
                                for (i in row * 5 until row * 5 + 5) Box(
                                    Modifier.size(1.2.u).background(if (i < child.mapField) M.Yellow else Color.White, CircleShape).border(0.15.u, M.Ink, CircleShape),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.u))
            Row(horizontalArrangement = Arrangement.spacedBy(2.u), verticalAlignment = Alignment.CenterVertically) {
                ComicButton(onAlbum, bg = Color.White, radius = 2.u, border = 0.45.u, shadow = 0.7.u, padding = 1.u) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.u)) {
                        val last = child.stickers.lastOrNull()?.let { Monsters.getOrNull(it) } ?: Monsters[0]
                        MonsterImage(last, Modifier.width(5.u))
                        BasicText("Album  ${child.stickers.size} / ${Monsters.size}", style = lilita(2.6))
                    }
                }
                // Bürstis Schrank: Kleiderbügel, Sterne und was als Nächstes frei wird
                ComicButton(onWardrobe, bg = Color.White, radius = 2.u, border = 0.45.u, shadow = 0.7.u, padding = 1.u) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.u)) {
                        IconArt(Icon.HANGER, Modifier.size(5.u))
                        de.putzalarm.app.ui.art.Star(true, Modifier.size(3.4.u))
                        BasicText("${child.stars}", style = lilita(2.6))
                        // Was als Nächstes kommt, bleibt eine Überraschung: nur ein Geschenk
                        if (child.nextReward() != null) GiftIcon(Modifier.height(5.u))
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
            val s = c.streak
            if (s >= 2) add("Wow, $n! Schon $s Tage hintereinander geputzt. Du bist ein echter Held!")
            if (c.stickers.isNotEmpty()) add("Hallo $n! Schon ${c.stickers.size} Monster im Album. Wer kommt heute dazu?")
            if (de.putzalarm.app.ui.art.isChristmasSeason()) {
                add("Ho ho ho, $n! Der Weihnachtsmann hat mir verraten: Er liebt blitzsaubere Zähne!")
                add("Hallo $n! Draußen ist Winter, und drinnen jagen wir Monster!")
                add("Psst, $n! Die Zuckermonster haben sich in den Plätzchen versteckt. Wir finden sie!")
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

    /** Darth Bürsti spricht ein bisschen anders. */
    private fun darth(c: Child) = listOf(
        "Hallo ${c.name}, komm zu der strahlenden Seite der Macht!",
        "Die Macht der Zahnbürste ist mit dir, ${c.name}!",
        "Komm zur strahlenden Seite. Da sind die Zähne blitzblank!",
        "Mein Lichtschwert putzt heller als tausend Sonnen!",
        "Ich spüre eine Störung in der Macht. Da sind Monster in deinem Mund!",
        "Gut gemacht, junger Padawan. Deine Zähne werden immer heller!",
        "Hör zu, junger Padawan: Zwei Minuten putzen, dann gehört der Sieg uns!",
        "Junger Padawan, nimm deine Bürste. Die Monster dürfen nicht entkommen!",
        "Du lernst schnell, junger Padawan. Bald bist du ein Meister der Zahnbürste!",
        "${c.name} … ich bin … dein Zahnputz-Partner!",
        "Ich finde deinen Mangel an Zahnpasta beunruhigend.",
        "Du unterschätzt die Macht der Zahnbürste!",
        "Putzen oder nicht putzen. Ein Vielleicht gibt es nicht. Wir putzen!",
        "Das sind nicht die Monster, die du suchst … Doch, genau die sind es! Schnapp sie!",
        "Möge der Schaum mit dir sein, ${c.name}!",
        "Die Macht ist stark in dir, ${c.name}. Und deine Zähne werden es auch!",
        "Ich habe ein gutes Gefühl dabei. Deine Zähne glänzen schon!",
        "Kein Monster entkommt der Macht. Nicht in dieser Galaxis!",
        "Hörst du mich atmen? Das ist mein Superhelm. Und jetzt wird geputzt!",
    )

    /** Der Fledermaus-Held spricht tief, kurz und geheimnisvoll. */
    private fun fledermaus(c: Child): List<String> {
        val n = c.name
        return listOf(
            "Ich bin die Nacht. Und in der Nacht putzen wir Zähne, $n.",
            "Hallo $n. Die Zuckermonster zittern, wenn sie mein Zeichen sehen.",
            "Das Fledermaus-Signal leuchtet! In deinem Mund sind Monster, $n.",
            "Ich habe ein Geheimversteck. Darin liegen tausend Zahnbürsten.",
            "Ein Held braucht keine Superkräfte, $n. Nur eine Zahnbürste und Mut.",
            "In meinem Gürtel steckt alles, was ein Held braucht. Sogar Zahnpasta.",
            "Kein Monster entkommt mir. Kein einziges.",
            "Die Stadt schläft, $n. Aber vorher werden die Zähne geputzt.",
            "Ich arbeite im Dunkeln. Aber deine Zähne sollen strahlen.",
            "Gute Arbeit, $n. Du wärst ein guter Partner für mich.",
            "Psst. Ich habe ein Karies-Monster hinter deinem Backenzahn entdeckt.",
            "Na na na na na na na na, Zahn-Held! Bereit, $n?",
            "Ich bin nicht der Held, den die Monster wollen. Aber der, den deine Zähne brauchen.",
            "Mein Umhang ist schwarz. Deine Zähne werden weiß. So gehört sich das.",
            "Jede Nacht beschütze ich die Stadt. Heute beschütze ich deine Zähne, $n.",
            "Die Monster fragen sich: Wer ist dieser dunkle Ritter mit der Zahnbürste?",
            "Hast du das gehört, $n? Da kichert ein Karies-Monster. Nicht mehr lange.",
            "Ich habe ein Fledermaus-Auto, ein Fledermaus-Flugzeug und eine Fledermaus-Zahnbürste.",
            "Fledermäuse hängen kopfüber. Zahnmonster hängen bald gar nicht mehr.",
            "Warum ich eine Maske trage? Damit die Monster nicht wissen, wer sie verjagt.",
            "Der Schurke heute heißt Zucker-Joker. Wir schnappen ihn, $n.",
            "Ein Held gibt niemals auf. Auch nicht bei den hintersten Backenzähnen.",
            "Ich sehe alles, $n. Auch den Krümel zwischen deinen Zähnen.",
            "Die Nacht ist dunkel. Dein Lächeln wird hell.",
            "Zwei Minuten. Mehr brauche ich nicht. Mit dir an meiner Seite, $n.",
        )
    }

    /** Der grüne Riese redet wie ein Höhlenmensch und nennt sich selbst Hulk. */
    private fun riese(c: Child): List<String> {
        val n = c.name
        return listOf(
            "Hulk ist da! Hulk muss Monster jagen!",
            "Hallo $n! Hulk und $n jagen Monster. Zusammen!",
            "Hulk stark! $n auch stark! Monster nicht stark!",
            "Hulk hassen Zuckermonster! Hulk zerschmettern!",
            "Hulk wütend! Monster in Zahn von $n! Grrr!",
            "Hulk putzen! Schrubb, schrubb, schrubb!",
            "$n Bürste nehmen. Hulk Monster hauen.",
            "Hulk mögen saubere Zähne. Hulk nicht mögen Karies!",
            "Grrr! Hulk riechen Monster hinten bei Backenzahn!",
            "Hulk haben große Fäuste. $n haben große Zahnbürste!",
            "Hulk nicht kitzeln! Hulk sonst lachen! Hahaha!",
            "Hulk froh. $n gut putzen. Hulk stolz!",
            "Monster rennen weg! Hulk und $n gewinnen!",
            "Hulk müde. Aber erst Zähne putzen. Dann Hulk schlafen.",
            "Hulk Hunger! Aber Hulk nicht essen Zucker. Zucker macht Monster!",
            "Hulk zählen Zähne. Eins, zwei, viele! Alle sauber machen!",
            "Hulk nicht mögen Sockenmonster. Hulk nicht mögen Zahnmonster. Hulk mögen $n!",
            "Hulk ganz groß. Monster ganz klein. Hahaha!",
            "Hulk hören Monster lachen. Hulk nicht lachen. Hulk putzen!",
            "Bürste klein. Hulk groß. Trotzdem Hulk Bürste lieb!",
            "Hulk Zahnpasta essen? Nein! Zahnpasta für Zähne! Hulk lernen.",
            "Grün ist gut. Grüne Zähne nicht gut. Weiße Zähne gut!",
            "Hulk hauen Boss-Monster! Bumm! Boss weg!",
            "Hulk Freund von $n. Freunde putzen zusammen!",
            "Wer stärkster Putzer? $n stärkster Putzer! Hulk sagen das!",
            "Hulk Hose kaputt. Egal! Zähne wichtiger!",
            "Hulk brüllen: Raaah! Monster weglaufen!",
            "Erst oben putzen. Dann unten putzen. Hulk schlau!",
        )
    }

    /** Der Monster-Trainer will alle Zahn-Monster fangen und sammelt sie im Album. */
    private fun trainer(c: Child): List<String> {
        val n = c.name
        val count = c.stickers.size
        return buildList {
            add("Hallo $n! Wir schnappen sie alle! Alle Zahn-Monster!")
            add("Ich will der allerbeste Monster-Trainer werden! Und du, $n?")
            add("Ein wildes Zuckermonster erscheint! $n, ich wähle dich!")
            add("Zahnbürste, ich wähle dich! Los, $n, Schrubb-Attacke!")
            add("Unser Abenteuer beginnt, $n! Auf zur Monsterjagd!")
            add("Fangball bereit! Heute schnappen wir uns ein seltenes Monster!")
            add("Es ist sehr effektiv! Dein Putzen haut die Monster um!")
            add("Ein echter Monster-Trainer putzt morgens und abends, $n!")
            add("Schnapp sie dir alle, $n! Jedes einzelne Zahn-Monster!")
            add("Im hohen Gras hinter den Backenzähnen verstecken sich Monster!")
            add("$n, du bist schon ein richtiger Monster-Meister!")
            add("Mein Fangball wackelt. Da steckt bestimmt ein Monster drin!")
            add("Zuckermonster benutzt Klebe-Attacke! Wir kontern mit Schaum-Strahl!")
            add("Das Karies-Monster ist verwirrt! Jetzt, $n, schrubb es weg!")
            add("Ein Riesen-Boss! Das wird ein harter Kampf. Bleib stark, $n!")
            add("Deine Zahnbürste entwickelt sich! Sie wird zur Super-Zahnbürste!")
            add("Ich trage meine Kappe immer verkehrt herum, wenn es ernst wird!")
            add("Wir sind ein Team, $n! Du und ich und die Zahnbürste!")
            add("Unser Ziel: jeden Morgen und jeden Abend Monster schnappen!")
            add("Wildes Monster flieht! Das war knapp, $n. Gleich nochmal!")
            add("Ich habe von einem ganz seltenen goldenen Monster gehört. Finden wir es?")
            add("Ein guter Trainer kümmert sich um seine Zähne. Wie du, $n!")
            add("Erst das Abenteuer, dann das Schlafen. Aber vorher Zähne putzen!")
            add("Wir sind die Besten, wie keiner vor uns war!")
            add("Monster-Arena eröffnet! $n gegen die Zuckerbande. Los!")
            if (count > 0) add("Schon $count Monster im Album, $n! Wir schnappen sie alle!")
        }
    }

    fun poke(c: Child, suit: Costume = Costume.GOLD): String = pickFresh(
        when (suit) {
            Costume.FLEDERMAUS -> fledermaus(c)
            Costume.RIESE -> riese(c)
            Costume.TRAINER -> trainer(c)
            else -> pokes(c) + (if (c.hasJokes) Jokes + Jokes else emptyList()) + (if (suit == Costume.DARTH) darth(c).drop(1) else emptyList())
        },
    )

    /** Darth Bürsti begrüßt immer mit seinem Spruch von der strahlenden Seite der Macht; die Helden-Anzüge reden auf ihre Art. */
    fun next(c: Child, suit: Costume = Costume.GOLD): String = when (suit) {
        Costume.DARTH -> darth(c).first()
        Costume.FLEDERMAUS -> pickFresh(fledermaus(c))
        Costume.RIESE -> pickFresh(riese(c))
        Costume.TRAINER -> pickFresh(trainer(c))
        else -> pickFresh(all(c))
    }

    private fun pickFresh(list: List<String>): String {
        val pick = list.filter { it !in recent }.ifEmpty { list }.random()
        recent.addLast(pick)
        while (recent.size > 6) recent.removeFirst()
        return pick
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
