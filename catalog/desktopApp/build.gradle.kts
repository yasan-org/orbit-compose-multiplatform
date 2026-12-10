import java.net.URLClassLoader
import java.util.zip.ZipFile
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
    // The smoke test moves between the screens through the catalog's navigation controller.
    implementation(libs.compose.navigation.multiplatform)
}

// ProGuard has written classes that the JVM refuses to load or to verify, which only shows as a crash on the screen
// that first needs the class. Loading every optimized class here fails the release build instead.
tasks.matching { it.name == "proguardReleaseJars" }.configureEach {
    doLast {
        val jars = outputs.files.asFileTree.matching { include("**/*.jar") }.files
        val malformed = mutableListOf<String>()
        val urls = jars.map { it.toURI().toURL() }.toTypedArray()
        URLClassLoader(urls, ClassLoader.getPlatformClassLoader()).use { loader ->
            jars.forEach { jar ->
                ZipFile(jar).use { zip ->
                    zip.entries().asSequence()
                        .map { it.name }
                        .filter { it.endsWith(".class") && !it.startsWith("META-INF/") }
                        .filterNot { it.endsWith("module-info.class") }
                        .forEach { entry ->
                            val name = entry.removeSuffix(".class").replace('/', '.')
                            try {
                                // Listing the methods makes the JVM verify the bytecode too.
                                Class.forName(name, false, loader).declaredMethods
                            } catch (error: LinkageError) {
                                // Any other error is a class that needs a dependency the app does not ship.
                                if (error is ClassFormatError || error is VerifyError) {
                                    malformed += "$name in ${jar.name}: ${error.message?.lineSequence()?.first()}"
                                }
                            }
                        }
                }
            }
        }
        if (malformed.isNotEmpty()) {
            throw GradleException("ProGuard wrote classes that the JVM rejects:\n" + malformed.joinToString("\n"))
        }
    }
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
