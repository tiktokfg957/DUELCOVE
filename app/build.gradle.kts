import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Параметры постоянной release-подписи. Секреты не хранятся в репозитории:
// в CI они приходят из GitHub Actions Secrets как переменные окружения,
// локально — из файла signing/keystore.properties (в .gitignore).
val signingPropertiesFile = file(
    System.getenv("DUELCOVE_SIGNING_PROPERTIES") ?: "signing/keystore.properties"
)
val signingProperties = Properties().apply {
    if (signingPropertiesFile.exists()) {
        signingPropertiesFile.inputStream().use { load(it) }
    }
}

// Параметры онлайн-бэкенда Supabase (необязательные). Если не заданы, приложение
// работает в локальном режиме и честно показывает это в интерфейсе.
val onlinePropertiesFile = file(
    System.getenv("DUELCOVE_ONLINE_PROPERTIES") ?: "online.properties"
)
val onlineProperties = Properties().apply {
    if (onlinePropertiesFile.exists()) {
        onlinePropertiesFile.inputStream().use { load(it) }
    }
}

fun configSetting(propertyName: String, envName: String): String? {
    val fromEnv = System.getenv(envName)?.trim()
    if (!fromEnv.isNullOrEmpty()) return fromEnv
    return onlineProperties.getProperty(propertyName)?.trim()?.takeIf { it.isNotEmpty() }
}

fun signingSetting(propertyName: String, envName: String): String? {
    val fromEnv = System.getenv(envName)?.trim()
    if (!fromEnv.isNullOrEmpty()) return fromEnv
    return signingProperties.getProperty(propertyName)?.trim()?.takeIf { it.isNotEmpty() }
}

val releaseStoreFilePath = signingSetting("storeFile", "DUELCOVE_KEYSTORE_FILE")
val releaseStoreFile = releaseStoreFilePath?.let { path ->
    val raw = File(path)
    if (raw.isAbsolute) raw else signingPropertiesFile.parentFile.resolve(path)
}
val releaseStorePassword = signingSetting("storePassword", "DUELCOVE_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingSetting("keyAlias", "DUELCOVE_KEY_ALIAS")
val releaseKeyPassword = signingSetting("keyPassword", "DUELCOVE_KEY_PASSWORD")
val hasReleaseSigning = releaseStoreFile?.isFile == true &&
    !releaseStorePassword.isNullOrEmpty() &&
    !releaseKeyAlias.isNullOrEmpty() &&
    !releaseKeyPassword.isNullOrEmpty()

gradle.taskGraph.whenReady {
    val buildsRelease = allTasks.any {
        it.project == project && (it.name == "assembleRelease" || it.name == "bundleRelease")
    }
    if (buildsRelease && !hasReleaseSigning) {
        throw GradleException(
            "Release signing is not configured. Set DUELCOVE_KEYSTORE_FILE, " +
                "DUELCOVE_KEYSTORE_PASSWORD, DUELCOVE_KEY_ALIAS and DUELCOVE_KEY_PASSWORD " +
                "(or provide signing/keystore.properties)."
        )
    }
}

val supabaseUrl = configSetting("supabaseUrl", "DUELCOVE_SUPABASE_URL").orEmpty()
val supabaseAnonKey = configSetting("supabaseAnonKey", "DUELCOVE_SUPABASE_ANON_KEY").orEmpty()

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.duelcove.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.duelcove.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "0.5.1"
        buildConfigField("String", "SUPABASE_URL", buildConfigString(supabaseUrl))
        buildConfigField("String", "SUPABASE_ANON_KEY", buildConfigString(supabaseAnonKey))
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            // Постоянная подпись: параметры берутся из GitHub Actions Secrets
            // (переменные окружения) или из локального signing/keystore.properties.
            isMinifyEnabled = false
            signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else null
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.navigation:navigation-compose:2.8.4")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // HTTP-клиент для онлайн-синхронизации через Supabase (Auth, PostgREST, Storage).
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
