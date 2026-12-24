plugins {
    id("module-core")
}

description = "What the servers of one Yui share: its connection to Discord, its settings, which servers it serves and their contexts."

dependencies {
    testImplementation(projects.yuiCommon)
    testImplementation(libs.threeten.extra)
}
