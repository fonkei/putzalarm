# Eigener Code der App bleibt unverändert (nur die Bibliotheken werden verkleinert und beschleunigt).
# So kann nichts kaputtgehen, was per Name gesucht wird (Bilder, JSON-Felder, Aufrufe aus Bürstis 3D-Szene).
-keep class de.putzalarm.app.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface,*Annotation*,Signature,InnerClasses,EnclosingMethod
