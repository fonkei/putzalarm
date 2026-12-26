# Eigener Code der App bleibt unverändert (nur die Bibliotheken werden verkleinert und beschleunigt).
# So kann nichts kaputtgehen, was per Name gesucht wird (Bilder, JSON-Felder, Aufrufe aus Bürstis 3D-Szene).
-keep class de.putzalarm.app.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Handerkennung (MediaPipe, elektrische Zahnbürste): wird aus nativem Code per Name aufgerufen
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.protobuf.**
-dontwarn javax.annotation.**
-dontwarn com.google.auto.value.**
