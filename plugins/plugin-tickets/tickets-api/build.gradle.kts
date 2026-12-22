import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
    id("packaging-publication")
}

description = "What other plugins of Yui use of Tickets: what they tell a ticket's helpers about its openers."

extensions.configure<ArchitectureExtension> {
    kind = api
    family = "tickets"
}

dependencies {
    api(projects.yuiApi)
}
