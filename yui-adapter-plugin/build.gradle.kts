plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    compileOnly(projects.yuiApi)

    attache(libs.attache.launcher)
    attache(libs.chassis.attache)
    attache(libs.chassis.common)
    attache(libs.chassis.spring)

    testImplementation(projects.yuiApi)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.attache.launcher)
    testImplementation(libs.chassis.attache)
    testImplementation(libs.chassis.common)
    testImplementation(libs.chassis.spring)
    testImplementation(libs.chassis.testing)
}

attache {
    transitive.set(true)
}
