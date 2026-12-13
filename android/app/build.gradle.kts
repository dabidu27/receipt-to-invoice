plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.receipt_to_invoice"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.receipt_to_invoice"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    // bundled Latin-script text recognizer, works offline
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation(project(":parser"))
     //Retrofit - turns interface into HTTP calls; it brings OkHttp with it
    implementation ("com.squareup.retrofit2:retrofit:2.11.0")
    //JSON Converter - turns JSON into Java classes with Gson; it brings Gson with it
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    //Optional: logs requests and responses in Logcat while developing
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("com.github.chrisbanes:PhotoView:2.3.0")
}