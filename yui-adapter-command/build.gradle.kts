plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    compileOnly(projects.yuiApi)

    attache(libs.cloud.core)
    attache(libs.cloud.annotations)
    attache(libs.cloud.cooldown)
    attache(libs.cloud.discord)

    testImplementation(projects.yuiApi)
    // Checks Yui's own commands, as commands.yml declares them, against their texts.
    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.bundles.cloud)
    testImplementation(libs.threeten.extra)
}

attache {
    transitive.set(true)
}
