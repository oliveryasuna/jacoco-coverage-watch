import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.models.ProductRelease

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.changelog")
    id("org.jetbrains.intellij.platform")
}

kotlin {
    jvmToolchain(21)
}

// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    testImplementation(libs.junit)

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        intellijIdea("2025.3.5")
        testFramework(TestFrameworkType.Platform)

        // JaCoCo support lives in the bundled "Code Coverage for Java" plugin (id: Coverage),
        // which provides JaCoCoCoverageRunner and JavaCoverageEngine. It requires the Java plugin.
        bundledPlugin("com.intellij.java")
        bundledPlugin("Coverage")
    }
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "253"

            // Left open on purpose. The plugin only uses public, stable coverage API, so pinning an upper
            // bound would just force a release every time IntelliJ ships a new branch.
            untilBuild = provider { null }
        }
    }

    pluginVerification {
        ides {
            // The plugin needs the bundled Java and Coverage plugins, so IntelliJ IDEA is the only product
            // family worth verifying against. Marketplace derives the listed compatible products from the
            // <depends> entries in plugin.xml, so this keeps verification honest about the same set.
            select {
                types = listOf(IntelliJPlatformType.IntellijIdea)
                channels = listOf(ProductRelease.Channel.RELEASE)
                sinceBuild = "253"
            }
        }
    }

    // Marketplace signing. Absent environment variables are fine until signPlugin actually runs.
    // See https://plugins.jetbrains.com/docs/intellij/plugin-signing.html
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
}

tasks.test {
    useJUnit()
}
