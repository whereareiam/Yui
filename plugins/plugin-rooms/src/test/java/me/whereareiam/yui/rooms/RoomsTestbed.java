package me.whereareiam.yui.rooms;

import lombok.Getter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.conversation.InMemoryVoiceConversation;
import me.whereareiam.yui.api.deadline.prompt.InMemoryPrompts;
import me.whereareiam.yui.api.language.NativeLanguageNames;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.InMemoryPanelService;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.rooms.channel.RoomDoors;
import me.whereareiam.yui.rooms.channel.RoomEntries;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.departure.LeavingPrompt;
import me.whereareiam.yui.rooms.departure.RoomDepartures;
import me.whereareiam.yui.rooms.entity.BarredMemberEntity;
import me.whereareiam.yui.rooms.entity.LastSetupEntity;
import me.whereareiam.yui.rooms.entity.PresetEntity;
import me.whereareiam.yui.rooms.entity.RoomEntity;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.panel.RoomNotices;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.panel.RoomView;
import me.whereareiam.yui.rooms.persistence.RoomStore;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import me.whereareiam.yui.rooms.repository.BarredMemberRepository;
import me.whereareiam.yui.rooms.repository.LastSetupRepository;
import me.whereareiam.yui.rooms.repository.PresetRepository;
import me.whereareiam.yui.rooms.repository.RoomRepository;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomOpening;
import me.whereareiam.yui.rooms.room.RoomOptions;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import me.whereareiam.yui.rooms.room.RoomService;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Rooms without Yui and without Discord, for the tests of its classes: its tables in memory, its rooms' conversations
 * held by {@link InMemoryConversationService} in one voice channel, {@link #ROOM}, its panels by
 * {@link InMemoryPanelService} and its prompts by {@link InMemoryPrompts}, every text its key, at a fixed time.
 */
@Getter
public final class RoomsTestbed {
	/**
	 * The voice channel every room is held in, by id.
	 */
	public static final long ROOM = 50L;

	/**
	 * The category it is in, by id; everyone sees it unless a test says otherwise.
	 */
	public static final long CATEGORY = 60L;

	/**
	 * When everything happens.
	 */
	public static final Instant NOON = Instant.parse("2026-12-13T12:00:00Z");

	private final VoiceChannel channel = mock(VoiceChannel.class);
	private final KeyTextService texts = new KeyTextService();
	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));
	private final InMemoryConversationService conversations = new InMemoryConversationService(channel);
	private final InMemoryPanelService panels = new InMemoryPanelService();
	private final InMemoryPrompts prompts = new InMemoryPrompts();
	private final SetupStore setups = new SetupStore(new LastSetups(), new Presets());
	private final RoomRegistry registry = new RoomRegistry(conversations, store());
	private final RecordingChannelAccess access = new RecordingChannelAccess();
	private final Guild guild = mock(Guild.class);
	private final RoomEntries entries = new RoomEntries(access, new FixedHomeGuild(guild));
	private final RoomTexts words = new RoomTexts(texts, new NativeLanguageNames(), new FixedHomeGuild(null));
	private final RoomOptions options = new RoomOptions(entries, words);
	private final RoomView view;
	private final RoomPanel panel;
	private final LeavingPrompt leaving;
	private final RoomService rooms;
	private final RoomDepartures departures;
	private final RoomOpening opening;

	/**
	 * @param settings Rooms' {@code rooms.yml}
	 */
	public RoomsTestbed(@NotNull RoomSettings settings) {
		ObjectProvider<RoomSettings> file = provider(RoomSettings.class, settings);
		MessageCreateAction sent = mock(MessageCreateAction.class);
		when(sent.submit()).thenReturn(new CompletableFuture<>());
		when(channel.sendMessage(anyString())).thenReturn(sent);
		when(channel.getIdLong()).thenReturn(ROOM);
		when(channel.getParentCategoryIdLong()).thenReturn(CATEGORY);
		when(guild.getChannelById(VoiceChannel.class, ROOM)).thenReturn(channel);
		category(new AccessEntry(AccessLevel.READ, Requirements.none(), null, null));

		view = new RoomView(file, texts, new PlainEmbeds(), words);
		panel = new RoomPanel(panels, registry, view, setups, file);
		leaving = new LeavingPrompt(prompts, texts, words, file, Clock.fixed(NOON, ZoneOffset.UTC));
		rooms = new RoomService(conversations, registry, entries, words, setups, panel, new RoomNotices(texts), leaving);
		departures = new RoomDepartures(registry, rooms, leaving, file);
		opening = new RoomOpening(conversations, registry, options, rooms, setups,
				new RoomDoors(file, MappedAtlas.empty(), new FixedHomeGuild(null)), file);
	}

	public RoomsTestbed() {
		this(RoomSettings.builder().build());
	}

	/**
	 * Says who sees the category the rooms are in.
	 *
	 * @param seeing its access entries
	 */
	public void category(@NotNull AccessEntry... seeing) {
		access.keep(CATEGORY, "channels.categories.rooms.access", List.of(seeing));
	}

	/**
	 * Opens a member's room, as a door or {@code /room} would.
	 *
	 * @param owner the member, by user id
	 * @param setup what it opens with
	 * @return the room
	 */
	public @NotNull Room open(long owner, @NotNull Setup setup) {
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(owner);

		return opening.open(member, setup).join();
	}

	/**
	 * @param room a room
	 * @return its voice conversation, held in memory
	 */
	public static @NotNull InMemoryVoiceConversation voice(@NotNull Room room) {
		return (InMemoryVoiceConversation) room.getConversation();
	}

	/**
	 * @param room a room
	 * @return the room as it is now
	 */
	public @NotNull Room now(@NotNull Room room) {
		return registry.at(room.channel()).orElseThrow();
	}

	/**
	 * @param member a member's user id
	 * @return them, reading English
	 */
	public static @NotNull Fluctlight member(long member) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(member);

		return Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();
	}

	/**
	 * @return Rooms' store of open rooms, its tables in memory
	 */
	public static @NotNull RoomStore store() {
		return new RoomStore(new RoomRows(), new Barred());
	}

	/**
	 * @return a provider that always gives the value
	 */
	public static <T> @NotNull ObjectProvider<T> provider(@NotNull Class<T> type, @NotNull T value) {
		return new StaticListableBeanFactory(Map.of(type.getSimpleName(), value)).getBeanProvider(type);
	}

	private static final class RoomRows extends InMemoryRepository<RoomEntity, Long> implements RoomRepository {
		private RoomRows() {
			super(RoomEntity::getChannelId);
		}
	}

	private static final class Barred extends InMemoryRepository<BarredMemberEntity, BarredMemberEntity.Key>
			implements BarredMemberRepository {
		private Barred() {
			super(member -> new BarredMemberEntity.Key(member.getChannelId(), member.getUserId()));
		}

		@Override
		public void deleteByChannelId(Long channelId) {
			findAll(member -> member.getChannelId().equals(channelId)).forEach(this::delete);
		}
	}

	private static final class LastSetups extends InMemoryRepository<LastSetupEntity, Long> implements LastSetupRepository {
		private LastSetups() {
			super(LastSetupEntity::getUserId);
		}
	}

	private static final class Presets extends InMemoryRepository<PresetEntity, PresetEntity.Key> implements PresetRepository {
		private Presets() {
			super(preset -> new PresetEntity.Key(preset.getUserId(), preset.getPreset()));
		}

		@Override
		public List<PresetEntity> findByUserIdOrderByPreset(Long userId) {
			return findAll(preset -> preset.getUserId().equals(userId)).stream()
					.sorted(Comparator.comparing(PresetEntity::getPreset))
					.toList();
		}
	}
}
