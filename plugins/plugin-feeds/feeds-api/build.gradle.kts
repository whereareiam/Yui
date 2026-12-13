import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
    id("packaging-publication")
}

description = "What Feeds' sources use of Feeds: the events they hand it to post."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "feeds"
}

dependencies {
    api(projects.yuiApi)
}
