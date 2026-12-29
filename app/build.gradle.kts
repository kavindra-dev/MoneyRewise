import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.developer.yunay.moneyrewise"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.developer.yunay.moneyrewise"
        minSdk = 33
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // PHP API address: the live Hostinger API by default. For a local XAMPP server,
        // override in local.properties, e.g.
        //   api.baseUrl=http://10.0.2.2/moneyrewise/api/   (emulator → your PC)
        //   api.baseUrl=http://192.168.1.10/moneyrewise/api/   (phone on the same Wi-Fi)
        val localProps = Properties().apply {
            rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
        }
        val apiBaseUrl = localProps.getProperty("api.baseUrl") ?: "https://moneyrewise.yunayinnovation.com/api/"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    // Keep only the app's own 11 languages; libraries ship ~80 more that the app never shows.
    androidResources {
        localeFilters += listOf("en", "hi", "es", "zh-rCN", "fil", "vi", "ar", "fr", "ko", "ru", "pt")
    }

    buildTypes {
        release {
            // R8: removes unused code and resources and shortens names (about 28 MB -> a few MB).
            isMinifyEnabled = true
            isShrinkResources = true
            // Signed with the debug key so the APK installs for testing. Use a real upload key for Play.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// A USB phone reaches the PC's XAMPP through "adb reverse" when api.baseUrl points at 127.0.0.1.
// That forward is lost whenever the cable is unplugged, so redo it after every debug install.
val adbReverse by tasks.registering(Exec::class) {
    description = "Forwards the phone's port 80 to this PC so the app reaches the local API."
    executable = android.adbExecutable.absolutePath
    args("reverse", "tcp:80", "tcp:80")
    isIgnoreExitValue = true // no device connected: just skip
}
tasks.matching { it.name == "installDebug" }.configureEach { finalizedBy(adbReverse) }
