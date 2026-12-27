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
# MediaPipe loggt mit Flogger, das seinen Aufrufer per Klassenname auf dem Stack sucht. Verkleinert R8 Flogger, schlägt
# das beim Start fehl ("no caller found on the stack"), und die Handerkennung fällt im Release-Build aus (26.12.2026).
-keep class com.google.common.flogger.** { *; }
-dontwarn com.google.common.flogger.**
-dontwarn com.google.mediapipe.**
-dontwarn com.google.protobuf.**
-dontwarn javax.annotation.**
-dontwarn com.google.auto.value.**

