plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// İmza: CI'da AYNA_KEYSTORE_DOSYA ve AYNA_KEYSTORE_PAROLA verilirse kalıcı anahtar kullanılır.
// Verilmezse repodaki geliştirme anahtarı kullanılır (docs/KARARLAR.md, K-13).
val kaliciKeystore = System.getenv("AYNA_KEYSTORE_DOSYA")?.takeIf { it.isNotBlank() && file(it).exists() }

android {
    namespace = "io.github.iwillcodesomething.ayna"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.iwillcodesomething.ayna"
        minSdk = 29
        targetSdk = 35
        versionCode = (System.getenv("AYNA_SURUM_KODU") ?: "1").toInt()
        versionName = System.getenv("AYNA_SURUM_ADI") ?: "0.0.1-yerel"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("ayna") {
            if (kaliciKeystore != null) {
                storeFile = file(kaliciKeystore)
                storePassword = System.getenv("AYNA_KEYSTORE_PAROLA")
                keyAlias = System.getenv("AYNA_KEYSTORE_TAKMA_AD") ?: "ayna"
                keyPassword = System.getenv("AYNA_KEYSTORE_PAROLA")
            } else {
                storeFile = file("imza/gelistirme.p12")
                storePassword = "ayna-gelistirme"
                keyAlias = "ayna-gelistirme"
                keyPassword = "ayna-gelistirme"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("ayna")
            // S25+ arm64-v8a; başka mimari APK'yı büyütür.
            ndk { abiFilters += listOf("arm64-v8a") }
        }
        debug {
            signingConfig = signingConfigs.getByName("ayna")
            // x86_64 yalnızca CI emülatör testi için.
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // Model dosyası sıkıştırılmadan paketlenir ki doğrudan belleğe eşlenebilsin.
        noCompress += "tflite"
    }
    packaging {
        resources.excludes += listOf("META-INF/{AL2.0,LGPL2.1}", "META-INF/*.kotlin_module")
    }
    lint {
        // INTERNET izninin yokluğu ayrıca CI'da APK üzerinden denetlenir.
        abortOnError = false
    }
}

dependencies {
    implementation(project(":core"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Şifreli SQLite (BSD tarzı lisans). Ağ erişimi yok.
    implementation("net.zetetic:sqlcipher-android:4.6.1@aar")
    implementation("androidx.sqlite:sqlite:2.4.0")

    // Galeri hafızası (M4): cihaz içi görüntü sınıflandırma (Apache-2.0). Ağ erişimi yok; model APK'nın içinde.
    implementation("org.tensorflow:tensorflow-lite:2.16.1")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test:core-ktx:1.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
