package me.whereareiam.yui.feeds;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.Getter;
import me.whereareiam.conditia.ConditionScope;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.deadline.InMemoryDeadlines;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.message.PluginTexts;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSender;
import me.whereareiam.yui.feeds.api.model.FeedSource;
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
import me.whereareiam.yui.feeds.post.ChannelWebhooks;
import me.whereareiam.yui.feeds.post.EventEmbeds;
import me.whereareiam.yui.feeds.post.FeedEmbeds;
import me.whereareiam.yui.feeds.post.FeedPosts;
import me.whereareiam.yui.feeds.repository.DigestEntryRepository;
import me.whereareiam.yui.feeds.route.FeedRouter;
import me.whereareiam.yui.feeds.route.Routes;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.Webhook;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import net.dv8tion.jda.api.requests.restaction.WebhookAction;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageCreateAction;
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
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Feeds as it runs, from one file of {@code routes/}: its routes bound with its conditions to an Atlas that knows the
 * channels {@code announcements} (10), {@code development} (20) and {@code news} (30) and the role {@code identica}
 * (40), and Discord's channels recording the posts sent to them, as Yui or through its webhook as a service.
 */
@Getter
public final class FeedsTestbed {
	public static final long ANNOUNCEMENTS = 10;
	public static final long DEVELOPMENT = 20;
	public static final long NEWS = 30;
	public static final long IDENTICA = 40;
	/**
	 * GitHub, the source of {@link #event}.
	 */
	public static final FeedSource GITHUB = FeedSource.builder().key("github").name("GitHub").icon("https://github.test/logo.png").build();
	/**
	 * Yui's and Feeds' texts and embeds, in English, shared by every testbed.
	 */
	public static final PluginTexts TEXTS = new PluginTexts(Feeds.ID, Feeds.class, new FeedEmbeds());

	private final MutableClock clock = MutableClock.of(Instant.parse("2026-12-13T10:00:00Z"), ZoneOffset.UTC);
	private final ManualScheduler scheduler = new ManualScheduler(clock);
	private final InMemoryDeadlines deadlines = new InMemoryDeadlines();
	private final Entries entries = new Entries();
	private final Map<Long, List<MessageCreateData>> sent = new HashMap<>();
	private final Map<Long, List<String>> authors = new HashMap<>();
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

		EventEmbeds events = new EventEmbeds(TEXTS.getEmbeds());
		DigestView digestView = new DigestView(TEXTS.getEmbeds());
		AnnouncementView announcements = new AnnouncementView(new KeyTextService());
		FeedPosts posts = new FeedPosts(new FixedHomeGuild(discord()), events, announcements, new ChannelWebhooks());
		this.routes = new Routes(provider(new FeedRoutes(Map.of("main", read(configura, routes)))), conditions, atlas, events, digestView);
		this.routes.start();

		Digests digests = new Digests(entries, deadlines, clock);
		router = new FeedRouter(provider(new FeedSettings()), this.routes, scheduler, posts, digests);
		digestPosting = new DigestPosting(entries, this.routes, digestView, posts);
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
	 * @return whom each post sent to it shows as its author, oldest first: {@code Yui} or the service's name
	 */
	public List<String> authors(long channel) {
		return authors.getOrDefault(channel, List.of());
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
				.source(GITHUB)
				.kind(kind)
				.action(action)
				.project(project("whereareiam/Yui", Visibility.PUBLIC))
				.sender(sender("asuna"))
				.title("Add feeds")
				.reference("#42")
				.url("https://github.com/whereareiam/Yui/pull/42");
	}

	/**
	 * @return someone at GitHub, with their profile and picture
	 */
	public static FeedSender sender(String name) {
		return FeedSender.builder().name(name).url("https://github.com/" + name).avatar("https://avatars.example/" + name).build();
	}

	/**
	 * @return a project at GitHub
	 */
	public static FeedProject project(String name, Visibility visibility) {
		return FeedProject.builder().name(name).url("https://github.com/" + name).visibility(visibility).build();
	}

	private Guild discord() {
		Guild server = mock(Guild.class);
		JDA jda = mock(JDA.class);
		SelfUser self = mock(SelfUser.class);
		when(jda.getSelfUser()).thenReturn(self);
		for (long id : List.of(ANNOUNCEMENTS, DEVELOPMENT, NEWS)) {
			TextChannel channel = mock(TextChannel.class);
			when(channel.getIdLong()).thenReturn(id);
			when(channel.getJDA()).thenReturn(jda);
			when(channel.sendMessage(any(MessageCreateData.class))).thenAnswer(invocation -> {
				record(id, invocation.getArgument(0), "Yui");

				return mock(MessageCreateAction.class);
			});
			webhook(channel, id);
			when(server.getChannelById(GuildMessageChannel.class, id)).thenReturn(channel);
		}

		return server;
	}

	// The channel has no webhook until Yui makes one, which then records what is sent through it under its name.
	@SuppressWarnings("unchecked")
	private void webhook(TextChannel channel, long id) {
		Guild guild = mock(Guild.class);
		SelfMember member = mock(SelfMember.class);
		when(channel.getGuild()).thenReturn(guild);
		when(guild.getSelfMember()).thenReturn(member);
		when(member.hasPermission(channel, Permission.MANAGE_WEBHOOKS)).thenReturn(true);

		RestAction<List<Webhook>> none = mock(RestAction.class);
		when(none.submit()).thenReturn(CompletableFuture.completedFuture(List.of()));
		when(channel.retrieveWebhooks()).thenReturn(none);

		Webhook webhook = mock(Webhook.class);
		WebhookAction making = mock(WebhookAction.class, RETURNS_SELF);
		when(making.submit()).thenReturn(CompletableFuture.completedFuture(webhook));
		when(channel.createWebhook(anyString())).thenReturn(making);

		when(webhook.sendMessage(any(MessageCreateData.class))).thenAnswer(invocation -> {
			String[] name = new String[1];
			WebhookMessageCreateAction<?> sending = mock(WebhookMessageCreateAction.class, RETURNS_SELF);
			when(sending.setUsername(anyString())).thenAnswer(named -> {
				name[0] = named.getArgument(0);
				return sending;
			});
			when(sending.submit()).thenAnswer(submitted -> {
				record(id, invocation.getArgument(0), name[0]);
				return CompletableFuture.completedFuture(null);
			});

			return sending;
		});
	}

	private void record(long channel, MessageCreateData post, String author) {
		sent.computeIfAbsent(channel, ignored -> new ArrayList<>()).add(post);
		authors.computeIfAbsent(channel, ignored -> new ArrayList<>()).add(author);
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
