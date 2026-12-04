import me.whereareiam.yui.buildlogic.module.catalog
import me.whereareiam.yui.buildlogic.module.library
import me.whereareiam.yui.buildlogic.module.version
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    `java-library`
    id("io.freefair.lombok")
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
    // -parameters lets Semantica's processor read the arguments of declared messages by their parameters' names.
    options.compilerArgs.addAll(listOf("-parameters", "-Asemantica.locale=en-US"))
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
    // Texts are declared with Semantica's @Messages; its processor checks them and writes their defaults into the jar.
    annotationProcessor(catalog.library("semantica-processor"))
    testAnnotationProcessor(catalog.library("semantica-processor"))
    providedLibraries.forEach { compileOnly(catalog.library(it)) }

    testCompileOnly(catalog.library("annotations"))
    providedLibraries.forEach { testImplementation(catalog.library(it)) }
    testImplementation(catalog.library("spring-boot-test"))
    testRuntimeOnly(catalog.library("junit-platform"))
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging {
        events("failed", "skipped")
        exceptionFormat = TestExceptionFormat.FULL
    }
}
