import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    `java-test-fixtures`
    id("module-java")
    id("packaging-publication")
}

description = "What other plugins of Yui use of Links: the accounts they let members link, and who is linked."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "links"
}

dependencies {
    api(projects.yuiApi)
}
