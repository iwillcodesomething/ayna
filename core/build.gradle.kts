plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// Sahte Instagram dışa aktarımı üretir. Gerçek veri yerine yalnızca bu kullanılır.
// Örnek: ./gradlew :core:sahteVeriUret -Pcikti=build/sahte -Ptohum=7
tasks.register<JavaExec>("sahteVeriUret") {
    group = "ayna"
    description = "Sahte Instagram dışa aktarımı ve beklenen.json üretir"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("ayna.cekirdek.uretec.SahteVeriUretKt")
    val cikti = (project.findProperty("cikti") as String?) ?: layout.buildDirectory.dir("sahte").get().asFile.path
    val tohum = (project.findProperty("tohum") as String?) ?: "42"
    args("--cikti", cikti, "--tohum", tohum)
}
