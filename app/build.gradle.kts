plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sahil.openwithwhatsapp"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.sahil.openwithwhatsapp"
        minSdk = 24
        targetSdk = 34
        versionCode = 4
        versionName = "2.1.0"
    }

    val releaseKeystorePath = System.getenv("KEYSTORE_PATH")
    val hasReleaseSigning = releaseKeystorePath != null && file(releaseKeystorePath).exists()

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Uses the dedicated release key when KEYSTORE_PATH etc. are set (CI),
            // otherwise falls back to the debug key so local `assembleRelease` still works.
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.12.0")
    testImplementation("junit:junit:4.13.2")
}

// Ship the actual resolved runtime inventory beside the licence notices.
val licenceAssets = layout.buildDirectory.dir("generated/licenceAssets")
android.sourceSets.getByName("main").assets.srcDir(licenceAssets)
val generateDependencyInventory by tasks.registering {
    inputs.files(configurations.getByName("releaseRuntimeClasspath"))
    outputs.dir(licenceAssets)
    doLast {
        val entries = configurations.getByName("releaseRuntimeClasspath")
            .resolvedConfiguration.resolvedArtifacts
            .map { it.moduleVersion.id.toString() }.distinct().sorted()
        val output = licenceAssets.get().file("dependencies.txt").asFile
        output.parentFile.mkdirs()
        output.writeText(entries.joinToString("\n"))
    }
}
tasks.named("preBuild").configure { dependsOn(generateDependencyInventory) }
