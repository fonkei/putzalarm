package de.putzalarm.app.ui.art

import de.putzalarm.app.Marken
import android.annotation.SuppressLint
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.json.JSONObject

/** Posen von Super Bürsti, je mit ihren Einzelbildern (aus tools/render_sprites.js). */
enum class HeroPose(val key: String, val frames: Int, val frameMs: Int) {
    // Tempo wie die Bewegungen des 3D-Bürsti (eine Runde = Bilder x frameMs), damit der Wechsel nicht auffällt
    FLEX("flex", 2, 800), WAVE("wave", 4, 250), JUBEL("jubel", 4, 250),
    DANCE("dance", 4, 300), BRUSH("brush", 4, 75), BOX("box", 4, 275),
    MOONWALK("moonwalk", 4, 300), KARATE("karate", 4, 650), JACK("jack", 4, 225), SPIN("spin", 4, 300),
    ROBOT("robot", 4, 600), GUITAR("guitar", 4, 125), FLY("fly", 4, 500),
    // Neu im November 2026 (nur hinten anhängen)
    FLOSS("floss", 4, 200), DAB("dab", 4, 550), CHICKEN("chicken", 4, 150), HULA("hula", 4, 225),
    STOMP("stomp", 4, 325), RUN("run", 4, 138),
    // Dezember 2026: „Six seven“ (ohne Sterne für alle frei, er ruft es dazu)
    SIXSEVEN("sixseven", 4, 188),
    // 21.12.2026: Fallrückzieher, nur für den Signature-Move im Fußball-Anzug (Bilder nur für dieses Kostüm)
    FALLRUECK("fallrueck", 8, 190),
    // 21.12.2026: Netz-Schuss mit ausgestrecktem Arm, nur für den Signature-Move im Spinnen-Anzug
    NETZ("netz", 4, 300),
    // 26.12.2026: Wolfsgeheul, nur für den Signature-Move von Werwolf Wuffi (Kopf in den Nacken, Mund rund offen)
    HEUL("heul", 4, 400),
    // 26.12.2026: Horn-Angriff, nur für den Signature-Move von Nashorn Rumms (Kopf gesenkt, stürmt nach links)
    HORN("horn", 4, 150);

    companion object {
        /** Bewegungen, die Super Bürsti von Anfang an kann; die übrigen schaltet man mit Sternen frei. */
        val Basic = listOf(FLEX, WAVE, JUBEL, DANCE, BRUSH, BOX, JACK)
        /** Bewegungen für Schrank und Sterne-Gewinne (ohne den Fallrückzieher, den gibt es nur im Signature-Move). */
        val Selectable get() = entries.filter { it != FALLRUECK && it != NETZ && it != HEUL && it != HORN }
    }
}

/** Kostüme von Super Bürsti (Körperbilder je Kostüm, der Umhang wird extra eingefärbt). */
enum class Costume(val key: String) { GOLD("gold"), CHROM("chrom"), NEON("neon"), DARTH("darth"), FEUER("feuer"), EIS("eis"),
    // Neu im Dezember 2026 (nur hinten anhängen, gespeichert wird [key])
    FUSSBALL("fussball"), BALLERINA("ballerina"), SPINNE("spinne"), WEIHNACHT("weihnacht"), EINHORN("einhorn"),
    // Zweite Runde Dezember 2026
    FLEDERMAUS("fledermaus"), RIESE("riese"), TRAINER("trainer"),
    // 21.12.2026: zwölf neue Kostüme
    ASTRONAUT("astronaut"), NINJA("ninja"), DINO("dino"), ROBOTER("roboter"), RITTER("ritter"), HAI("hai"), MAGIER("magier"),
    FEUERWEHR("feuerwehr"), PHARAO("pharao"), EISCREME("eiscreme"), BLITZ("blitz"), PILOT("pilot"),
    // 26.12.2026: eigene Figuren. In der Familienversion zusätzlich, in der Playstore-Version statt Darth, Spinnen-Held,
    // Fledermaus-Held, grünem Riesen und Monster-Trainer (siehe Marken)
    WHITE("white"), NASHORN("nashorn"), WERWOLF("werwolf"), BROCKI("brocki"), ZAHNULA("zahnula"),
    // 30.12.2026: sieben neue Kostüme
    SCHNEEMANN("schneemann"), PINGUIN("pinguin"), DRACHE("drache"), BIENE("biene"), POLIZEI("polizei"), LOEWE("loewe"), RENNFAHRER("rennfahrer");

