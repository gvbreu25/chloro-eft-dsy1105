import java.util.Properties
plugins {
    jacoco
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
android {
    namespace = "cl.duoc.mascotas"
    compileSdk = 35
    defaultConfig {
        applicationId = "cl.duoc.chloro.eft"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    val keys = rootProject.file("signing.properties")
    if (keys.exists()) {
        val props = Properties().apply { keys.inputStream().use { load(it) } }
        signingConfigs.create("academic") {
            storeFile = rootProject.file(props.getProperty("storeFile"))
            storePassword = props.getProperty("password")
            keyAlias = "chloro"
            keyPassword = storePassword
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("academic")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildTypes.getByName("debug").applicationIdSuffix = ".debug"
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.9")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.room:room-runtime:2.7.1")
    implementation("androidx.room:room-ktx:2.7.1")
    implementation("androidx.datastore:datastore-preferences:1.1.4")
    ksp("androidx.room:room-compiler:2.7.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
}

jacoco { toolVersion = "0.8.12" }
tasks.register<JacocoReport>("coverage") {
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(fileTree("build/tmp/kotlin-classes/debug/cl/duoc/mascotas") {
        include("data/**", "model/**", "viewmodel/**", "repository/**")
        exclude("**/Pet*", "**/*_Impl*")
    })
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(files("build/outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"))
    reports { xml.required.set(true); html.required.set(true) }
}
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}


