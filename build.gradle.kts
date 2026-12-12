import me.whereareiam.toolkit.shipshape.rule.language.LanguageRules
import me.whereareiam.toolkit.versioning.extension.ToolkitVersioningExtension

plugins {
    base
    // Attache keeps its defaults on the root project, so its modules must share one copy of the plugin.
    alias(libs.plugins.attache) apply false
    alias(libs.plugins.toolkit.shipshape)
    alias(libs.plugins.toolkit.versioning)
    alias(libs.plugins.toolkit.architecture)
}

// VERSION in CI; without it a development build of the next release, worked out from git.
val projectVersion = extensions.getByType<ToolkitVersioningExtension>().resolvedVersion().get()

allprojects {
    group = "me.whereareiam.yui"
    version = projectVersion
}

defaultTasks("build")

// Every module's Java and build files are held to the standard's general rules, a task per subject; `check` runs them.
shipshape {
    packageRoots.add("me.whereareiam.yui")
    wiringAnnotations.add("Bean")
    // A plugin keeps its command, its table and its repository in these, also with a single one.
    roleFolders.addAll("command", "entity", "repository")
    javaRelease = 25

    // Where whatever a plugin's code throws must stay with that plugin, or with its one part, rather than stop Yui.
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.journey.engine.StepHooks",
        "A step's end-of-journey hook is a plugin's code; its failure is logged so the other hooks run and the journey ends")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.service.lifecycle.LifecycleOrchestrator",
        "A lifecycle task, Yui's or a plugin's, that throws as it starts or stops is logged, and the other tasks still run")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.plugin.DefaultPluginRegistrations",
        "A stopping plugin's parts are each undone whatever another throws, so one failure leaves none registered")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.onboarding.journey.JourneyFollowUp",
        "The follow-up runs once a minute on its own thread; a failure is logged so the next minute checks again")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.authority.access.AuthorityWorker",
        "Authority changes Discord on its own thread; a failure is logged, or handed to whoever waits for it, so the next work runs")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.adapter.plugin.PluginLibraries",
        "Chassis' preparation of a plugin's loader declares Exception; whatever it throws names the plugin whose libraries failed")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.adapter.command.executor.ReloadCommand",
        "Each Reloadable, a plugin's configuration among them, is reloaded on its own; one failing must not stop the rest")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.adapter.command.executor.UpdateCheckCommand",
        "An update provider may be a plugin's; whatever it throws ends the deferred reply with an error, not a hang")
}
