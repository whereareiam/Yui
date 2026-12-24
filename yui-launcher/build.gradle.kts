import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    id("module-assembly")
    id("packaging-publication")
}

description = "Yui, the modular Discord bot: Yui.jar, which holds Yui's modules and loads its libraries as it starts."

// The jar's Main-Class, at its root beside Spring Boot's loader: Spring Boot's launcher with a class loader Attache can add
// libraries to. With a Main-Class of its own the jar gets Spring Boot's loader from here, not from the Boot plugin.
val loader = sourceSets.create("loader")
val bootLoader = configurations.resolvable("bootLoader") {
    extendsFrom(configurations.getByName("loaderCompileOnly"))
    isTransitive = false
}

// Yui.jar holds Yui's modules and Attache; Attache loads every other library at startup.
dependencies {
    "loaderCompileOnly"(libs.spring.boot.loader)

    implementation(projects.yuiApi)
    implementation(projects.yuiCommon)
    implementation(projects.yuiInstallation)
    implementation(projects.yuiInstallation.installationApi)
    implementation(projects.yuiAdapterCommand)
    implementation(projects.yuiAdapterDatabase)
    implementation(projects.yuiAdapterPlugin)
    implementation(projects.yuiAdapterWeb)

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
    from(loader.output)
    from(bootLoader.map { files -> files.incoming.files.map { zipTree(it) } }) {
        exclude("META-INF/**")
    }
    manifest.attributes("Main-Class" to "me.whereareiam.yui.launcher.YuiJarLauncher")
    archiveFileName.set("Yui.jar")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
}

// Yui.jar is started as the image's build starts it: with --fetch-libraries in an empty folder, nothing but the jar and
// the JDK, so that the launcher's path reaching a library before Attache loaded it fails the build, not the release.
// The libraries it downloads are kept between runs.
val fetchCheck = layout.buildDirectory.dir("fetch-check")
val fetchLibraries = tasks.register<JavaExec>("checkFetchLibraries") {
    group = "verification"
    description = "Starts Yui.jar with --fetch-libraries in an empty folder, with nothing on the class path but the jar."

    val jar = tasks.named<BootJar>("bootJar").flatMap { it.archiveFile }
    inputs.file(jar)
    outputs.file(fetchCheck.map { it.file("fetched") })

    classpath(jar)
    mainClass.set("me.whereareiam.yui.launcher.YuiJarLauncher")
    args("--fetch-libraries")
    workingDir(fetchCheck.map { it.dir("run") })
    systemProperty("attache.library-path", fetchCheck.get().dir("libraries").asFile.absolutePath)

    doFirst {
        val run = fetchCheck.get().dir("run").asFile
        run.deleteRecursively()
        run.mkdirs()
    }
    doLast {
        fetchCheck.get().file("fetched").asFile.writeText("Yui.jar fetched its libraries\n")
    }
}

tasks.named("check") {
    dependsOn(fetchLibraries)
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
    "testPluginJars"(project(":plugins:plugin-links"))
    "testPluginJars"(project(":plugins:plugin-identica"))
    "testPluginJars"(project(":plugins:plugin-feeds"))
    "testPluginJars"(project(":plugins:plugin-feeds:feeds-source:source-github"))
    "testPluginJars"(project(":plugins:plugin-feeds:feeds-source:source-forgejo"))
    "testPluginJars"(project(":plugins:plugin-feeds:feeds-source:source-modrinth"))
    "testPluginJars"(project(":plugins:plugin-feeds:feeds-source:source-rss"))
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
