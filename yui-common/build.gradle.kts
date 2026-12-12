plugins {
    id("module-java")
    id("packaging-publication")
}

description = "Yui's standard implementation of its API. A plugin never compiles against it; its tests may start Yui's own services with it."

dependencies {
    compileOnly(projects.yuiApi)
    // A plugin's own beans, told apart from those its dependencies hand it; Yui's plugin adapter loads it at runtime.
    compileOnly(libs.chassis.spring)

    testImplementation(projects.yuiApi)
    testImplementation(testFixtures(projects.yuiApi))
    testImplementation(libs.chassis.spring)
    testImplementation(libs.spring.tx)
    testImplementation(libs.threeten.extra)
}

toolkitPublish {
    artifactId.set("common")

    pom {
        name.set("Yui Common")
    }
}
