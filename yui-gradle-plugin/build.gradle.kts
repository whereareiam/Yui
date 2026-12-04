plugins {
    `java-gradle-plugin`
    `maven-publish`
}

group = "me.whereareiam.yui"
version = providers.gradleProperty("yuiVersion").orElse("dev").get()
description = "Builds a plugin of Yui: writes yui-plugin.yml from the build and bundles the plugin's own modules into its jar."

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

gradlePlugin {
    plugins {
        create("yuiPlugin") {
            id = "me.whereareiam.yui.plugin"
            implementationClass = "me.whereareiam.yui.gradle.YuiPluginBuild"
            displayName = "Yui plugin"
            description = project.description
        }
    }
}

dependencies {
    testImplementation(gradleTestKit())
    testImplementation(platform("org.junit:junit-bom:6.0.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// The Semantica processor Yui is built with, read by YuiPluginBuild so every plugin declares its texts with it.
val writeYuiLibraries = tasks.register<WriteProperties>("writeYuiLibraries") {
    destinationFile.set(layout.buildDirectory.file("generated/yui-libraries/me/whereareiam/yui/gradle/yui-libraries.properties"))
    property("semantica-processor", libs.semantica.processor.map { "${it.module}:${it.version}" })
}

sourceSets.main {
    resources.srcDir(files(layout.buildDirectory.dir("generated/yui-libraries")).builtBy(writeYuiLibraries))
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // The test plugins compile messages against the Semantica the processor comes from.
    systemProperty("semantica.version", libs.versions.semantica.get())
}
