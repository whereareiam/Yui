plugins {
    alias(libs.plugins.attache)
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Forgejo for Feeds: the webhooks of a Forgejo instance, of a repository, an organisation or the whole instance, as events Feeds posts."

dependencies {
    bundled(projects.plugins.pluginFeeds.feedsSource.sourceCommon)

    compileOnly(projects.plugins.pluginFeeds.feedsApi)

    attache(libs.jackson.databind)

    testImplementation(projects.plugins.pluginFeeds.feedsApi)
    testImplementation(projects.plugins.pluginFeeds.feedsSource.sourceCommon)
    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.jackson.databind)
}

// Published, and put into plugins/, as plugin-feeds-forgejo: the folder names its place among Feeds' sources, the jar says whose
// plugin it is beside the others.
base {
    archivesName.set("plugin-feeds-forgejo")
}

toolkitPublish {
    artifactId.set("plugin-feeds-forgejo")
}

yuiPlugin {
    id.set("feeds-forgejo")
    main.set("me.whereareiam.yui.feeds.source.forgejo.ForgejoFeed")
    dependencies.add("feeds")
    updates.set("GITHUB:whereareiam/Yui")
}

attache {
    transitive.set(true)
}
