package de.putzalarm.app

import de.putzalarm.app.data.Child
import de.putzalarm.app.data.CostumeReward
import de.putzalarm.app.ui.art.Costume

/**
 * Familienversion (Standard, 26.12.2026): Darth Bürsti, Spinnen-Held, Fledermaus-Held, grüner Riese und Monster-Trainer
 * bleiben wie bisher. Die fünf eigenen Figuren kommen als zusätzliche Kostüme dazu.
 * Gegenstück ohne Marken-Figuren: app/src/store/java/de/putzalarm/app/Marken.kt (Bau mit -Pplaystore).
 */
object Marken {
    /** Kostüme, die es in dieser Version nicht gibt. */
    val ohne: Set<Costume> = emptySet()

    /** Welches Kostüm auf dem Gewinn-Platz eines Marken-Kostüms liegt. */
    fun statt(c: Costume): Costume = c

    /** Name des Gewinns auf dem Platz eines Marken-Kostüms ([neu] = Name des Ersatzes in der Playstore-Version). */
    fun titel(c: Costume, neu: String): String = when (c) {
        Costume.DARTH -> "Darth Bürsti mit Lichtschwert-Zahnbürste"
        Costume.SPINNE -> "der Spinnen-Held-Anzug"
        Costume.FLEDERMAUS -> "der Fledermaus-Held-Anzug"
        Costume.RIESE -> "der grüne Muskel-Riese"
        Costume.TRAINER -> "das Monster-Trainer-Kostüm"
        else -> neu
    }

    /**
     * Die fünf eigenen Figuren als zusätzliche Gewinne (nur hier, in der Playstore-Version liegen sie auf den Plätzen
     * der Marken-Kostüme). Einreihen je Kind über den Stand beim Update, siehe placeCostumes5.
     */
    val neueKostueme: List<CostumeReward> = listOf(
        CostumeReward(180, Costume.WHITE, "White Bürsti mit Super-Zahnbürste"),
        CostumeReward(420, Costume.NASHORN, "das Nashorn Rumms"),
        CostumeReward(680, Costume.WERWOLF, "Werwolf Wuffi"),
        CostumeReward(880, Costume.BROCKI, "der Fels-Riese Brocki"),
        CostumeReward(1150, Costume.ZAHNULA, "Graf Zahnula, der freundliche Vampir"),
    )

    // Rufe der Super-Moves der Marken-Kostüme
    const val RUF_SMASH = "Hulk Smash!"
    const val RUF_MACHT = "Spüre die Macht!"
    const val RUF_NETZ = "Spinnennetz!"
    const val RUF_FLEDERMAEUSE = "Fledermaus-Schwarm!"
    const val RUF_FANGBALL = "Pokéball, los!"

    /** Wie die deutsche Stimme die englischen Rufe sprechen soll. */
    /** Zusätzliche Monster-Rufe (echte Namen: nur in der Familienversion). */
    val monsterRufe: Map<String, String> = mapOf("Oh! Haaland!" to "Oh! Haaland!")

    val lautschrift: Map<String, String> = mapOf("hulk smash" to "Halk Smäsch!", "pokéball los" to "Pohkebal, los!")

    /** Darth Bürsti spricht ein bisschen anders. */
    fun darth(c: Child) = listOf(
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
    fun fledermaus(c: Child): List<String> {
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
            "Übrigens, ich habe ein Karies-Monster hinter deinem Backenzahn entdeckt.",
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
    fun riese(c: Child): List<String> {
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
    fun trainer(c: Child): List<String> {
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
}
