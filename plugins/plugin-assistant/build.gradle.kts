plugins {
    alias(libs.plugins.attache)
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Assistant for Yui: AI agents that answer in help channels from given knowledge and talk in chat channels."

dependencies {
    bundled(projects.plugins.pluginAssistant.assistantApi)

    attache(libs.bundles.parley)
    attache(platform(libs.parley.bom))

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.bundles.parley)
    testImplementation(platform(libs.parley.bom))
    testImplementation(libs.parley.testing)
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.threeten.extra)
}

yuiPlugin {
    id.set("assistant")
    main.set("me.whereareiam.yui.assistant.Assistant")
    exports.add("me.whereareiam.yui.assistant.api")
    updates.set("GITHUB:whereareiam/Yui")
}

attache {
    transitive.set(true)
    repository("https://registry.whereareiam.me/maven/packages")
}
