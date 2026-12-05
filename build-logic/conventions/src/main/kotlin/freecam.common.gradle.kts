plugins {
    idea
    `java-library`
    `maven-publish`
}

version = "${meta.loader}-${meta.version}+mc${meta.mc}"
base {
    archivesName = meta.id
}

// ensure that the encoding is set to UTF-8, no matter what the system default is
// this fixes some edge cases with special characters not displaying correctly
// see http://yodaconditions.net/blog/fix-for-java-file-encoding-problems-with-gradle.html
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = meta.javaVersion
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(meta.javaVersion)
    withSourcesJar()
}

tasks.named<Jar>("jar") {
    from(rootDir.resolve("LICENSE")) {
        rename { "${meta.id}.$it" }
    }
}

repositories {
    maven("https://maven.neoforged.net/releases") {
        name = "NeoForge"
        content { includeGroup("net.neoforged") }
    }
    meta.deps["neoforge_pr"].takeUnless { it.isNullOrBlank() }?.let {
        exclusiveContent {
            forRepository {
                maven("https://prmaven.neoforged.net/NeoForge/pr$it") {
                    name = "NeoForge PR#$it"
                }
            }
            filter { includeModule("net.neoforged", "neoforge") }
        }
    }
    exclusiveContent {
        forRepository {
            maven("https://maven.fabricmc.net") { name = "Fabric" }
        }
        filter { includeGroupAndSubgroups("net.fabricmc") }
    }
    exclusiveContent {
        forRepository {
            maven("https://repo.spongepowered.org/repository/maven-public") { name = "Sponge" }
        }
        filter { includeGroupAndSubgroups("org.spongepowered") }
    }
    exclusiveContent {
        forRepositories(
            maven("https://maven.shedaniel.me") { name = "Shedaniel" },
            maven("https://maven.architectury.dev" ) { name = "Architectury" },
        )
        filter { includeGroup("me.shedaniel.cloth") }
    }
    exclusiveContent {
        forRepositories(
            maven("https://maven.gnomecraft.net/releases") { name = "GnomeCraft" },
            maven("https://maven.terraformersmc.com") { name = "TerraformersMC" },
        )
        filter { includeGroup("com.terraformersmc") }
    }

    // Manually register the LWJGL repository. Otherwise, Loom tries to inject it
    // dynamically, causing premature repository resolution errors.
    // Avoid matching '-mojang' versions in the exclusiveContent filter, allowing
    // Gradle to find them on 'libraries.minecraft.net'.
    findByName("MavenCentralLWJGL") ?: exclusiveContent {
        forRepositories(mavenCentral { name = "MavenCentralLWJGL" })
        filter { includeVersionByRegex("""org\.lwjgl""", ".*", """^(?!.*-mojang).*""") }
    }

    // Fletching Table automatically adds KikuGui repositories.
    // We apply content filtering to prevent an outage affecting unrelated dependencies.
    withType<MavenArtifactRepository>().configureEach {
        if (url.host == "maven.kikugie.dev") {
            content { includeGroupAndSubgroups("dev.kikugie") }
        }
    }

    mavenCentral()
}

val extraResources = configurations.create("extraResources") {
    description = "Additional resources added to processResources."
    isCanBeConsumed = false
    isCanBeResolved = true
}

tasks.processResources {
    from(extraResources)
    dependsOn(tasks.named("stonecutterGenerate"))
}
