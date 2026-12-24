import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    `java-test-fixtures`
    id("module-java")
    id("packaging-publication")
}

description = "What other plugins of Yui use of Onboarding."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "onboarding"
}

dependencies {
    api(projects.yuiApi)
}
