plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

// Minecraft 1.17 is compatible with Java 16, so target that version
val jvmVersion = 16

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(jvmVersion))
    JavaVersion.toVersion(jvmVersion).let {
        sourceCompatibility = it
        targetCompatibility = it
    }
}

kotlin {
    jvmToolchain(jvmVersion)
}

repositories {
    mavenCentral()
}

dependencies {
    api(project(":config"))

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.mockk)
}

tasks.test {
    useJUnitPlatform()
}
