import java.util.Properties

plugins {
    id("com.android.application")
}

// La chiave di firma sta fuori dalla repository: vedi README, "Compilare".
val signingFile = file(
    providers.environmentVariable("INGAME_SIGNING").orNull
        ?: "${System.getProperty("user.home")}/inGameAssistant-firma/signing.properties"
)
val signing = Properties().apply {
    if (signingFile.isFile) signingFile.inputStream().use { load(it) }
}

android {
    namespace = "io.github.bozinsky2023.ingameassistant"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.bozinsky2023.ingameassistant"
        minSdk = 36
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (signing.isNotEmpty()) {
            create("release") {
                storeFile = signingFile.resolveSibling(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
