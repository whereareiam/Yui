import me.whereareiam.toolkit.shipshape.api.RuleCategory
import me.whereareiam.toolkit.shipshape.api.RuleContext
import me.whereareiam.toolkit.shipshape.api.SourceRule
import me.whereareiam.toolkit.shipshape.api.exemption.ExemptionKind
import me.whereareiam.toolkit.shipshape.api.exemption.ExemptionPlace
import me.whereareiam.toolkit.shipshape.api.java.JavaSource
import me.whereareiam.toolkit.shipshape.api.java.JavaSources
import me.whereareiam.toolkit.shipshape.api.report.Breach
import me.whereareiam.toolkit.shipshape.api.type.Enforcement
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

// A bean never registers itself (AGENTS.md): Yui collects lifecycle tasks and Reloadables by their type, in its own
// context and, through a plugin part, in each plugin's, and fills a plugin's PluginCollection with the beans of the
// plugins that depend on it. So only a PluginPart calls register or unregister on a Registry, Yui's ReloadableRegistry
// among them, or on a PluginCollection; any other class that does registers itself or stands in for a part.
object SelfRegistrationRule : SourceRule {
    val REGISTERS_ITSELF = ExemptionKind("registersItself")

    private val REGISTRY_FIELD = Regex("""\b(?:(?:Registry|PluginCollection)(?:<[\w.?]+>)?|ReloadableRegistry)\s+(\w+)\s*[;,)=]""")
    private val PART = Regex("""\bimplements\s+(?:[\w.<>]+\s*,\s*)*PluginPart\b""")

    override val id = "self-registration"
    override val category = RuleCategory("registration", "Yui collects beans by their type; none registers itself")
    override val enforcement = Enforcement.FAILS
    override val exemptions = setOf(REGISTERS_ITSELF)

    override fun check(sources: JavaSources, context: RuleContext): List<Breach> =
        sources.all.filter { it.main && !PART.containsMatchIn(it.code) }.flatMap(::breaches)

    private fun breaches(source: JavaSource): List<Breach> =
        REGISTRY_FIELD.findAll(source.code).map { it.groupValues[1] }.toSet()
            .flatMap { registry -> source.find(Regex("""\b$registry\s*\.\s*(?:un)?register\s*\(""")) }
            .map { found ->
                Breach(
                    source.path,
                    found.line,
                    "${source.typeName} registers itself in a Registry or a PluginCollection; Yui collects a bean by its type, " +
                        "and only a PluginPart registers what a plugin brings, or ${REGISTERS_ITSELF.declaration(source.qualifiedName)}",
                    ExemptionPlace(REGISTERS_ITSELF, source.qualifiedName)
                )
            }
}

// Chassis hands a dependency's exported beans down into its dependents' contexts, so a part that took every bean of a
// type from a plugin's context would register a dependency's beans for the dependent and take them away when the
// dependent stops. A PluginPart takes a plugin's beans only through OwnBeans.of.
object OwnBeansRule : SourceRule {
    private val PART = Regex("""\bimplements\s+(?:[\w.<>]+\s*,\s*)*PluginPart\b""")
    private val ALL_BEANS = Regex("""\.\s*(?:getBeansOfType|getBeansWithAnnotation|getBeanNamesForType)\s*\(""")

    override val id = "own-beans"
    override val category = RuleCategory("registration", "Yui collects beans by their type; none registers itself")
    override val enforcement = Enforcement.FAILS
    override val exemptions = emptySet<ExemptionKind>()

    override fun check(sources: JavaSources, context: RuleContext): List<Breach> =
        sources.all.filter { it.main && PART.containsMatchIn(it.code) }.flatMap { source ->
            source.find(ALL_BEANS).map { found ->
                Breach(
                    source.path,
                    found.line,
                    "${source.typeName} takes beans of a plugin's context directly, its dependencies' among them; a PluginPart " +
                        "takes the plugin's own through OwnBeans.of"
                )
            }
        }
}

// Yui has one connection for every server it is in: a listener attached to it hears them all, those of a server too that
// it knows nothing of, and a channel looked up through it may be another server's. A server's listeners attach to
// ServerEvents, which hands them their own server's events, and its channels and roles are looked up in HomeGuild.
object ServerEventsRule : SourceRule {
    val HEARS_EVERY_SERVER = ExemptionKind("hearsEveryServer")

