import me.whereareiam.yui.buildlogic.module.catalog
import me.whereareiam.yui.buildlogic.module.library
import me.whereareiam.yui.buildlogic.module.version
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import java.time.Duration

plugins {
    `java-library`
    id("io.freefair.lombok")
    id("me.whereareiam.yui.texts")
    id("me.whereareiam.toolkit.architecture")
}

// Compilation and test defaults of every Java module of Yui.
val javaVersion = catalog.version("java").toInt()

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
    options.encoding = "UTF-8"
}

lombok {
    version.set(catalog.version("lombok"))
}

// The libraries Yui loads at runtime through Attache. Modules compile against them; tests get them on their
// classpath, since nothing loads them there.
val providedLibraries = listOf("spring-boot", "jda", "configura", "conditia-api", "chassis-api", "conditia-common", "conditia-configura", "semantica-api", "semantica-common", "semantica-icu", "semantica-file", "attache-common")

// Yui uses no voice, so none of JDA's voice libraries: Opus and its natives, and Tink's encryption.
configurations.configureEach {
    exclude(group = "club.minnced", module = "opus-java")
    exclude(group = "com.google.crypto.tink", module = "tink")
}

dependencies {
    compileOnly(catalog.library("annotations"))
    providedLibraries.forEach { compileOnly(catalog.library(it)) }

    testCompileOnly(catalog.library("annotations"))
    providedLibraries.forEach { testImplementation(catalog.library(it)) }
    testImplementation(catalog.library("spring-boot-test"))
    testRuntimeOnly(catalog.library("junit-platform"))
}

// A test task takes a few minutes at most; one that waits longer hangs, and fails instead of holding the build.
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    timeout.set(Duration.ofMinutes(10))
    testLogging {
        events("failed", "skipped")
        exceptionFormat = TestExceptionFormat.FULL
    }
}
