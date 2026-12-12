plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Posts for Yui: messages Yui keeps posted from files, such as the rules, and /embed to post one as Yui."

dependencies {
    bundled(projects.plugins.pluginPosts.postsApi)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.spring.boot.data.jpa)
}

yuiPlugin {
    id.set("posts")
    main.set("me.whereareiam.yui.posts.Posts")
    exports.add("me.whereareiam.yui.posts.api")
    updates.set("GITHUB:whereareiam/Yui")
}
