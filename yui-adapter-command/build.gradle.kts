plugins {
    id("module-java")
    alias(libs.plugins.attache)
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
    testImplementation(libs.bundles.cloud)
}

attache {
    transitive.set(true)
}