    companion object {
        /** Die Kostüme dieser Version (die Playstore-Version hat die Marken-Figuren nicht). */
        val Available: List<Costume> get() = entries.filter { it !in Marken.ohne }
    }
}

/** Wo ein Ausrüstungsteil sitzt: auf dem Kopf oder vor den Augen. */
enum class GearSlot { HAT, GLASSES }

/** Ausrüstung für Super Bürsti, je eine eigene Bild-Ebene (acc_<key>_<pose>_<bild>). Gespeichert wird [key]. */
enum class Gear(val key: String, val slot: GearSlot) {
    PARTY("party", GearSlot.HAT), COWBOY("cowboy", GearSlot.HAT), WIKINGER("wikinger", GearSlot.HAT),
    FEUERWEHR("feuerwehr", GearSlot.HAT), BAUHELM("bauhelm", GearSlot.HAT), PIRAT("pirat", GearSlot.HAT),
    KRONE("krone", GearSlot.HAT), ZAUBERER("zauberer", GearSlot.HAT),
    SONNENBRILLE("sonnenbrille", GearSlot.GLASSES), HERZBRILLE("herzbrille", GearSlot.GLASSES), TAUCHER("taucher", GearSlot.GLASSES),
    // Neu am 21.12.2026: die zweite Runde Schätze aus den Schatzkisten (ChestGear2)
    SOMBRERO("sombrero", GearSlot.HAT), KOCHMUETZE("kochmuetze", GearSlot.HAT), PROPELLER("propeller", GearSlot.HAT),
    HASENOHREN("hasenohren", GearSlot.HAT), DIADEM("diadem", GearSlot.HAT),
    STERNBRILLE("sternbrille", GearSlot.GLASSES), NASENBRILLE("nasenbrille", GearSlot.GLASSES), AUGENKLAPPE("augenklappe", GearSlot.GLASSES),
    // 30.12.2026: die dritte Runde Schätze aus den Schatzkisten (ChestGear3)
    PUDELMUETZE("pudelmuetze", GearSlot.HAT), OHRENSCHUETZER("ohrenschuetzer", GearSlot.HAT), ZYLINDER("zylinder", GearSlot.HAT),
    BLUMENKRANZ("blumenkranz", GearSlot.HAT), DETEKTIV("detektiv", GearSlot.HAT),
    SKIBRILLE("skibrille", GearSlot.GLASSES), BRILLE3D("brille3d", GearSlot.GLASSES), MONOKEL("monokel", GearSlot.GLASSES);

    companion object {
        fun of(key: String): Gear? = entries.firstOrNull { it.key == key }
    }
}

/** Ein Bild mit seiner Lage im ganzen Bild von Super Bürsti (450 × 600 Bildpunkte). */
class Placed(val img: ImageBitmap, val at: IntOffset)

/**
 * Fertig gerenderte 3D-Bilder von Super Bürsti und den Monstern aus res/drawable-nodpi.
 * Super Bürsti besteht aus zwei Ebenen: dem Körper im Kostüm und dem weißen Umhang, den die App einfärbt.
 * Jedes Bild wird beim ersten Gebrauch geladen und dann behalten; [preload] lädt ein Kostüm im Hintergrund vor.
 */
object Sprites {
    // Gleiche Reihenfolge wie die Palette in data/Data.kt und in tools/render_sprites.js
    private val palette = listOf(0xFFFF5D8F, 0xFF7BDC5A, 0xFFFFB627, 0xFF5AC8FA, 0xFFB57BFF, 0xFFFF7A5C, 0xFF3EE0B0, 0xFFFFD23F)
        .map { Color(it) }
    private lateinit var res: Resources
    private lateinit var pkg: String
    // Lesen ohne Sperre: Während im Hintergrund vorgeladen wird, muss das Zeichnen nie auf ein Bild warten,
    // das gerade für etwas anderes entpackt wird (das machte Animationen hakelig).
    private val cache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

    /** Wo jedes zugeschnittene Bild und der Mund-Ausschnitt (Grinsen/Lachen) im ganzen Bild liegen. */
    private var at: Map<String, IntOffset> = emptyMap()
    private var mouthAt: Map<String, IntOffset> = emptyMap()
    var frameSize = IntSize(450, 600)
        private set
    var mouthSize = IntSize(84, 64)
        private set

