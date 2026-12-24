plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.baselineprofile")
}

val dotenvFile = rootProject.file(".env")
val dotenv: Map<String, String> = if (dotenvFile.exists()) {
    dotenvFile.readLines().mapNotNull { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            null
        } else {
            trimmed.substringBefore('=').trim() to trimmed.substringAfter('=', "").trim()
        }
    }.toMap()
} else {
    emptyMap()
}

fun secret(name: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: dotenv[name].orEmpty()

android {
    namespace = "com.familyboard.tv"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.familyboard.tv"
        minSdk = 28
        targetSdk = 34
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
        resourceConfigurations += listOf("es", "en")
        versionCode = 3
        versionName = "1.2.0"

        buildConfigField("String", "PERSONAL_NOTION_TOKEN", "\"${secret("PERSONAL_NOTION")}\"")
        buildConfigField("String", "TMDB_API_KEY", "\"${secret("TMDB_API_KEY")}\"")
        buildConfigField("String", "WATCHMODE_API_KEY", "\"${secret("WATCHMODE_API_KEY")}\"")
    }

    signingConfigs {
        create("local") {
            storeFile = file(System.getProperty("user.home") + "/.android/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("local")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Jetpack Compose for Android TV
    implementation("androidx.tv:tv-foundation:1.0.0-alpha11")
    implementation("androidx.tv:tv-material:1.0.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Coil for Compose (Image/Wallpaper loading)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Coroutines & OkHttp (for Notion API & Open-Meteo Weather)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.json:json:20240303")

    // Room: local source of truth, Notion is a sync adapter
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")

    baselineProfile(project(":baselineprofile"))
}

baselineProfile {
    mergeIntoMain = true
}

tasks.named("preBuild") {
    doFirst {
        if (secret("PERSONAL_NOTION").isBlank()) {
            throw GradleException(
                "PERSONAL_NOTION is not set. Add it to .env or export your Notion integration " +
                    "token before building, e.g. PERSONAL_NOTION=ntn_xxx (see README)."
            )
        }
        if (secret("TMDB_API_KEY").isBlank()) {
            throw GradleException(
                "TMDB_API_KEY is not set. Add it to .env or create a free key at " +
                    "themoviedb.org/settings/api and export it before building (see README)."
            )
        }
    }
}
