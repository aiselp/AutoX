plugins {
    id("com.android.library")
    id("kotlin-android")
    id("kotlin-kapt")
    alias(libs.plugins.kotlin.compose)
}
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(versions.javaVersionInt))
    }
}
android {
    namespace = "com.aiselp.autojs.codeeditor"
    compileSdk = versions.compile

    defaultConfig {
        minSdk = versions.mini

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }
    buildFeatures {
        compose = true
        viewBinding = true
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
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.constraintlayout)
    implementation(libs.kotlinx.coroutines.android)
    api(libs.androidx.webkit)
    implementation(libs.google.gson)
    implementation(libs.core.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(project(":autojs"))

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

tasks.register<Exec>("buildAceEditor") {
    group = "build"
    description = "Builds the Ace Editor frontend and copies dist to assets/codeeditor"
    val assetsDir = File(projectDir, "src/main/assets/codeeditor")
    val aceJsDir = File(projectDir, "src/main/js/ace-editor")
    inputs.files(fileTree(aceJsDir).matching {
        include("**/*")
        exclude("node_modules/**", "dist/**")
    })
    outputs.dir(assetsDir)
    workingDir = aceJsDir

    commandLine("node", "build.mjs")

    doLast {
        copy {
            from(File(aceJsDir, "dist"))
            into(assetsDir)
        }
    }
}
tasks.findByName("preBuild")?.dependsOn("buildAceEditor")
tasks.findByName("preDebugBuild")?.dependsOn("buildAceEditor")