    private val ATTACHES = Regex("""\baddEventListener\b""")

    // A direct message is a channel of no server, so it alone is found through the connection, as a MessageChannel.
    private val FINDS = Regex("""\bjda(?:\.|::)get(?:\w+ChannelById|CategoryById|RoleById|ChannelById\s*\(\s*(?!MessageChannel\b))""")

    override val id = "server-events"
    override val category = RuleCategory("servers", "What happens in one server stays there")
    override val enforcement = Enforcement.FAILS
    override val exemptions = setOf(HEARS_EVERY_SERVER)

    override fun check(sources: JavaSources, context: RuleContext): List<Breach> =
        sources.all.filter { it.main }.flatMap { source -> listeners(source) + lookups(source) }

    private fun listeners(source: JavaSource): List<Breach> = source.find(ATTACHES).map { found ->
        Breach(
            source.path,
            found.line,
            "${source.typeName} attaches a listener to Yui's connection, where it hears every server; a listener is a " +
                "bean, which Yui attaches to its server's events, or ${HEARS_EVERY_SERVER.declaration(source.qualifiedName)}",
            ExemptionPlace(HEARS_EVERY_SERVER, source.qualifiedName)
        )
    }

    private fun lookups(source: JavaSource): List<Breach> = source.find(FINDS).map { found ->
        Breach(
            source.path,
            found.line,
            "${source.typeName} looks up a channel or role in every server Yui is in, where an id may name another server's; " +
                "look it up in HomeGuild"
        )
    }
}

// Every module's Java and build files are held to the standard's general rules, a task per subject; `check` runs them.
shipshape {
    packageRoots.add("me.whereareiam.yui")
    wiringAnnotations.add("Bean")
    // A plugin keeps its command, its table and its repository in these, also with a single one.
    roleFolders.addAll("command", "entity", "repository")
    javaRelease = 25

    exemptionKind(SelfRegistrationRule.REGISTERS_ITSELF)
    source(SelfRegistrationRule)
    source(OwnBeansRule)
    exemptionKind(ServerEventsRule.HEARS_EVERY_SERVER)
    source(ServerEventsRule)

    exempt(ServerEventsRule.HEARS_EVERY_SERVER, "me.whereareiam.yui.common.server.ServerEvents",
        "It is what tells the events of one server from the others'")
    exempt(ServerEventsRule.HEARS_EVERY_SERVER, "me.whereareiam.yui.installation.server.ServersTask",
        "It opens and closes the servers' spaces as Yui is invited and removed")

    // Where whatever a plugin's code throws must stay with that plugin, or with its one part, rather than stop Yui.
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.journey.engine.StepHooks",
        "A step's end-of-journey hook is a plugin's code; its failure is logged so the other hooks run and the journey ends")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.service.lifecycle.LifecycleOrchestrator",
        "A lifecycle task, Yui's or a plugin's, that throws as it starts or stops is logged, and the other tasks still run")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.fact.FactSources",
        "A fact source may be a plugin's; what it throws is logged so the other sources, and the change that asked, go on")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.plugin.DefaultPluginRegistrations",
        "A stopping plugin's parts are each undone whatever another throws, so one failure leaves none registered")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.plugin.part.EventsPart",
        "An event's listeners are a plugin's code; what one throws is logged so Yui and the other plugins go on, unless it may veto")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.scheduler.TimedJob",
        "Every job and piece of work of the scheduler, Yui's or a plugin's, runs guarded; a failure is logged so the thread and the job's next run go on")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.scheduler.DefaultScheduler",
        "Submitted work hands its failure, whatever it is, to whoever waits for it before the scheduler logs it")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.adapter.web.WebhookExchange",
        "A webhook handler is a plugin's code; whatever it throws is answered with 500 and logged, so its service may send again")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.installation.server.RunningServers",
        "One server that cannot start, for whatever reason, must not keep the others from running")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.common.service.lifecycle.DefaultReloads",
        "Each Reloadable, a plugin's configuration among them, is reloaded on its own; one failing must not stop the rest")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.yui.adapter.command.executor.UpdateCheckCommand",
        "An update provider may be a plugin's; whatever it throws ends the deferred reply with an error, not a hang")
}
