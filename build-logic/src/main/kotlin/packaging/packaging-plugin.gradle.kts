plugins {
    id("packaging-publication")
}

// A plugin of Yui is published as the one jar that goes into plugins/. It names no dependencies: Yui provides its
// API, and the plugin's libraries are in the jar's own descriptor, which Attache reads.
toolkitPublish {
    includeComponent.set(false)

    publication {
        artifact(tasks.named("jar"))
    }
}
