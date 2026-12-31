plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.an.notes.core.data"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // api: các module feature dùng trực tiếp Sanitizer/AppJson nên cần thấy chúng.
    api(project(":core:common"))

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.fragment:fragment-ktx:1.8.2")
    // 1.1.0 là bản ổn định mới nhất của androidx.biometric (1.2.0 chỉ có alpha).
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // api (không phải implementation): NotesDatabase là supertype RoomDatabase
    // và nằm trong API công khai của module này, nên :app cần thấy nó khi biên dịch.
    api("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    testImplementation("junit:junit:4.13.2")
    // Robolectric: chạy test Room/Resources trên JVM, không cần thiết bị.
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.work:work-testing:2.9.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
}

// Xuất schema Room ra file để review thay đổi schema trong code review và
// làm nền cho migration test sau này (file schemas/ cần được commit).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}
