import com.android.tools.r8.internal.fa
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hiddenApiRefine)
}

val signingStoreFile = File("D:/Downloads/Android/key/qianqian.jks")
val signingStorePassword = "chen0408"
val signingKeyPassword = "chen0408"
val signingKeyAlias = "qianqian"

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget("21")
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}

android {

    signingConfigs {
        getByName("debug") {
            storeFile = signingStoreFile
            storePassword = signingStorePassword
            keyPassword = signingKeyPassword
            keyAlias = signingKeyAlias
        }
        create("release") {
            storeFile = signingStoreFile
            storePassword = signingStorePassword
            keyPassword = signingKeyPassword
            keyAlias = signingKeyAlias
        }
    }
    buildToolsVersion = BuildConfig.BUILD_TOOLS_VERSION
    namespace = BuildConfig.APPLICATION_ID

    defaultConfig {
        applicationId = BuildConfig.APPLICATION_ID
        compileSdk = BuildConfig.COMPILE_SDK
        minSdk = BuildConfig.MIN_SDK
        targetSdk = BuildConfig.TARGET_SDK
        versionCode = BuildConfig.APPLICATION_VERSION_CODE
        versionName = BuildConfig.APPLICATION_VERSION_NAME
    }

    ndkVersion = BuildConfig.NDK_VERSION
    externalNativeBuild {
        cmake {
            // Kotlin DSL 必须用 project.file 或 file 正确写法
            path = file("src/main/cpp/CMakeLists.txt")
            version = BuildConfig.CMAKE_VERSION
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }

        debug {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = BuildConfig.DEBUG_APPLICATION_ID_SUFFIX
        }
    }
    packaging {
        dex {
            useLegacyPackaging = true
        }
        resources {
            pickFirsts.add("baksmali.properties")
        }
    }

    compileOptions {
        sourceCompatibility = BuildConfig.JAVA_VERSION
        targetCompatibility = BuildConfig.JAVA_VERSION
    }
    buildFeatures {
        buildConfig = true
        compose = false
        viewBinding = true
        aidl = true
    }
}

configurations.configureEach {
    exclude(group = "org.slf4j", module = "slf4j-api")
//    exclude("androidx.appcompat", "appcompat")
//    exclude("org.jetbrains.kotlin", "kotlin-stdlib-jdk7")
//    exclude("org.jetbrains.kotlin", "kotlin-stdlib-jdk8")
}

dependencies {
    implementation(project(":libcore:compat"))
    implementation(project(":libcore:io"))
    implementation(project(":libcore:ui"))
    implementation(project(":libserver"))
    compileOnly(project(":hiddenapi"))
    implementation(project(":docs"))
    implementation(libs.androidX.core)
    implementation(libs.androidX.activity)
    implementation(libs.androidX.appCompat)
    implementation(libs.androidX.constraintLayout)
    implementation(libs.androidX.datastore.preferences)
    implementation(libs.androidX.swiperefreshlayout)
    implementation(libs.androidX.fragment)
    implementation(libs.androidX.viewPager2)
    implementation(libs.androidX.recyclerView)
    implementation(libs.androidX.preference)
    implementation(libs.bundles.androidX.lifecycle)
    implementation(libs.kotlin.parcelize.runtime)
    implementation(libs.zhanghai.library)
    implementation(libs.google.material)
    implementation(libs.google.gson)
    implementation(libs.androidX.webkit)
    implementation(libs.leinardi.speeddial)
    implementation(libs.rosemoe.sora.editor)
    implementation(libs.rosemoe.sora.language.textmate)
    implementation(libs.reandroid.arsclib)
    implementation(libs.muntashirAkon.apksig.android)
    implementation(libs.muntashirAkon.sun.security.android)
    implementation(libs.muntashirAkon.jadx.core)
    implementation(libs.muntashirAkon.jadx.dex.input)
    implementation(libs.muntashirAkon.unapkm.android)
    implementation(libs.muntashirAkon.libadb.android)
    implementation(libs.simplemagic)
    implementation(libs.hiddenapibypass)
    implementation(libs.android.smali.baksmali)
    implementation(libs.android.smali)
    api(libs.androidX.documentfile)
    implementation(libs.rikka.refine.runtime)
//    annotationProcessor(libs.rikka.refine.compiler)
//    compileOnly(libs.rikka.refine.annotation)
//    implementation(libs.bundles.rikkax)
    implementation(libs.topjohnwu.su.core)
    implementation(libs.bouncycastle.bcprov.jdk15to18)
    implementation(libs.bouncycastle.bcpkix.jdk15to18)
    implementation(libs.androidX.room.runtime)
    annotationProcessor(libs.androidX.room.compiler)
    implementation(libs.androidX.biometric)
    implementation(libs.luben.zstd.jni)
}

base {
    archivesName.set(
        "${BuildConfig.APPLICATION_NAME}-v${BuildConfig.APPLICATION_VERSION_NAME}(${BuildConfig.APPLICATION_VERSION_CODE})",
    )
}