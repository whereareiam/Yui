plugins {
    id("module-core")
}

description = "Yui's web endpoint on the JDK's own HTTP server: the webhooks plugins receive."

dependencies {
    testImplementation(projects.yuiCommon)
}
