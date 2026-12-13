plugins {
    alias(libs.plugins.attache)
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Modrinth for Feeds: the new versions of Modrinth projects, polled, as releases Feeds posts."

dependencies {
    bundled(projects.plugins.pluginFeeds.feedsSource.sourceCommon)

    compileOnly(projects.plugins.pluginFeeds.feedsApi)

    attache(libs.jackson.databind)

    testImplementation(projects.plugins.pluginFeeds.feedsApi)
    testImplementation(projects.plugins.pluginFeeds.feedsSource.sourceCommon)
    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.jackson.databind)
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.threeten.extra)
}

// Published, and put into plugins/, as plugin-feeds-modrinth: the folder names its place among Feeds' sources, the jar says whose
// plugin it is beside the others.
base {
    archivesName.set("plugin-feeds-modrinth")
}

toolkitPublish {
    artifactId.set("plugin-feeds-modrinth")
}

yuiPlugin {
    id.set("feeds-modrinth")
    main.set("me.whereareiam.yui.feeds.source.modrinth.ModrinthFeed")
    dependencies.add("feeds")
    updates.set("GITHUB:whereareiam/Yui")
}

attache {
    transitive.set(true)
}
