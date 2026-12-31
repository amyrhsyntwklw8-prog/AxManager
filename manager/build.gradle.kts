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

    defaultConfig {
        applicationId = "frb.axeron.manager"
        // Only build the ARM64 ABI that the server ships
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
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

    /* ---- 1️⃣  Packaging rules ------------------------------------------ */
    packaging {
        jniLibs {
            useLegacyPackaging = true
            // Exclude only the broken libraries
            excludes += setOf(
                "lib/arm64-v8a/libXYImageRestore.so",
                "lib/arm64-v8a/libart_helper.so",
                "lib/arm64-v8a/libhwui_ext.so",
                "lib/arm64-v8a/libzn_loader.so"
            )
            // Keep the first copy if the same .so shows up in multiple ABIs
            pickFirst("lib/arm64-v8a/libcodmmenu.so")
        }
    }

    /* ---- 2️⃣  ABI splits (only for Release builds) --------------------- */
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
        val ts = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyMMddHHmm"))
        val buildTypeName = variant.buildType ?: variant.name

        variant.outputs.forEach { output ->
            val abi = output.filters
                .firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier
                ?: if (splitAbis) "universal" else null
            val abiSuffix = abi?.let { "-$it" } ?: ""

            if (output is VariantOutputImpl) {
                val verName = output.versionName.orNull
                val verCode = output.versionCode.orNull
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
                rename { "manager-v${verNameProvider?.orNull}.txt" }
            }
            tasks.matching { it.name == "assemble$capName" }.configureEach {
                finalizedBy(copyTask)
            }
        }
    }
}

dependencies {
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

    implementation(libs.androidx.webkit)
    implementation(libs.androidx.core.ktx)

    implementation(libs.rikka.compatibility)
    implementation(libs.rikka.parcelablelist)
    implementation(libs.rikka.hidden.compat)
    compileOnly(libs.rikka.hidden.stub)

    implementation(libs.topjohnwu.libsu.core)
    implementation(libs.topjohnwu.libsu.io)

    implementation(libs.gson)
    implementation(libs.markdown)
    implementation(project(":server"))

    implementation(project(":aidl"))
    implementation(project(":api"))
    implementation(project(":adb"))
    implementation(project(":shared"))
    implementation(project(":provider"))
    implementation(project(":server-shared"))
    implementation(project(":axsh"))          // libaxsh.so
    implementation(project(":reignite"))      // libaxreignite.so
    implementation(libs.sdp.android)
    implementation(libs.material)
    implementation(libs.hiddenapibypass)
    implementation(libs.ansi.library)
    implementation(libs.ansi.library.ktx)

    implementation(libs.sheet.compose.dialogs.core)
    implementation(libs.sheet.compose.dialogs.list)
    implementation(libs.sheet.compose.dialogs.input)
    implementation(libs.capsule)
}
