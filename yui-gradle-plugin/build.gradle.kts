import java.time.Duration

plugins {
    `maven-publish`
    `java-gradle-plugin`
    alias(libs.plugins.toolkit.versioning)
    alias(libs.plugins.toolkit.publish.maven)
}

// Versioned as Yui is: VERSION in CI, else a development build of the next release, from git.
group = "me.whereareiam.yui"
description = "Builds a plugin of Yui: writes yui-plugin.yml from the build and bundles the plugin's own modules into its jar."

// The plugin runs in Gradle's own JVM, which may be older than the Java 25 Yui and its plugins compile for.
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

// java-gradle-plugin makes the publication of the plugin and of each id's marker; the toolkit adds where they go.
toolkitPublish {
    name.set("pluginMaven")
    includeComponent.set(false)
}

gradlePlugin {
    plugins {
        create("yuiPlugin") {
            id = "me.whereareiam.yui.plugin"
            implementationClass = "me.whereareiam.yui.gradle.YuiPluginBuild"
            displayName = "Yui plugin"
            description = project.description
        }
        create("yuiTexts") {
            id = "me.whereareiam.yui.texts"
            implementationClass = "me.whereareiam.yui.gradle.texts.YuiTexts"
            displayName = "Yui texts"
            description = "Declares texts with Semantica's processor and checks the texts shipped for other locales against them."
        }
    }
}

dependencies {
    // verifyTexts reads and checks a text as Yui does when it starts.
    implementation(libs.configura)
    implementation(libs.semantica.common)
    implementation(libs.semantica.file)
    implementation(libs.semantica.icu)

    testImplementation(gradleTestKit())
    testImplementation(platform(libs.junit.bom))
    testImplementation("org.junit.jupiter:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// The Semantica processor Yui is built with, read by YuiPluginBuild so every plugin declares its texts with it.
val writeYuiLibraries = tasks.register<WriteProperties>("writeYuiLibraries") {
    destinationFile.set(layout.buildDirectory.file("generated/yui-libraries/me/whereareiam/yui/gradle/texts/yui-libraries.properties"))
    property("semantica-processor", libs.semantica.processor.map { "${it.module}:${it.version}" })
}

sourceSets.main {
    resources.srcDir(files(layout.buildDirectory.dir("generated/yui-libraries")).builtBy(writeYuiLibraries))
}

// A test task takes a few minutes at most; one that waits longer hangs, and fails instead of holding the build.
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    timeout.set(Duration.ofMinutes(10))
    // The test plugins compile messages against the Semantica the processor comes from.
    systemProperty("semantica.version", libs.versions.semantica.get())
}