    fun init(resources: Resources, packageName: String) {
        res = resources
        pkg = packageName
        runCatching {
            val id = resources.getIdentifier("hero_layout", "raw", packageName)
            val o = JSONObject(resources.openRawResource(id).bufferedReader().readText())
            frameSize = IntSize(o.getInt("w"), o.getInt("h"))
            mouthSize = IntSize(o.getInt("mw"), o.getInt("mh"))
            fun JSONObject.offsets() = keys().asSequence().associateWith { k -> getJSONArray(k).let { IntOffset(it.getInt(0), it.getInt(1)) } }
            at = o.getJSONObject("at").offsets()
            mouthAt = o.getJSONObject("mouth").offsets()
        }
        // Lage der Bilder der Marken-Figuren: nur in der Familienversion vorhanden (26.12.2026)
        runCatching {
            val id = resources.getIdentifier("hero_layout_marken", "raw", packageName)
            if (id != 0) {
                val o = JSONObject(resources.openRawResource(id).bufferedReader().readText()).getJSONObject("at")
                at = at + o.keys().asSequence().associateWith { k -> o.getJSONArray(k).let { IntOffset(it.getInt(0), it.getInt(1)) } }
            }
        }
    }

    private fun frameKey(pose: HeroPose, frame: Int) = "${pose.key}_${frame % pose.frames}"

    /** Der Pharao legt unter einem Hut sein Kopftuch ab (wie in 3D), dafür gibt es eigene Bilder "pharaohut". */
    private fun bodyKey(costume: Costume, hat: Boolean) = if (hat && costume == Costume.PHARAO) "pharaohut" else costume.key

    fun hero(costume: Costume, pose: HeroPose, frame: Int, hat: Boolean = false): Placed {
        val name = "hero_${bodyKey(costume, hat)}_${frameKey(pose, frame)}"
        return Placed(get(name), at[name] ?: IntOffset.Zero)
    }

    /** Der weiße Umhang zum selben Bild, oder null, wenn er ganz verdeckt ist. */
    fun cape(pose: HeroPose, frame: Int): Placed? {
        val name = "cape_${frameKey(pose, frame)}"
        val pos = at[name] ?: return null
        return Placed(get(name), pos)
    }

    /** Mund-Ausschnitt für [mouth] 1 = Grinsen, 2 = Lachen. */
    fun heroMouth(costume: Costume, pose: HeroPose, frame: Int, mouth: Int): Placed? {
        val key = frameKey(pose, frame)
        val pos = mouthAt[key] ?: return null
        return Placed(get("hero_${costume.key}_${key}" + if (mouth >= 2) "_laugh" else "_grin"), pos)
    }

    /** Ein Ausrüstungsteil zum selben Bild, oder null, wenn es in diesem Bild ganz verdeckt ist. */
    fun gear(g: Gear, pose: HeroPose, frame: Int): Placed? {
        val name = "acc_${g.key}_${frameKey(pose, frame)}"
        val pos = at[name] ?: return null
        return Placed(get(name), pos)
    }

    /** Riesen-Boss [id] mit hochgerissenen (0) oder gesenkten (1) Ärmchen. */
    fun giant(id: Int, frame: Int): ImageBitmap = get("giant_${id}_f${frame and 1}")

    /** Weihnachtsschlitten (vier Bilder, aus tools/render_sleigh.js). */
    fun sleigh(frame: Int): ImageBitmap = get("sleigh_f${frame and 3}")

    /** Lädt alle Bilder eines Kostüms (und der getragenen Ausrüstung) vor und gibt die Bilder anderer Kostüme frei (bis auf ihr Vorschaubild). */
    fun preload(costume: Costume, gear: List<Gear> = emptyList()) {
        val hat = gear.any { it.slot == GearSlot.HAT }
        run {
            cache.keys.removeAll { k ->
                (k.startsWith("hero_") && !k.startsWith("hero_${costume.key}_") && !k.startsWith("hero_${bodyKey(costume, hat)}_") && !k.endsWith("_flex_0")) ||
                    (k.startsWith("acc_") && gear.none { g -> k.startsWith("acc_${g.key}_") } && !k.endsWith("_flex_0"))
            }
        }
        for (p in HeroPose.entries) for (i in 0 until p.frames) {
            if (p == HeroPose.FALLRUECK && costume != Costume.FUSSBALL) continue
            if (p == HeroPose.NETZ && costume != Costume.SPINNE) continue
            if (p == HeroPose.HEUL && costume != Costume.WERWOLF) continue
            if (p == HeroPose.HORN && costume != Costume.NASHORN) continue
            hero(costume, p, i, hat); cape(p, i); heroMouth(costume, p, i, 1); heroMouth(costume, p, i, 2)
            for (g in gear) gear(g, p, i)
        }
        for (k in GermKind.entries) for (c in palette.indices) for (f in 0..3) get(germName(k, c, f, Pattern.PLAIN))
    }

