import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val versionProps = Properties().apply {
    val versionFile = rootProject.file("version.properties")
    if (versionFile.isFile) {
        FileInputStream(versionFile).use { load(it) }
    }
}

val resolvedVersionName = (project.findProperty("appVersionName") as? String)
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?: versionProps.getProperty("VERSION_NAME", "1.0.0").trim()

val cliVersionCodeProp = (project.findProperty("appVersionCode") as? String)?.trim()
val resolvedVersionCode = if (!cliVersionCodeProp.isNullOrEmpty()) {
    cliVersionCodeProp.toIntOrNull()
        ?: error("Invalid -PappVersionCode value '$cliVersionCodeProp': must be a positive integer.")
} else {
    val rawCode = versionProps.getProperty("VERSION_CODE", "1").trim()
    rawCode.toIntOrNull()
        ?: error("Invalid VERSION_CODE '$rawCode' in version.properties: must be a positive integer.")
}
require(resolvedVersionCode > 0) {
    "versionCode must be a positive integer, got $resolvedVersionCode."
}

val keystoreProps = Properties().apply {
    val keystoreFile = rootProject.file("keystore.properties")
    if (keystoreFile.isFile) {
        FileInputStream(keystoreFile).use { load(it) }
    }
}

fun resolveSigningValue(envKey: String, propKey: String): String? =
    System.getenv(envKey)?.trim()?.takeIf { it.isNotEmpty() }
        ?: keystoreProps.getProperty(propKey)?.trim()?.takeIf { it.isNotEmpty() }

val releaseStoreFilePath = resolveSigningValue("RELEASE_STORE_FILE", "storeFile")
val releaseStorePassword = resolveSigningValue("RELEASE_STORE_PASSWORD", "storePassword")
val releaseKeyAlias = resolveSigningValue("RELEASE_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = resolveSigningValue("RELEASE_KEY_PASSWORD", "keyPassword")

val releaseStoreFile = releaseStoreFilePath
    ?.let { path ->
        val candidate = file(path)
        if (candidate.isFile) candidate else rootProject.file(path)
    }
    ?.takeIf { it.isFile }

val anySigningInputProvided = listOf(
    releaseStoreFilePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).any { !it.isNullOrEmpty() }

val hasReleaseSigning = releaseStoreFile != null &&
    !releaseStorePassword.isNullOrEmpty() &&
    !releaseKeyAlias.isNullOrEmpty() &&
    !releaseKeyPassword.isNullOrEmpty()

if (anySigningInputProvided && !hasReleaseSigning) {
    logger.warn(
        "AOTurbo: Partial release signing configuration detected or keystore file not found; " +
            "release build will be UNSIGNED."
    )
}

android {
    namespace = "com.aoturbo.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aoturbo.app"
        minSdk = 30
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    // Optional per-ABI split APKs for direct distribution:
    //   ./gradlew assembleRelease -PsplitApks=true
    // Standard Play Store AAB (./gradlew bundleRelease) automatically splits per ABI.
    if (project.findProperty("splitApks") == "true") {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a", "armeabi-v7a", "x86_64")
                isUniversalApk = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
        explainIssues = true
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)

    // Direct local Android 11+ Wireless Debugging (TLSv1.3 + SPAKE2 + mDNS)
    implementation(libs.libadb.android)
    implementation(libs.conscrypt.android)
    implementation(libs.bouncycastle.bcpkix)

    testImplementation(libs.junit)
}
