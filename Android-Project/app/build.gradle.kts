import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

val appVersionCode = 13
val appVersionName = "1.3.0"

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}
val releaseStoreFilePath = keystoreProperties.getProperty("storeFile") ?: System.getenv("SIGNING_STORE_FILE")
val releaseStorePassword = keystoreProperties.getProperty("storePassword") ?: System.getenv("SIGNING_STORE_PASSWORD")
val releaseKeyAlias = keystoreProperties.getProperty("keyAlias") ?: System.getenv("SIGNING_KEY_ALIAS")
val releaseKeyPassword = keystoreProperties.getProperty("keyPassword") ?: System.getenv("SIGNING_KEY_PASSWORD")
val hasReleaseSigning = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    file(releaseStoreFilePath).exists()

val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties().apply {
    if (localPropertiesFile.exists()) {
        FileInputStream(localPropertiesFile).use { load(it) }
    }
}
val aniListClientId = localProperties.getProperty("ANILIST_CLIENT_ID")
    ?: System.getenv("ANILIST_CLIENT_ID")
    ?: ""

android {
    namespace = "com.sumanonline.sumanmovies"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sumanonline.sumanmovies"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "TMDB_API_KEY", "\"\"")
        buildConfigField("String", "TMDB_BASE_URL", "\"https://proxy.tmdb.sumanonline.com/\"")
        buildConfigField("String", "BACKEND_BASE_URL", "\"https://api.sumanmovies.sumanonline.com\"")
        buildConfigField("String", "ANILIST_CLIENT_ID", "\"$aniListClientId\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.dash)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.ui)
    implementation(libs.media3.session)
    implementation(libs.media3.datasource)
    implementation(libs.media3.datasource.okhttp)
    implementation(libs.media3.database)
    implementation(libs.media3.ffmpeg.decoder)
    implementation(libs.androidx.mediarouter)
    implementation(libs.play.services.cast.framework)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.mockito:mockito-core:5.14.2")

    implementation(libs.coil.compose)
    implementation(libs.okhttp)
    implementation("org.jsoup:jsoup:1.18.3")
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.code.scanner)

    debugImplementation(libs.androidx.ui.tooling)
}

tasks.register<Copy>("copyReleaseApk") {
    dependsOn("assembleRelease")
    val signedApk = "${layout.buildDirectory.get()}/outputs/apk/release/app-release.apk"
    val unsignedApk = "${layout.buildDirectory.get()}/outputs/apk/release/app-release-unsigned.apk"
    from(if (hasReleaseSigning) signedApk else unsignedApk)
    into(file("${rootDir}/../apk"))
    rename {
        if (hasReleaseSigning) "SumanMovies-v${appVersionName}-release.apk"
        else "SumanMovies-v${appVersionName}-release-unsigned.apk"
    }
}

tasks.register<Copy>("copyDebugApk") {
    dependsOn("assembleDebug")
    from("${layout.buildDirectory.get()}/outputs/apk/debug/app-debug.apk")
    into(file("${rootDir}/../apk"))
    rename { "SumanMovies-v${appVersionName}-debug.apk" }
}

tasks.register("copyAllApks") {
    dependsOn("copyReleaseApk", "copyDebugApk")
}




























