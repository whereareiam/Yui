import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
}

description = "What Feeds' sources share: checking a webhook's signature, reading JSON and fetching what they poll."

extensions.configure<ArchitectureExtension> {
    kind = implementation
    family = "feeds"
}

dependencies {
    compileOnly(projects.yuiApi)
    compileOnly(libs.jackson.databind)

    testImplementation(projects.yuiApi)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.jackson.databind)
}
