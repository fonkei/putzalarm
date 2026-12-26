import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "de.putzalarm.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.putzalarm.app"
        minSdk = 26
        targetSdk = 35
        // Auf dem PC bleibt es 1. Der GitHub-Build setzt die Laufnummer ein, damit jede neue
        // Version über die alte installiert werden kann.
        versionCode = System.getenv("PUTZALARM_VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = "0.1.0"
    }

    // Fester Schlüssel nur für den GitHub-Build (Releases fürs zweite Tablet). Ohne die
    // Umgebungsvariable (z. B. auf dem PC mit "Putzalarm aufs Tablet.bat") bleibt alles beim
    // normalen Debug-Schlüssel, sonst gingen die Daten auf dem ersten Tablet verloren.
    val releaseKeystore = System.getenv("PUTZALARM_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    if (releaseKeystore != null) {
        signingConfigs {
            create("putzalarm") {
                storeFile = releaseKeystore
                storePassword = System.getenv("PUTZALARM_KEYSTORE_PASSWORD") ?: "putzalarm"
                keyAlias = "putzalarm"
                keyPassword = System.getenv("PUTZALARM_KEYSTORE_PASSWORD") ?: "putzalarm"
            }
        }
    }

    buildTypes {
        if (releaseKeystore != null) {
            debug {
                signingConfig = signingConfigs.getByName("putzalarm")
            }
        }
        release {
            // Die "fertige" Bauart läuft auf dem Tablet deutlich schneller als die Testversion (debug).
            // Signiert wird mit GENAU demselben Schlüssel wie bisher: auf dem PC der Debug-Schlüssel, auf GitHub der feste
            // Schlüssel. So installiert sie sich über die alte Version, und alle Daten der Kinder bleiben.
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "putzalarm" else "debug")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    // Zwei Versionen (26.12.2026, Konnis Wunsch): Standard ist die Familienversion für die eigenen Tablets und die
    // GitHub-Releases, mit allen Kostümen (auch Darth, Spinnen-Held, Fledermaus-Held, grüner Riese, Monster-Trainer).
    // Die Playstore-Version baut man mit -Pplaystore (z. B. ./gradlew bundleRelease -Pplaystore): ohne diese Marken-Figuren,
    // ihre Bilder, Sprüche und Attacken. Was nur in eine Version gehört, liegt in src/family bzw. src/store.
    // Paketname, Schlüssel und Speicherformat sind in beiden gleich, die Familienversion bleibt also updatefähig.
    val edition = if (project.hasProperty("playstore")) "store" else "family"
    sourceSets.getByName("main") {
        java.srcDir("src/$edition/java")
        res.srcDir("src/$edition/res")
        assets.srcDir("src/$edition/assets")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        // Das Handmodell muss unkomprimiert in der APK liegen
        noCompress += "task"
    }
    lint {
        // Lint soll das Bauen nicht aufhalten (die App wird auf GitHub und auf dem PC gebaut)
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.04.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    // Spielt die mitgelieferten Startprofile von Compose ein: Bildschirme laufen schon beim ersten Mal flüssiger
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    val camerax = "1.4.2"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    // Gesichtserkennung läuft komplett auf dem Gerät (gebündeltes Modell, kein Netz nötig).
    implementation("com.google.mlkit:face-detection:16.1.7")

    // Handerkennung für die elektrische Zahnbürste (Hand am Mund), läuft komplett auf dem Gerät.
    // Das Modell liegt in assets/hand_landmarker.task (von storage.googleapis.com/mediapipe-models).
    // Version 0.10.26.1 mit Absicht: Ab 0.10.28 ist die native Bibliothek für Android 9+ gebaut (braucht aligned_alloc
    // aus Android 9) und lädt auf dem Huawei mit Android 8 nicht. Erst wieder anheben, wenn kein Tablet mehr Android 8 hat.
    implementation("com.google.mediapipe:tasks-vision:0.10.26.1")

    // QR-Code zum Koppeln zweier Tablets (Elternbereich: Teilen), läuft komplett auf dem Gerät.
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")
}
