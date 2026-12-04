rootProject.name = "yui-gradle-plugin"

dependencyResolutionManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }

    // Yui's own catalog: the plugins this builds get the Semantica processor of the Yui they are built against.
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}
