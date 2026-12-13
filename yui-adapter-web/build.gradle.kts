plugins {
    id("module-java")
}

description = "Yui's web endpoint on the JDK's own HTTP server: the webhooks plugins receive."

dependencies {
    compileOnly(projects.yuiApi)

    testImplementation(projects.yuiApi)
    testImplementation(projects.yuiCommon)
    testImplementation(testFixtures(projects.yuiApi))
}
