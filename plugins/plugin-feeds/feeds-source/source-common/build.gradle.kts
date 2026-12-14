import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
}

description = "What Feeds' sources share: checking a webhook's signature, reading JSON, fetching what they poll and finding the release before one."

extensions.configure<ArchitectureExtension> {
    kind = implementation
    family = "feeds"
}

dependencies {
    compileOnly(projects.yuiApi)
    compileOnly(projects.plugins.pluginFeeds.feedsApi)
    compileOnly(libs.jackson.databind)

    testImplementation(projects.yuiApi)
    testImplementation(projects.plugins.pluginFeeds.feedsApi)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.jackson.databind)
}
