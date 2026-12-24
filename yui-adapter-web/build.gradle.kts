plugins {
    id("module-core")
}

description = "Yui's web endpoint on the JDK's own HTTP server: the webhooks plugins receive and answer."

dependencies {
    testImplementation(projects.yuiCommon)
}
