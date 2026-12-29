import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val androidKeystoreBase64 = System.getenv("ANDROID_KEYSTORE_BASE64")
val androidKeystorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val androidKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val androidKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")

val releaseSigningVariables = mapOf(
    "ANDROID_KEYSTORE_BASE64" to androidKeystoreBase64,
    "ANDROID_KEYSTORE_PASSWORD" to androidKeystorePassword,
    "ANDROID_KEY_ALIAS" to androidKeyAlias,
    "ANDROID_KEY_PASSWORD" to androidKeyPassword
)
val hasReleaseSigningConfig = releaseSigningVariables.values.all { !it.isNullOrBlank() }
val releaseKeystoreFile = layout.buildDirectory.file("release-keystore/release.keystore")

android {
    namespace = "com.aigymcoach.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.aigymcoach.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"

        buildConfigField("String", "GITHUB_REPO", "\"Rrepl-ch/ai-gym-coach\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    if (hasReleaseSigningConfig) {
        signingConfigs {
            create("release") {
                storeFile = releaseKeystoreFile.get().asFile
                storePassword = androidKeystorePassword.orEmpty()
                keyAlias = androidKeyAlias.orEmpty()
                keyPassword = androidKeyPassword.orEmpty()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

val decodeReleaseKeystore = tasks.register("decodeReleaseKeystore") {
    doFirst {
        val missingVariables = releaseSigningVariables
            .filter { (_, value) -> value.isNullOrBlank() }
            .keys
        if (missingVariables.isNotEmpty()) {
            throw GradleException(
                "Release build requires the following environment variables: " +
                    missingVariables.joinToString(", ") +
                    ". Set them in your environment or GitHub Actions secrets. " +
                    "Debug builds do not require signing keys."
            )
        }

        val decodedKeystore = try {
            Base64.getMimeDecoder().decode(androidKeystoreBase64.orEmpty())
        } catch (e: IllegalArgumentException) {
            throw GradleException(
                "ANDROID_KEYSTORE_BASE64 is not valid Base64: ${e.message}",
                e
            )
        }

        val outputFile = releaseKeystoreFile.get().asFile
        outputFile.parentFile.mkdirs()
        outputFile.writeBytes(decodedKeystore)
    }
}

tasks.configureEach {
    if (name == "assembleRelease" || name == "packageRelease" || name == "packageReleaseBundle" || name == "signReleaseBundle" || name == "bundleRelease") {
        dependsOn(decodeReleaseKeystore)
    }
}

ksp {
    arg("room.generateKotlin", "true")
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.exifinterface)

    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    testImplementation(libs.junit)
}
