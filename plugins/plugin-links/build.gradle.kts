plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Links for Yui: who linked an account through another plugin, for roles, channels and a step of onboarding."

dependencies {
    compileOnly(projects.plugins.pluginOnboarding.onboardingApi)

    bundled(projects.plugins.pluginLinks.linksApi)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.plugins.pluginOnboarding.onboardingApi))
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(testFixtures(projects.yuiCommon))
    testImplementation(libs.threeten.extra)
}

yuiPlugin {
    id.set("links")
    main.set("me.whereareiam.yui.links.Links")
    exports.add("me.whereareiam.yui.links.api")
    optionalDependencies.add("onboarding")
    updates.set("GITHUB:whereareiam/Yui")
}
