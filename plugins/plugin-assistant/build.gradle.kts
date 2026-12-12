plugins {
    alias(libs.plugins.attache)
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Assistant for Yui: AI agents that answer in help channels from given knowledge and talk in chat channels."

dependencies {
    attache(libs.bundles.parley)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.bundles.parley)
    testImplementation(libs.parley.testing)
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.threeten.extra)
}

yuiPlugin {
    id.set("assistant")
    main.set("me.whereareiam.yui.assistant.Assistant")
    updates.set("GITHUB:whereareiam/Yui")
}

attache {
    transitive.set(true)
    repository("https://registry.whereareiam.me/maven/packages")
}
