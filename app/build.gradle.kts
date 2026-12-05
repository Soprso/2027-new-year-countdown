import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ---------------------------------------------------------------------------
// Release signing is read from keystore.properties (never committed) or from
// environment variables. Nothing is hardcoded.
// ---------------------------------------------------------------------------
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
fun signingValue(key: String, env: String): String? =
    keystoreProperties.getProperty(key) ?: System.getenv(env)

val releaseStoreFile = signingValue("storeFile", "NEWYEAR_KEYSTORE_PATH")
val releaseStorePassword = signingValue("storePassword", "NEWYEAR_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "NEWYEAR_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "NEWYEAR_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
).all { !it.isNullOrBlank() }

// ---------------------------------------------------------------------------
// AdMob configuration. Production identifiers are configurable through Gradle
// properties or environment variables. Debug always uses Google's test IDs.
//   NEWYEAR_ADMOB_APP_ID, NEWYEAR_REWARDED_AD_UNIT_ID
// ---------------------------------------------------------------------------
val admobAppId = providers.gradleProperty("NEWYEAR_ADMOB_APP_ID")
    .orElse(providers.environmentVariable("NEWYEAR_ADMOB_APP_ID"))
    .getOrElse("ca-app-pub-3016810609761058~7122874053")
val productionRewardedAdUnitId = providers.gradleProperty("NEWYEAR_REWARDED_AD_UNIT_ID")
    .orElse(providers.environmentVariable("NEWYEAR_REWARDED_AD_UNIT_ID"))
    .getOrElse("ca-app-pub-3016810609761058/6148830048")
val debugAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val debugRewardedAdUnitId = "ca-app-pub-3940256099942544/5224354917"

android {
    namespace = "com.shadowstudiolabs.newyear2027"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.shadowstudiolabs.newyear2027"
        minSdk = 29
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"$productionRewardedAdUnitId\"")
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"https://shadow-studio-labs.netlify.app/privacy/new-year-countdown\"")
        buildConfigField("String", "SUPPORT_EMAIL", "\"support@shadowstudiolabs.com\"")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["admobAppId"] = debugAdmobAppId
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"$debugRewardedAdUnitId\"")
            isMinifyEnabled = false
            isShrinkResources = false
        }
        release {
            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"$productionRewardedAdUnitId\"")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // Assets are already compressed; skip re-compression so decoding is fast.
        noCompress += listOf("webp", "mp3", "ttf", "mp4")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    // Explicitly resolve Fragment to a current stable version: Google Play
    // services (play-services-basement) still requests the ancient 1.1.0.
    implementation(libs.androidx.fragment)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
