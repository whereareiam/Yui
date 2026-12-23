import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
}

description = "Plays written conversations with a server's agents and real models, to try how they answer. Not published."

extensions.configure<ArchitectureExtension> {
    kind = assembly
}

dependencies {
    implementation(projects.plugins.pluginAssistant)
    implementation(projects.plugins.pluginAssistant.assistantApi)
    implementation(projects.yuiApi)
    implementation(projects.yuiCommon)
    implementation(testFixtures(projects.yuiApi))
    implementation(libs.bundles.parley)
    implementation(libs.langchain4j.anthropic)
    implementation(platform(libs.parley.bom))
    implementation(libs.spring.boot.data.jpa)
    implementation(libs.spring.boot.test)
    implementation(libs.threeten.extra)

    testImplementation(libs.parley.testing)
}

// Talks to real models, which costs tokens: only a person starts it, no build and no workflow does. It runs on the tests'
// classpath, which holds the libraries Yui loads at runtime.
tasks.register<JavaExec>("conversations") {
    group = "verification"
    description = "Plays conversations with a server's agents: --args=\"config=... conversations=... tokens=...\"."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("me.whereareiam.yui.assistant.conversation.PlayConversations")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    standardInput = System.`in`
}
