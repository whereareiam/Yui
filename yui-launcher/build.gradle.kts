import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    id("module-assembly")
    id("packaging-publication")
}

description = "Yui, the modular Discord bot: Yui.jar, which holds Yui's modules and loads its libraries as it starts."

// Yui.jar holds Yui's modules and Attache; Attache loads every other library at startup.
dependencies {
    implementation(projects.yuiApi)
    implementation(projects.yuiCommon)
    implementation(projects.yuiAdapterCommand)
    implementation(projects.yuiAdapterDatabase)
    implementation(projects.yuiAdapterPlugin)

    implementation(libs.attache.common)
    implementation(libs.attache.spring)

    // What the adapters load through Attache at runtime, for YuiApplicationTest, which starts Yui with Attache off.
    // The same entries as the adapters' attache(...) lines, until Attache lets an assembly's tests take them.
    testRuntimeOnly(libs.attache.launcher)
    testRuntimeOnly(libs.bundles.cloud)
    testRuntimeOnly(libs.bundles.database)
    testRuntimeOnly(libs.chassis.attache)
    testRuntimeOnly(libs.chassis.common)
    testRuntimeOnly(libs.chassis.spring)
    testRuntimeOnly(libs.spring.boot.data.jpa)
}

tasks.named<BootJar>("bootJar") {
    mainClass.set("me.whereareiam.yui.launcher.YuiLauncher")
    archiveFileName.set("Yui.jar")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
}

// The plugins of this repository, as their jars, for YuiApplicationTest to start in Yui's context.
val testPluginJars = configurations.dependencyScope("testPluginJars")
val testPlugins = configurations.resolvable("testPlugins") {
    extendsFrom(testPluginJars.get())
    isTransitive = false
    attributes.attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
}

dependencies {
    "testPluginJars"(project(":plugins:plugin-onboarding"))
    "testPluginJars"(project(":plugins:plugin-interests"))
    "testPluginJars"(project(":plugins:plugin-tickets"))
    "testPluginJars"(project(":plugins:plugin-rooms"))
}

// Started without YuiLauncher, Yui makes its own library manager, which reaches into the JDK's class loader.
tasks.test {
    jvmArgs("--add-opens=java.base/jdk.internal.loader=ALL-UNNAMED")

    val plugins = testPlugins.map { it.incoming.files }
    inputs.files(plugins)
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-Dyui.test.plugins=" + plugins.get().files.joinToString(File.pathSeparator))
    })
}

// Published as the one jar that is started. It names no dependencies: Attache loads them from the jar's descriptors.
toolkitPublish {
    artifactId.set("yui")
    includeComponent.set(false)

    publication {
        artifact(tasks.named("bootJar"))
    }

    pom {
        name.set("Yui")
    }
}
