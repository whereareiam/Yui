import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
}

// A part of Yui itself, which only the launcher puts together with the others. They share the contracts of the
// installation, which no plugin sees.
extensions.configure<ArchitectureExtension> {
    kind = implementation
    family = "installation"
}

dependencies {
    compileOnly(project(":yui-api"))
    compileOnly(project(":yui-installation:installation-api"))

    testImplementation(project(":yui-api"))
    testImplementation(project(":yui-installation:installation-api"))
    testImplementation(testFixtures(project(":yui-api")))
}
