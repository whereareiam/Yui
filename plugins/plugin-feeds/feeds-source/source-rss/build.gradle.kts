plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "RSS for Feeds: the new entries of RSS and Atom news feeds, polled, as entries Feeds posts."

dependencies {
    bundled(projects.plugins.pluginFeeds.feedsSource.sourceCommon)

    compileOnly(projects.plugins.pluginFeeds.feedsApi)

    testImplementation(projects.plugins.pluginFeeds.feedsApi)
    testImplementation(projects.plugins.pluginFeeds.feedsSource.sourceCommon)
    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.threeten.extra)
}

// Published, and put into plugins/, as plugin-feeds-rss: the folder names its place among Feeds' sources, the jar says whose
// plugin it is beside the others.
base {
    archivesName.set("plugin-feeds-rss")
}

toolkitPublish {
    artifactId.set("plugin-feeds-rss")
}

yuiPlugin {
    id.set("feeds-rss")
    main.set("me.whereareiam.yui.feeds.source.rss.RssFeed")
    dependencies.add("feeds")
    updates.set("GITHUB:whereareiam/Yui")
}

