import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    id("module-assembly")
}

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

// Started without YuiLauncher, Yui makes its own library manager, which reaches into the JDK's class loader.
tasks.test {
    jvmArgs("--add-opens=java.base/jdk.internal.loader=ALL-UNNAMED")
}
