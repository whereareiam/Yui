import me.whereareiam.toolkit.versioning.extension.ToolkitVersioningExtension

plugins {
    base
    alias(libs.plugins.toolkit.architecture)
    alias(libs.plugins.toolkit.versioning)
    // Attache keeps its defaults on the root project, so its modules must share one copy of the plugin.
    alias(libs.plugins.attache) apply false
}

// VERSION in CI; without it a development build of the next release, worked out from git.
val projectVersion = extensions.getByType<ToolkitVersioningExtension>().resolvedVersion().get()

allprojects {
    group = "me.whereareiam.yui"
    version = projectVersion
}

defaultTasks("build")
