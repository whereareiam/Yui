plugins {
    alias(libs.plugins.attache)
    id("module-core")
}

dependencies {
    attache(libs.cloud.core)
    attache(libs.cloud.annotations)
    attache(libs.cloud.discord)

    // Checks Yui's own commands, as commands.yml declares them, against their texts.
    testImplementation(projects.yuiCommon)
    testImplementation(libs.bundles.cloud)
    testImplementation(libs.threeten.extra)
}

attache {
    transitive.set(true)
}
