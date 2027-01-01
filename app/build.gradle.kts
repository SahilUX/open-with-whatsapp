import org.gradle.api.artifacts.component.ModuleComponentIdentifier

plugins {
    id("com.android.application")
}

android {
    namespace = "com.sahil.openwithwhatsapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sahil.openwithwhatsapp"
        minSdk = 24
        targetSdk = 36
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
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("com.googlecode.libphonenumber:libphonenumber:9.0.46")
    testImplementation("junit:junit:4.13.2")
}

// Ship the actual resolved runtime inventory beside the licence notices.
abstract class DependencyInventoryTask : DefaultTask() {
    @get:Input
    abstract val dependencies: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun write() {
        outputDirectory.get().file("dependencies.txt").asFile.writeText(dependencies.get().joinToString("\n"))
    }
}

androidComponents {
    onVariants { variant ->
        val inventory = tasks.register<DependencyInventoryTask>("generate${variant.name.replaceFirstChar(Char::uppercase)}DependencyInventory") {
            dependencies.set(variant.runtimeConfiguration.incoming.artifacts.resolvedArtifacts.map { artifacts ->
                artifacts.mapNotNull { (it.id.componentIdentifier as? ModuleComponentIdentifier)?.displayName }.distinct().sorted()
            })
        }
        variant.sources.assets?.addGeneratedSourceDirectory(inventory, DependencyInventoryTask::outputDirectory)
    }
}
