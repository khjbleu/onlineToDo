plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.onlinetodo.core.network"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        // 에뮬레이터: 10.0.2.2 = host localhost, 실제 기기: Wi-Fi IP 사용
        buildConfigField("String", "BASE_URL", "\"http://192.168.0.7:8080/\"")
        buildConfigField("String", "BASE_URL_DEVICE", "\"http://192.168.0.7:8080/\"")
        // Web Client ID (client_type: 3) — serverClientId에 반드시 Web Client ID 사용
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"700277131661-o0evs493vutomp7iejts0kskf5bq50hm.apps.googleusercontent.com\"")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))

    api(libs.retrofit)
    api(libs.okhttp.logging)
    api(libs.kotlinx.serialization.json)
    api(libs.retrofit.kotlinx.serialization)
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.kotlinx.coroutines.android)
}
