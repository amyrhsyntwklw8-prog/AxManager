import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.FilterConfiguration
import com.android.build.api.variant.impl.VariantOutputImpl
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.rikka.tools.refine)
    id("kotlin-parcelize")
}

val splitAbis = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }

android {
    namespace = "frb.axeron.manager"
    compileSdk = 36 // ارتقا یافته برای هماهنگی با ماژول‌ها

    defaultConfig {
        applicationId = "frb.axeron.manager"
        minSdk = 26 // اصلاح شده برای هماهنگی با ماژول :server
        targetSdk = 36 // ارتقا یافته
        versionCode = 1
        versionName = "1.0"
        
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("frb-project")
        }
        release {
            signingConfig = signingConfigs.getByName("frb-project")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    packaging {
        jniLibs.excludes += setOf(
            "lib/arm64-v8a/libXYImageRestore.so",
            "lib/arm64-v8a/libart_helper.so",
            "lib/arm64-v8a/libhwui_ext.so",
            "lib/arm64-v8a/libzn_loader.so",
            "lib/arm64-v8a/libcodmmenu.so"
        )
    }

    splits {
        abi {
            isEnable = splitAbis
            reset()
            include("arm64-v8a")
            isUniversalApk = true
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

androidComponents {
    onVariants { variant ->
        val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmm"))
        val buildTypeName = variant.buildType ?: variant.name
        
        variant.outputs.forEach { output ->
            val abi = output.filters
                .firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier
                ?: if (splitAbis) "universal" else null
            
            val abiSuffix = abi?.let { "-$it" } ?: ""
            
            if (output is VariantOutputImpl) {
                val verName = output.versionName.orNull ?: "1.0"
                val verCode = output.versionCode.orNull ?: 1
                output.outputFileName.set(
                    "AxManager_v${verName}_${verCode}-${buildTypeName}${abiSuffix}_$ts.apk"
                )
            }
        }

        if (variant.isMinifyEnabled) {
            val mappingFileProvider = variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE)
            val mainOutput = variant.outputs.firstOrNull()
            val verNameProvider = mainOutput?.versionName
            val capName = variant.name.replaceFirstChar { it.uppercase() }
            
            val copyTask = tasks.register<Copy>("copy${capName}Mapping") {
                from(mappingFileProvider)
                into(rootProject.layout.projectDirectory.dir("out/mapping"))
                rename { "manager-v${verNameProvider?.orNull ?: "unknown"}.txt" }
            }
            
            tasks.matching { it.name == "assemble${capName}" }.configureEach {
                finalizedBy(copyTask)
            }
        }
    }
}

dependencies {
    // Compose & UI
    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)
    implementation(libs.colorpicker.compose)
    implementation(libs.compose.coil)

    // AndroidX & Core
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.core.ktx)

    // Rikka & Compatibility
    implementation(libs.rikka.compatibility)
    implementation(libs.rikka.parcelablelist)
    implementation(libs.rikka.hidden.compat)
    compileOnly(libs.rikka.hidden.stub)

    // System & Root
    implementation(libs.topjohnwu.libsu.core)
    implementation(libs.topjohnwu.libsu.io)
    implementation(libs.hiddenapibypass)

    // Data & Utils
    implementation(libs.gson)
    implementation(libs.markdown)
    implementation(libs.ansi.library)
    implementation(libs.ansi.library.ktx)

    // Project Modules
    implementation(project(":server"))
    implementation(project(":aidl"))
    implementation(project(":api"))
    implementation(project(":adb"))
    implementation(project(":shared"))
    implementation(project(":provider"))
    implementation(project(":server-shared"))
    implementation(project(":axsh"))
    implementation(project(":reignite"))

    // UI Helpers
    implementation(libs.sdp.android)
    implementation(libs.material)
    implementation(libs.sheet.compose.dialogs.core)
    implementation(libs.sheet.compose.dialogs.list)
    implementation(libs.sheet.compose.dialogs.input)
    implementation(libs.capsule)

    // --- اصلاح شده: اضافه شدن وابستگی‌های Shizuku برای رفع خطای Unresolved reference ---
    implementation("dev.rikka.shizuku:api:13.1.0")
    implementation("dev.rikka.shizuku:provider:13.1.0")
}
