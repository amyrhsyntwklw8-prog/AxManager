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

// تشخیص اینکه آیا در حال Build نسخه Release هستیم یا خیر
val isReleaseBuild = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }

android {
    namespace = "frb.axeron.manager"
    compileSdk = 36 

    defaultConfig {
        applicationId = "frb.axeron.manager"
        
        // این مقدار حتماً باید 26 یا بالاتر باشد تا با ماژول :server هماهنگ شود
        minSdk = 26 
        
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        
        // ... بقیه تنظیمات
    }
}
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // تنظیمات CMake برای کتابخانه‌های C++
        externalNativeBuild {
            cmake {
                cppFlags("-std=c++17") // استفاده از استاندارد جدید C++
                abiFilters("arm64-v8a", "armeabi-v7a", "x86_64")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("frb-project")
            isMinifyEnabled = false
        }
        release {
            signingConfig = signingConfigs.getByName("frb-project")
            isMinifyEnabled = true // فعال کردن R8 برای کاهش حجم و امنیت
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
            version = "3.22.1"
        }
    }

    // مدیریت کتابخانه‌های مشکل‌ساز یا اضافی
    packaging {
        jniLibs {
            excludes += setOf(
                "lib/arm64-v8a/libXYImageRestore.so",
                "lib/arm64-v8a/libart_helper.so",
                "lib/arm64-v8a/libhwui_ext.so",
                "lib/arm64-v8a/libzn_loader.so",
                "lib/arm64-v8a/libcodmmenu.so"
            )
        }
    }

    // تفکیک APK بر اساس معماری برای کاهش حجم دانلود کاربر
    splits {
        abi {
            isEnable = isReleaseBuild
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true // یک نسخه جامع هم ساخته شود
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

androidComponents {
    onVariants { variant ->
        // تولید نام فایل هوشمند: AxManager_v1_0_1_release_arm64-v8a_2312311200.apk
        val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmm"))
        val buildTypeName = variant.buildType ?: variant.name
        
        variant.outputs.forEach { output ->
            val abi = output.filters
                .firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier
                ?: if (isReleaseBuild) "universal" else null
            
            val abiSuffix = abi?.let { "-$it" } ?: ""
            
            if (output is VariantOutputImpl) {
                val verName = output.versionName.orNull ?: "1.0"
                val verCode = output.versionCode.orNull ?: 1
                output.outputFileName.set(
                    "AxManager_v${verName}_${verCode}-${buildTypeName}${abiSuffix}_$ts.apk"
                )
            }
        }

        // مدیریت خودکار فایل‌های Proguard برای دیباگ کردن کدهای Obfuscated
        if (variant.isMinifyEnabled) {
            val mappingFileProvider = variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE)
            val mainOutput = variant.outputs.firstOrNull()
            val verName = mainOutput?.versionName?.orNull ?: "unknown"
            val capName = variant.name.replaceFirstChar { it.uppercase() }
            
            val copyTask = tasks.register<Copy>("copy${capName}Mapping") {
                from(mappingFileProvider)
                into(rootProject.layout.projectDirectory.dir("out/mapping"))
                rename { "manager-v$verName.txt" }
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
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)
    implementation(libs.colorpicker.compose)
    implementation(libs.compose.coil)
    implementation(libs.sdp.android)
    implementation(libs.material)
    implementation(libs.sheet.compose.dialogs.core)
    implementation(libs.sheet.compose.dialogs.list)
    implementation(libs.sheet.compose.dialogs.input)
    implementation(libs.capsule)

    // AndroidX & Core
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.core.ktx)
    implementation(libs.rikka.compatibility)
    implementation(libs.rikka.parcelablelist)
    implementation(libs.rikka.hidden.compat)
    compileOnly(libs.rikka.hidden.stub)

    // System & Root (LibSu)
    implementation(libs.topjohnwu.libsu.core)
    implementation(libs.topjohnwu.libsu.io)
    implementation(libs.hiddenapibypass)

    // Data & Utils
    implementation(libs.gson)
    implementation(libs.markdown)
    implementation(libs.ansi.library)
    implementation(libs.ansi.library.ktx)

    // Project Modules (Internal)
    implementation(project(":server"))
    implementation(project(":aidl"))
    implementation(project(":api"))
    implementation(project(":adb"))
    implementation(project(":shared"))
    implementation(project(":provider"))
    implementation(project(":server-shared"))
    implementation(project(":axsh"))
    implementation(project(":reignite"))
}
