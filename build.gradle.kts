buildscript {
    configurations.classpath {
        resolutionStrategy {
            force(
                "io.github.detekt.sarif4k:sarif4k:${libs.versions.sarif4k.get()}",
                "io.github.detekt.sarif4k:sarif4k-jvm:${libs.versions.sarif4k.get()}",
                "io.github.oshai:kotlin-logging:${libs.versions.kotlinLogging.get()}"
            )
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidx.room) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.versions)
    alias(libs.plugins.version.catalog.update)
}

val toolVersionTracking =
    configurations.create("toolVersionTracking") {
        isCanBeConsumed = false
        isCanBeResolved = true
        isTransitive = false
        attributes {
            attribute(
                org.gradle.api.attributes.Usage.USAGE_ATTRIBUTE,
                objects.named(org.gradle.api.attributes.Usage.JAVA_API),
            )
            attribute(
                org.gradle.api.attributes.Category.CATEGORY_ATTRIBUTE,
                objects.named(org.gradle.api.attributes.Category.LIBRARY),
            )
            attribute(
                org.gradle.api.attributes.Bundling.BUNDLING_ATTRIBUTE,
                objects.named(org.gradle.api.attributes.Bundling.EXTERNAL),
            )
        }
    }

dependencies {
    // Track string-configured tool versions (like ktlint { version.set(...) }) in dependencyUpdates
    // without adding them to any app compile/runtime classpath.
    toolVersionTracking(libs.ktlint.cli)
}

tasks.named<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask>("dependencyUpdates") {
    outputFormatter = "plain"
    checkForGradleUpdate = true
    filterConfigurations = Spec { configuration ->
        val isToolRuntimeConfiguration =
            listOf("detekt", "ktlint").any { toolName ->
                configuration.name.contains(toolName, ignoreCase = true)
            } ||
                configuration.dependencies.any { dependency ->
                    dependency.group == "dev.detekt" ||
                        dependency.group == "com.pinterest.ktlint"
                }
        !isToolRuntimeConfiguration
    }
    val unstableVersionRegex =
        Regex(
            """(?:^|[.\-_])(?:alpha|beta|rc|cr|m[.\-_]?\d+|milestone|preview|dev|snapshot|eap)(?:[.\-_]|\d|$)""",
            RegexOption.IGNORE_CASE,
        )
    rejectVersionIf {
        val candidateIsUnstable = unstableVersionRegex.containsMatchIn(candidate.version)
        val currentIsStable = !unstableVersionRegex.containsMatchIn(currentVersion)

        candidateIsUnstable && currentIsStable
    }
}

tasks.register<Exec>("checkDependencyUpdates") {
    group = "help"
    description = "Runs dependencyUpdates with the flags required by this project."
    val gradleExecutable =
        if (System.getProperty("os.name").lowercase().contains("windows")) {
            ".\\gradlew.bat"
        } else {
            "./gradlew"
        }
    commandLine(gradleExecutable, "--no-parallel", "--no-configuration-cache", "dependencyUpdates")
}

versionCatalogUpdate {
    keep {
        // Keep versions that are read directly from Gradle scripts instead of libraries/plugins.
        versions.add("java")
    }
}
