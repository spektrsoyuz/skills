import net.minecrell.pluginyml.bukkit.BukkitPluginDescription
import net.minecrell.pluginyml.paper.PaperPluginDescription

plugins {
    id("java")
    alias(libs.plugins.lombok)
    alias(libs.plugins.plugin.yml.paper)
}

group = providers.gradleProperty("group").get()

val baseVersion = providers.gradleProperty("baseVersion").get()
val isCiRelease = providers.environmentVariable("GITHUB_EVENT_NAME").orNull == "release"
val isLocalRelease = providers.gradleProperty("release").isPresent
val tagVersion = providers.environmentVariable("GITHUB_REF_NAME").orNull?.removePrefix("v")

version = when {
    isCiRelease && !tagVersion.isNullOrBlank() -> tagVersion
    isLocalRelease -> baseVersion
    else -> "$baseVersion-SNAPSHOT"
}

repositories {
    mavenCentral()

    // Library repositories
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        name = "reposilite"
        url = uri("https://repo.spektrsoyuz.com/releases")
    }
}

dependencies {
    // Library dependencies
    paperLibrary(libs.config.adapter)
    paperLibrary(libs.configurate.hocon)
    paperLibrary(libs.hikaricp)
    paperLibrary(libs.bundles.jdbi)

    compileOnly(libs.paper.api)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.core)
    testImplementation(libs.paper.api)
    testImplementation(libs.config.adapter)
    testImplementation(libs.configurate.hocon)
    testImplementation(libs.hikaricp)
    testImplementation(libs.bundles.jdbi)

    testRuntimeOnly(libs.junit.platform.launcher)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks {
    generatePaperPluginDescription {
        useDefaultCentralProxy()
    }
    test {
        useJUnitPlatform()
        dependsOn("generatePaperPluginDescription")
        jvmArgs("-Xshare:off")

        maxHeapSize = "1G"
    }
}

paper {
    name = "skills"
    version = project.version.toString()
    main = "com.spektrsoyuz.skills.SkillsPlugin"
    description = "A basic template for a Paper plugin"
    apiVersion = "26.3"
    website = "https://spektrsoyuz.com"
    authors = listOf("SpektrSoyuz")
    foliaSupported = true
    loader = "com.spektrsoyuz.skills.SkillsPluginLoader"
    generateLibrariesJson = true

    serverDependencies {

    }

    permissions {

    }
}