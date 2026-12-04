plugins {
    id("module-java")
}

dependencies {
    compileOnly(projects.yuiApi)

    testImplementation(projects.yuiApi)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.spring.tx)
    testImplementation(libs.threeten.extra)
}
