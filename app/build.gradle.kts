plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Sürüm numarası: GitHub Actions'ta her çalıştırmada otomatik artar (1.0.<run_number>).
// Yerelde derlenirse 1.0.1 olur.
val runNo = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toIntOrNull() ?: 1
val repo = System.getenv("GITHUB_REPOSITORY") ?: ""

android {
    namespace = "com.pclauncher"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.pclauncher"; minSdk = 26; targetSdk = 34
        versionCode = runNo
        versionName = "1.0.$runNo"
        // Güncelleme kaynağı APK'ya gömülür: APK'yı kime gönderirsen aynı depodan güncellenir.
        buildConfigField("String", "REPO", "\"$repo\"")
    }
    // Aynı imza = güncellemenin telefonda sorunsuz üstüne kurulması.
    signingConfigs {
        create("main") {
            storeFile = rootProject.file("keystore/pclauncher.p12")
            storePassword = "pclauncher"; keyAlias = "pc"; keyPassword = "pclauncher"; storeType = "pkcs12"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("main") }
        getByName("release") { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("main") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
}
