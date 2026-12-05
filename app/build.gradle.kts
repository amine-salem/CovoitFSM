plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

android {
    // Package used for the generated R class and BuildConfig.
    namespace = "tn.fsm.covoitfsm"

    // The SDK we COMPILE against: newest APIs the code may reference.
    // 37 is the only platform installed and is AGP 9.5's documented maximum.
    compileSdk = 37

    defaultConfig {
        // The app's identity on a device and in the Play Store. Unlike
        // `namespace`, changing this later means a different app entirely.
        applicationId = "tn.fsm.covoitfsm"

        // Oldest Android we support (spec: Android 8.0).
        minSdk = 26

        // The behaviour level we have actually tested against (spec: API 36).
        targetSdk = 36

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.recyclerview)

    // platform(...) applique le BOM : il ne telecharge rien, il impose les
    // versions des bibliotheques Firebase declarees juste en dessous.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
