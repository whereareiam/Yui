plugins {
    id("me.whereareiam.yui.plugin")
    id("module-plugin")
    id("packaging-plugin")
}

description = "Tickets for Yui: members open a private thread with a topic's helpers, who answer, claim, move and close it."

dependencies {
    compileOnly(projects.plugins.pluginAssistant.assistantApi)

    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(testFixtures(projects.plugins.pluginAssistant.assistantApi))
    testImplementation(libs.spring.boot.data.jpa)
}

yuiPlugin {
    id.set("tickets")
    main.set("me.whereareiam.yui.tickets.Tickets")
    optionalDependencies.add("assistant")
    updates.set("GITHUB:whereareiam/Yui")
}
