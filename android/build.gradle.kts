plugins { id("com.android.application") version "8.13.0" }

// Version comes from Cargo.toml so the APK and module zip always match
val ver = Regex("""(?m)^version\s*=\s*"(\d+)\.(\d+)\.(\d+)""")
    .find(file("../Cargo.toml").readText())!!.destructured
val (major, minor, patch) = ver
val keystore: String? = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.willay.spacewartuner"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.willay.spacewartuner"
        minSdk = 26
        targetSdk = 35
        versionCode = major.toInt() * 10000 + minor.toInt() * 100 + patch.toInt()
        versionName = "$major.$minor.$patch"
    }
    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // The built WebUI is the app's whole asset folder
    sourceSets["main"].assets.srcDirs("../webui/dist")
}

tasks.named("preBuild") {
    doFirst { check(file("../webui/dist/index.html").isFile) { "Build the WebUI first: cd webui && npm run build" } }
}
