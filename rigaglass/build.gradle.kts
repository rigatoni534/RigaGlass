plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

group = "com.rigatoni534"
version = "0.1.0"

android {
    namespace = "com.rigatoni534.rigaglass"
    resourcePrefix = "rigaglass_"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    publishing {
        singleVariant("release") { withSourcesJar() }
    }
}

dependencies {
    // Part of the public API: Material components, and Backdrop's own types.
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)
    api(libs.kyant.backdrop) {
        // Annotations only; the stdlib already brings a copy.
        exclude(group = "org.jetbrains", module = "annotations")
    }
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.graphics.shapes)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            artifactId = "rigaglass"
            pom {
                name = "RigaGlass"
                description = "Liquid glass for Jetpack Compose"
                url = "https://github.com/rigatoni534/RigaGlass"
                licenses {
                    license {
                        name = "MIT License"
                        url = "https://opensource.org/license/mit"
                    }
                }
            }
            afterEvaluate { from(components["release"]) }
        }
    }
}
