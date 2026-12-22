import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
}

description = "What Yui's own modules know of the installation and its servers; no plugin sees it."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "installation"
}

dependencies {
    api(projects.yuiApi)
}
