plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.room")
}
val buildNumber = providers.gradleProperty("fitGoblinBuildNumber").map(String::toInt).orElse(6)
val updateKey = providers.environmentVariable("FITGOBLIN_UPDATE_KEYSTORE")

android {
    namespace = "com.fitgoblin"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "com.fitgoblin"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber.get()
        versionName = "1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    updateKey.orNull?.let { path ->
        signingConfigs.getByName("debug").storeFile = file(path)
    }
    buildFeatures { compose = true }
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
room { schemaDirectory("$projectDir/schemas") }
dependencies {
    if (providers.gradleProperty("goblinEnginePilot").orNull == "true") {
        implementation("com.goblinengine:goblinengine-android:0.3.2")
    }
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    implementation("com.google.code.gson:gson:2.10.1")
    ksp("androidx.room:room-compiler:2.7.2")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.room:room-testing:2.7.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}

if (providers.gradleProperty("goblinEnginePilot").orNull == "true") {
    android.sourceSets.getByName("test").java.srcDir("src/enginePilotTest/kotlin")
}

android.sourceSets.getByName("main").java.srcDir(
    if (providers.gradleProperty("goblinEnginePilot").orNull == "true") "src/engineRuntime/java" else "src/legacyRuntime/java"
)
