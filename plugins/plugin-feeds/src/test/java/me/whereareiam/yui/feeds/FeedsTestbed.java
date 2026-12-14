package me.whereareiam.yui.feeds;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.Getter;
import me.whereareiam.conditia.ConditionScope;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.deadline.InMemoryDeadlines;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.condition.ProjectCondition;
import me.whereareiam.yui.feeds.condition.SenderCondition;
import me.whereareiam.yui.feeds.condition.SourceCondition;
import me.whereareiam.yui.feeds.condition.VisibilityCondition;
import me.whereareiam.yui.feeds.digest.DigestPosting;
import me.whereareiam.yui.feeds.digest.DigestView;
import me.whereareiam.yui.feeds.digest.Digests;
import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import me.whereareiam.yui.feeds.model.FeedRoutes;
import me.whereareiam.yui.feeds.model.FeedSettings;
import me.whereareiam.yui.feeds.model.RouteSettings;
import me.whereareiam.yui.feeds.post.AnnouncementView;
import me.whereareiam.yui.feeds.post.EventView;
import me.whereareiam.yui.feeds.post.FeedPosts;
import me.whereareiam.yui.feeds.repository.DigestEntryRepository;
import me.whereareiam.yui.feeds.route.FeedRouter;
import me.whereareiam.yui.feeds.route.Routes;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.threeten.extra.MutableClock;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Feeds as it runs, from one file of {@code routes/}: its routes bound with its conditions to an Atlas that knows the
 * channels {@code announcements} (10), {@code development} (20) and {@code news} (30) and the role {@code identica}
 * (40), and Discord's channels recording the posts sent to them.
 */
@Getter
public final class FeedsTestbed {
	public static final long ANNOUNCEMENTS = 10;
	public static final long DEVELOPMENT = 20;
	public static final long NEWS = 30;
	public static final long IDENTICA = 40;

	private final MutableClock clock = MutableClock.of(Instant.parse("2026-12-13T10:00:00Z"), ZoneOffset.UTC);
	private final ManualScheduler scheduler = new ManualScheduler(clock);
	private final InMemoryDeadlines deadlines = new InMemoryDeadlines();
	private final Entries entries = new Entries();
	private final Map<Long, List<MessageCreateData>> sent = new HashMap<>();
	private final Routes routes;
	private final FeedRouter router;
	private final DigestPosting digestPosting;

	/**
	 * @param routes the content of a file in {@code routes/}
	 */
	public FeedsTestbed(String routes) {
		MappedAtlas atlas = MappedAtlas.empty()
				.with("announcements", DiscordKind.CHANNEL, ANNOUNCEMENTS)
				.with("development", DiscordKind.CHANNEL, DEVELOPMENT)
				.with("news", DiscordKind.CHANNEL, NEWS)
				.with("identica", DiscordKind.ROLE, IDENTICA);
		Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> atlas);
		Conditions conditions = new PermissionConfiguration().conditions(configura, clock, List.of());
		ConditionScope scope = conditions.scope("feeds");
		List.of(new SourceCondition(), new ProjectCondition(), new SenderCondition(), new VisibilityCondition()).forEach(scope::register);

		FeedPosts posts = new FeedPosts(discord(), new EventView(new KeyTextService(), new PlainEmbeds()),
				new AnnouncementView(new KeyTextService()));
		this.routes = new Routes(provider(new FeedRoutes(Map.of("main", read(configura, routes)))), conditions, atlas);
		this.routes.start();

		Digests digests = new Digests(entries, deadlines, clock);
		router = new FeedRouter(provider(new FeedSettings()), this.routes, scheduler, posts, digests);
		digestPosting = new DigestPosting(entries, this.routes, new DigestView(new KeyTextService(), new PlainEmbeds()), posts);
	}

	/**
	 * Hands Feeds an event and runs its routing.
	 */
	public void publish(FeedEvent event) {
		router.publish(event);
		scheduler.runDue();
	}

	/**
	 * @param channel a channel's id
	 * @return the posts sent to it, oldest first
	 */
	public List<MessageCreateData> posts(long channel) {
		return sent.getOrDefault(channel, List.of());
	}

	/**
	 * @param channel a channel's id
	 * @return the titles of the embeds sent to it, oldest first
	 */
	public List<String> titles(long channel) {
		return posts(channel).stream().flatMap(post -> post.getEmbeds().stream()).map(MessageEmbed::getTitle).toList();
	}

	/**
	 * @return whether any post was sent anywhere
	 */
	public boolean postedNothing() {
		return sent.isEmpty();
	}

	/**
	 * @return an event of a public project {@code whereareiam/Yui} at GitHub, sent by {@code asuna}
	 */
	public static FeedEvent.FeedEventBuilder event(EventKind kind, @Nullable EventAction action) {
		return FeedEvent.builder()
				.source("github")
				.kind(kind)
				.action(action)
				.project(project("whereareiam/Yui", Visibility.PUBLIC))
				.sender("asuna")
				.title("Add feeds")
				.reference("#42")
				.url("https://github.com/whereareiam/Yui/pull/42");
	}

	/**
	 * @return a project at GitHub
	 */
	public static FeedProject project(String name, Visibility visibility) {
		return FeedProject.builder().name(name).url("https://github.com/" + name).visibility(visibility).build();
	}

	private JDA discord() {
		JDA jda = mock(JDA.class);
		for (long id : List.of(ANNOUNCEMENTS, DEVELOPMENT, NEWS)) {
			GuildMessageChannel channel = mock(GuildMessageChannel.class);
			when(channel.sendMessage(any(MessageCreateData.class))).thenAnswer(invocation -> {
				sent.computeIfAbsent(id, ignored -> new ArrayList<>()).add(invocation.getArgument(0));

				return mock(MessageCreateAction.class);
			});
			when(jda.getChannelById(GuildMessageChannel.class, id)).thenReturn(channel);
		}

		return jda;
	}

	private static Map<String, RouteSettings> read(Configura configura, String routes) {
		try {
			return configura.mapper().readValue(routes, new TypeReference<LinkedHashMap<String, RouteSettings>>() {});
		} catch (IOException malformed) {
			throw new UncheckedIOException(malformed);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> ObjectProvider<T> provider(T value) {
		ObjectProvider<T> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(value);

		return provider;
	}

	/**
	 * The digests' entries, in memory.
	 */
	public static final class Entries extends InMemoryRepository<DigestEntryEntity, String> implements DigestEntryRepository {
		private Entries() {
			super(DigestEntryEntity::getId);
		}

		@Override
		public List<DigestEntryEntity> findByRouteOrderByReceivedAtAsc(String route) {
			return findAll(entry -> route.equals(entry.getRoute())).stream()
					.sorted(Comparator.comparing(DigestEntryEntity::getReceivedAt))
					.toList();
		}

		@Override
		public void deleteAll(Iterable<? extends DigestEntryEntity> entries) {
			entries.forEach(this::delete);
		}
	}
}