    /**
     * Lädt nur die Posen eines Signature-Moves vor (Körper, Umhang, Mund), damit beim Start des Moves
     * nichts mitten im Zeichnen entpackt werden muss (das gab im Tablet-Test 22.12.2026 Ruckler bis 330 ms).
     */
    fun warmMove(costume: Costume, poses: Collection<HeroPose>) {
        for (p in poses) for (i in 0 until p.frames) {
            hero(costume, p, i); cape(p, i); heroMouth(costume, p, i, 1); heroMouth(costume, p, i, 2)
        }
    }

    /** Gibt die Bilder eines Move-Kostüms wieder frei (bis auf sein Vorschaubild), wenn es nicht mehr gebraucht wird. */
    fun dropCostume(costume: Costume) {
        cache.keys.removeAll { k -> k.startsWith("hero_${costume.key}_") && !k.endsWith("_flex_0") }
    }

    /** Boss- und Schlittenbilder vorab entpacken, statt beim ersten Auftritt mitten in der Runde. */
    fun warmExtras(giantId: Int?, sleigh: Boolean) {
        if (giantId != null) { giant(giantId, 0); giant(giantId, 1) }
        if (sleigh) for (f in 0..3) sleigh(f)
    }

    /** Gemusterte Monster werden erst geladen, wenn das Album sie zeigt; sie haben nur ein Bild. */
    fun germ(kind: GermKind, color: Color, frame: Int, pattern: Pattern = Pattern.PLAIN): ImageBitmap =
        get(germName(kind, colorIndex(color), if (pattern == Pattern.PLAIN) frame and 3 else 0, pattern))

    private fun germName(kind: GermKind, c: Int, f: Int, p: Pattern) =
        "germ_${kind.name.lowercase()}" + (if (p == Pattern.PLAIN) "" else "_${p.name.lowercase()}") + "_c${c}_f$f"

    /** Passende Palettenfarbe; unbekannte Farben bekommen die ähnlichste. */
    private fun colorIndex(c: Color): Int = palette.indices.minBy {
        val p = palette[it]
        (p.red - c.red).let { d -> d * d } + (p.green - c.green).let { d -> d * d } + (p.blue - c.blue).let { d -> d * d }
    }

    @SuppressLint("DiscouragedApi")
    private fun get(name: String): ImageBitmap {
        cache[name]?.let { return it }
        val img = decode(name)
            // Fehlt ein Bild (z. B. bei einem neuen Kostüm vergessen), lieber das Gold-Bild bzw. nichts zeigen als abstürzen
            ?: Regex("^hero_[a-z]+_").takeIf { it.containsMatchIn(name) }?.let { decode(name.replaceFirst(it, "hero_gold_")) }
            ?: Empty.also { android.util.Log.w("Sprites", "Bild fehlt: $name") }
        return cache.putIfAbsent(name, img) ?: img
    }

    @SuppressLint("DiscouragedApi")
    private fun decode(name: String): ImageBitmap? {
        val id = res.getIdentifier(name, "drawable", pkg)
        if (id == 0) return null
        return runCatching { BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false })?.asImageBitmap() }.getOrNull()
    }

    private val Empty: ImageBitmap by lazy { ImageBitmap(1, 1) }

    /**
     * Nur die Bilder, die der Startbildschirm sofort braucht (Winken, Muskeln zeigen), für ein Kostüm.
     * Läuft im Hintergrund, während das Profilbild sich dreht; den Rest lädt danach [preload].
     */
    fun preloadStart(costume: Costume, gear: List<Gear> = emptyList()) {
        val hat = gear.any { it.slot == GearSlot.HAT }
        for (p in listOf(HeroPose.WAVE, HeroPose.FLEX)) for (i in 0 until p.frames) {
            hero(costume, p, i, hat); cape(p, i); heroMouth(costume, p, i, 1); heroMouth(costume, p, i, 2)
            for (g in gear) gear(g, p, i)
        }
    }
}
