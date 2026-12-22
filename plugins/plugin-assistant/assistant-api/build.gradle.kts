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
