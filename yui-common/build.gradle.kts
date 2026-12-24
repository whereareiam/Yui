plugins {
    `java-test-fixtures`
    id("module-core")
    id("packaging-publication")
}

description = "Yui's standard implementation of its API. A plugin never compiles against it; its tests may start Yui's own services with it."

dependencies {
    // A plugin's own beans, told apart from those its dependencies hand it; Yui's plugin adapter loads it at runtime.
    compileOnly(libs.chassis.spring)

    testFixturesImplementation(testFixtures(projects.yuiApi))

    testImplementation(libs.chassis.spring)
    testImplementation(libs.spring.tx)
    testImplementation(libs.threeten.extra)
}

// The test fixtures are for the tests of Yui's own plugins: a plugin elsewhere tests on the API's fakes alone.
val javaComponent = components["java"] as AdhocComponentWithVariants
listOf("testFixturesApiElements", "testFixturesRuntimeElements").forEach { variant ->
    javaComponent.withVariantsFromConfiguration(configurations[variant]) { skip() }
}

toolkitPublish {
    artifactId.set("common")

    pom {
        name.set("Yui Common")
    }
}
