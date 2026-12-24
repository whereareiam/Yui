plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Identica for Yui: members link their Minecraft accounts, confirm logins, block and reset their password."

dependencies {
    compileOnly(projects.plugins.pluginLinks.linksApi)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.plugins.pluginLinks.linksApi))
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(testFixtures(projects.yuiCommon))
    testImplementation(libs.spring.boot.data.jpa)
    testImplementation(libs.threeten.extra)
}

yuiPlugin {
    id.set("identica")
    main.set("me.whereareiam.yui.identica.IdenticaPlugin")
    dependencies.add("links")
    updates.set("GITHUB:whereareiam/Yui")
}
