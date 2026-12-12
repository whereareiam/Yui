plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Onboarding for Yui: a new member picks their languages and gets the verified role."

dependencies {
    bundled(projects.plugins.pluginOnboarding.onboardingApi)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.spring.boot.data.jpa)
}

yuiPlugin {
    id.set("onboarding")
    main.set("me.whereareiam.yui.onboarding.Onboarding")
    exports.add("me.whereareiam.yui.onboarding.api")
    updates.set("GITHUB:whereareiam/Yui")
}
