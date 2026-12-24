package me.whereareiam.yui.links;

import lombok.Getter;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.Version;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.journey.InMemoryJourneyService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.api.plugin.optional.RunningPlugins;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.message.PluginTexts;
import me.whereareiam.yui.links.api.LinkService;
import me.whereareiam.yui.links.api.LinkSource;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.links.onboarding.LinkStep;
import me.whereareiam.yui.links.onboarding.LinkStepSettings;
import me.whereareiam.yui.onboarding.api.RecordingOnboardingService;
import net.dv8tion.jda.api.entities.Guild;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.threeten.extra.MutableClock;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

/**
 * Links as one server runs it: the plugin's own beans on Yui's fakes, with the sources a test starts.
 */
@Getter
public final class LinksTestbed implements AutoCloseable {
	public static final long MEMBER = 100000000000000001L;
	public static final LinkTarget LANTERN = LinkTarget.of("identica", "lantern");
	public static final LinkTarget HARBOUR = LinkTarget.of("identica", "harbour");
	public static final LinkTarget FORUM = LinkTarget.of("forum", "main");

	private final RecordingFacts facts = new RecordingFacts();
	private final RecordingOnboardingService onboarding = new RecordingOnboardingService();
	private final InMemoryJourneyService journeys = new InMemoryJourneyService();
	private final ManualScheduler scheduler = new ManualScheduler(MutableClock.of(Instant.EPOCH, ZoneOffset.UTC));
	private final PluginTexts texts = new PluginTexts(Links.ID, Links.class);
	private final AnnotationConfigApplicationContext beans = new AnnotationConfigApplicationContext();

	/**
	 * @param step  what Onboarding's settings write with the step, or null while Onboarding does not run
	 * @param guild the server, or null when no test looks at its members
	 */
	public LinksTestbed(String step, Guild guild) {
		beans.registerBean(ManualScheduler.class, () -> scheduler);
		beans.registerBean(RecordingFacts.class, () -> facts);
		beans.registerBean(TextService.class, texts::getTexts);
		beans.registerBean(Embeds.class, texts::getEmbeds);
		beans.registerBean(HomeGuild.class, () -> new FixedHomeGuild(guild));
		beans.registerBean(IdleInteractionService.class, IdleInteractionService::new);
		beans.registerBean(ExtensionDescriptor.class, LinksTestbed::descriptor);
		beans.registerBean(PluginManager.class, () -> new RunningPlugins(step == null ? Set.of() : Set.of("onboarding")));
		if (step != null) {
			onboarding.write(LinkStep.ID, read(step));
			beans.registerBean(RecordingOnboardingService.class, () -> onboarding);
			beans.registerBean(InMemoryJourneyService.class, () -> journeys);
		}

		ClassPathBeanDefinitionScanner scanner = new ClassPathBeanDefinitionScanner(beans);
		scanner.addExcludeFilter(new AssignableTypeFilter(Links.class));
		scanner.scan(Links.class.getPackageName());
		beans.refresh();
	}

	/**
	 * Starts a plugin that brings a source.
	 */
	public FakeSource start(String plugin, String... names) {
		FakeSource source = new FakeSource(names);
		sources().register(plugin, List.of(source));

		return source;
	}

	/**
	 * Stops a plugin that brought a source.
	 */
	public void stop(String plugin) {
		sources().unregister(plugin);
	}

	public LinkService links() {
		return beans.getBean(LinkService.class);
	}

	public <T> T bean(Class<T> type) {
		return beans.getBean(type);
	}

	@Override
	public void close() {
		beans.close();
		texts.close();
	}

	@SuppressWarnings("unchecked")
	private PluginCollection<LinkSource> sources() {
		return beans.getBean(PluginCollection.class);
	}

	private static LinkStepSettings read(String yaml) {
		try {
			return ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty).mapper()
					.readValue(yaml, LinkStepSettings.class);
		} catch (IOException malformed) {
			throw new UncheckedIOException(malformed);
		}
	}

	private static ExtensionDescriptor descriptor() {
		return ExtensionDescriptor.builder()
				.id(Links.ID).name("Links").version(Version.parse("1.0.0")).main(Links.class.getName())
				.dependency(ExtensionDescriptor.Dependency.builder().id("onboarding").optional(true).build())
				.build();
	}
}
