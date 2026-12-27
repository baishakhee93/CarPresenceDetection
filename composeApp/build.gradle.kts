import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import com.android.build.api.dsl.ApplicationExtension
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.android.application") apply false
}
val desktopOnly = providers.gradleProperty("desktopOnly").isPresent
if (!desktopOnly) apply(plugin = "com.android.application")
kotlin {
    if (!desktopOnly) {
        androidTarget { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) }
    }
    jvm("desktop") { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
        }
        commonTest.dependencies { implementation(kotlin("test")); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2") }
        val desktopMain by getting {
            kotlin.srcDir("src/jvmSharedMain/kotlin")
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
                implementation("net.java.dev.jna:jna:5.17.0")
                implementation("org.xerial:sqlite-jdbc:3.50.3.0")
                implementation("org.slf4j:slf4j-nop:2.0.17")
            }
        }
        if (!desktopOnly) {
            getByName("androidMain") {
                kotlin.srcDir("src/jvmSharedMain/kotlin")
                dependencies {
                    implementation("androidx.activity:activity-compose:1.10.1")
                    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.2")
                    implementation("androidx.camera:camera-core:1.4.2")
                    implementation("androidx.camera:camera-camera2:1.4.2")
                    implementation("androidx.camera:camera-lifecycle:1.4.2")
                    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.10.2")
                    implementation("com.google.ai.edge.litert:litert:1.4.1")
                    implementation("net.java.dev.jna:jna:5.17.0@aar")
                }
            }
        }
    }
}
if (!desktopOnly) extensions.configure<ApplicationExtension>("android") {
    namespace = "com.baishakhee.carvision"
    compileSdk = 35
    ndkVersion = "26.3.11579264"
    defaultConfig {
        applicationId = "com.baishakhee.carvision"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        externalNativeBuild { cmake { arguments += "-DCMAKE_BUILD_TYPE=RelWithDebInfo" } }
    }
    externalNativeBuild { cmake { path = rootProject.file("native/uvc/src/CMakeLists.txt"); version = "3.22.1" } }
    sourceSets.getByName("main").manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets.getByName("main").res.srcDir("src/androidMain/res")
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    packaging { jniLibs { useLegacyPackaging = true }; resources { excludes += setOf("META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*") } }
}
compose.resources { packageOfResClass = "com.baishakhee.carvision.resources" }
compose.desktop {
    application {
        mainClass = "com.baishakhee.carvision.DesktopMainKt"
        jvmArgs += listOf("-Dcarvision.native.dir=" + rootProject.file("native/runtime").absolutePath)
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "CarPresenceKMP"
            packageVersion = "1.0.0"
            appResourcesRootDir.set(rootProject.layout.projectDirectory.dir("native/runtime"))
        }
    }
}
