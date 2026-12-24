package me.whereareiam.yui.identica;

import lombok.Getter;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.message.RecordingDirectNotes;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.panel.InMemoryPanelService;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.api.web.WebhookResponder;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.message.PluginTexts;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.config.IdenticaSettingsProvider;
import me.whereareiam.yui.identica.entity.LoginQuestionEntity;
import me.whereareiam.yui.identica.entity.NetworkNameEntity;
import me.whereareiam.yui.identica.link.LinkSync;
import me.whereareiam.yui.identica.repository.LoginQuestionRepository;
import me.whereareiam.yui.identica.repository.NetworkNameRepository;
import me.whereareiam.yui.links.api.InMemoryLinkService;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.threeten.extra.MutableClock;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Identica as one server runs it: the plugin's own beans on Yui's fakes, called by {@link FakeInstance}s. What Discord
 * and the database keep, the direct messages the waiting questions and the networks' names, outlives {@link #restart}.
 */
@Getter
public final class IdenticaTestbed implements AutoCloseable {
	public static final long MEMBER = 100000000000000001L;
	public static final String ACCOUNT = "5f1c1c1e-7d0a-4a55-9b0a-3f1f6f0c2a11";
	public static final String KEY = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8";
	public static final String ONE_NETWORK = """
			networks:
			  lantern:
			    key: %s
			    channel: minecraft
			""".formatted(KEY);
	/**
	 * The same, with a second network that has no key yet.
	 */
	public static final String TWO_NETWORKS = ONE_NETWORK + "  harbour:\n    key: \"\"\n";

	private final MutableClock clock = MutableClock.of(Instant.ofEpochMilli(1797966000000L), ZoneOffset.UTC);
	private final RecordingDirectNotes notes = new RecordingDirectNotes();
	private final Questions questions = new Questions();
	private final Names names = new Names();
	private final RecordingReplies replies = new RecordingReplies();
	private final InMemoryLinkService links = new InMemoryLinkService();
	private final InMemoryPanelService panels = new InMemoryPanelService();
	private final PluginTexts texts = new PluginTexts(IdenticaPlugin.ID, IdenticaPlugin.class);
	private final MappedAtlas atlas = MappedAtlas.empty()
			.with("minecraft", DiscordKind.CHANNEL, 60);
	private final IdenticaSettings settings;
	private final boolean syncing;

	private ManualScheduler scheduler;
	private AnnotationConfigApplicationContext beans;

	/**
	 * @param settings the content of {@code settings.yml}
	 */
	public IdenticaTestbed(String settings) {
		this(settings, true);
	}

	private IdenticaTestbed(String settings, boolean syncing) {
		this.syncing = syncing;
		this.settings = settings(settings, atlas);
		start();
	}

	public IdenticaTestbed() {
		this(ONE_NETWORK);
	}

	/**
	 * Identica that asks a network for nothing by itself, for tests of what is sent to it.
	 *
	 * @param settings the content of {@code settings.yml}
	 */
	public static IdenticaTestbed quiet(String settings) {
		return new IdenticaTestbed(settings, false);
	}

	/**
	 * @return {@code settings.yml} as Yui reads it
	 */
	public static IdenticaSettings settings(String yaml, Atlas atlas) {
		try {
			return ConfiguraConfiguration.build(ConfigurationType.YAML, () -> atlas).mapper().readValue(yaml, IdenticaSettings.class);
		} catch (IOException malformed) {
			throw new UncheckedIOException(malformed);
		}
	}

	public static byte[] key(String key) {
		return Base64.getUrlDecoder().decode(key);
	}

	/**
	 * Stops Yui and starts it again.
	 */
	public void restart() {
		beans.close();
		start();
	}

	/**
	 * Lets time pass, with what is due in it.
	 */
	public void pass(Duration time) {
		clock.add(time);
		scheduler.runDue();
	}

	public WebhookResponder webhook() {
		return beans.getBean(WebhookResponder.class);
	}

	public <T> T bean(Class<T> type) {
		return beans.getBean(type);
	}

	public FakeInstance instance(String name) {
		return instance("lantern", KEY, name);
	}

	public FakeInstance instance(String network, String key, String name) {
		return new FakeInstance(webhook(), clock, network, key(key), name);
	}

	@Override
	public void close() {
		beans.close();
		texts.close();
	}

	private void start() {
		scheduler = new ManualScheduler(clock);
		beans = new AnnotationConfigApplicationContext();
		beans.registerBean(Clock.class, () -> clock);
		beans.registerBean(ManualScheduler.class, () -> scheduler);
		beans.registerBean(RecordingDirectNotes.class, () -> notes);
		beans.registerBean(RecordingReplies.class, () -> replies);
		beans.registerBean(InMemoryLinkService.class, () -> links);
		beans.registerBean(InMemoryPanelService.class, () -> panels);
		beans.registerBean(TextService.class, texts::getTexts);
		beans.registerBean(Embeds.class, texts::getEmbeds);
		beans.registerBean(Atlas.class, () -> atlas);
		beans.registerBean(IdleInteractionService.class, IdleInteractionService::new);
		beans.registerBean(LoginQuestionRepository.class, () -> questions);
		beans.registerBean(NetworkNameRepository.class, () -> names);
		beans.registerBean(IdenticaSettings.class, () -> settings);

		ClassPathBeanDefinitionScanner scanner = new ClassPathBeanDefinitionScanner(beans);
		scanner.addExcludeFilter(new AssignableTypeFilter(IdenticaSettingsProvider.class));
		// The plugin itself has its tables made, which stand in memory here.
		scanner.addExcludeFilter(new AssignableTypeFilter(IdenticaPlugin.class));
		if (!syncing) scanner.addExcludeFilter(new AssignableTypeFilter(LinkSync.class));
		scanner.scan(IdenticaPlugin.class.getPackageName());
		beans.refresh();
	}

	/**
	 * The table of the networks' names, in memory.
	 */
	public static final class Names extends InMemoryRepository<NetworkNameEntity, String> implements NetworkNameRepository {
		private Names() {
			super(NetworkNameEntity::getNetwork);
		}
	}

	/**
	 * The table of waiting questions, in memory.
	 */
	public static final class Questions extends InMemoryRepository<LoginQuestionEntity, String> implements LoginQuestionRepository {
		private Questions() {
			super(LoginQuestionEntity::getId);
		}

		@Override
		public Optional<LoginQuestionEntity> findByNetworkAndQuestion(String network, String question) {
			return findAll(row -> row.getNetwork().equals(network) && row.getQuestion().equals(question)).stream().findFirst();
		}

		@Override
		public List<LoginQuestionEntity> findByExpiresAtBefore(Instant time) {
			return findAll(row -> row.getExpiresAt().isBefore(time));
		}
	}
}
