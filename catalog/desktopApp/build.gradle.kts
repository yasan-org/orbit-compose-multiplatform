import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JvmVendorSpec
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.plugin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
        vendor.set(JvmVendorSpec.AZUL)
    }

    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
        vendor.set(JvmVendorSpec.AZUL)
    }
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    implementation(project(":catalog"))
    implementation(compose.desktop.currentOs)
}

compose.desktop {
    application {
        mainClass = "glass.yasan.orbit.catalog.MainKt"

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-desktop.pro"))
        }

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg, TargetFormat.Pkg,   // macOS
                TargetFormat.Msi, TargetFormat.Exe,   // Windows
                TargetFormat.Deb, TargetFormat.Rpm,   // Linux
            )
            packageName = "Orbit Catalog"
            // macOS installers need a major version above 0, so only Linux follows the project version.
            packageVersion = "1.0.0"
            description = "Browse Orbit components for Compose Multiplatform"
            vendor = "Yasan Glass"
            linux {
                iconFile.set(rootProject.file("catalog/webApp/src/wasmJsMain/resources/favicon.png"))
                packageName = "orbit-compose-multiplatform-catalog"
                packageVersion = providers.gradleProperty("VERSION_NAME").get()
                appCategory = "Development"
                rpmLicenseType = "MIT"
                menuGroup = "Development"
            }
        }
    }
}
