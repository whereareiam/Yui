plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Interests for Yui: members pick what they are here for in groups, in onboarding and with /interests, and get their roles."

dependencies {
    compileOnly(projects.plugins.pluginOnboarding.onboardingApi)

    testImplementation(projects.yuiCommon)
    testImplementation(projects.plugins.pluginOnboarding.onboardingApi)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.spring.boot.data.jpa)
}

yuiPlugin {
    id.set("interests")
    main.set("me.whereareiam.yui.interests.Interests")
    dependencies.add("onboarding")
    updates.set("GITHUB:whereareiam/Yui")
}
