import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
    id("packaging-publication")
}

description = "What other plugins of Yui use of Posts: keeping messages of their own posted."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "posts"
}

dependencies {
    api(projects.yuiApi)
}
