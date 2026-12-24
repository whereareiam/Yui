plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Feeds for Yui: posts what happens at GitHub, Forgejo, Modrinth and news feeds into channels, by routes set once."

dependencies {
    bundled(projects.plugins.pluginFeeds.feedsApi)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(testFixtures(projects.yuiCommon))
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.threeten.extra)
}

yuiPlugin {
    id.set("feeds")
    main.set("me.whereareiam.yui.feeds.Feeds")
    exports.add("me.whereareiam.yui.feeds.api")
    updates.set("GITHUB:whereareiam/Yui")
}
