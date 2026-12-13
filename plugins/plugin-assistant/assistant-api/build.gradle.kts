import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    `java-test-fixtures`
    id("module-java")
    id("packaging-publication")
}

description = "What other plugins of Yui use of Assistant: tools of their own that its agents may call."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "assistant"
}

dependencies {
    api(projects.yuiApi)
}

// The test fixtures are fakes of the API for the tests of Yui's own plugins' tools, not a part of what is published.
val javaComponent = components["java"] as AdhocComponentWithVariants
javaComponent.withVariantsFromConfiguration(configurations["testFixturesApiElements"]) { skip() }
javaComponent.withVariantsFromConfiguration(configurations["testFixturesRuntimeElements"]) { skip() }
