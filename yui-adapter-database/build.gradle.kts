plugins {
    alias(libs.plugins.attache)
    id("module-core")
}

dependencies {
    attache(libs.bundles.database)
    attache(libs.spring.boot.data.jpa)

    testImplementation(projects.yuiCommon)
    testImplementation(libs.bundles.database)
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.mariadb)
    testImplementation(libs.testcontainers.postgres)
}

attache {
    transitive.set(true)
}
