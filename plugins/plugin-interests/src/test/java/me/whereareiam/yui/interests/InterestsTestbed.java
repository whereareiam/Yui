package me.whereareiam.yui.interests;

import lombok.Getter;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.language.config.LanguagesProvider;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.member.LanguageCondition;
import me.whereareiam.yui.interests.condition.GroupChecks;
import me.whereareiam.yui.interests.condition.PickedCondition;
import me.whereareiam.yui.interests.entity.ItemPickEntity;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.model.Item;
import me.whereareiam.yui.interests.repository.ItemPickRepository;
import me.whereareiam.yui.interests.service.ItemPicks;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Interests' picks without Yui and without Discord, for the tests of what uses them: one member, who speaks German,
 * and three groups. {@code reasons} is asked of everyone, {@code software} once {@code development} is picked, at most
 * one of it and at least one, and {@code german} of those who speak German.
 */
@Getter
public final class InterestsTestbed {
	/**
	 * The member's user id.
	 */
	public static final long MEMBER = 42L;

	private final User user = mock(User.class);
	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final RecordingFacts facts = new RecordingFacts();
	private final ObjectProvider<Groups> groups;
	private final ItemPicks picks;

	public InterestsTestbed() {
		Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(),
				List.of(new LanguageCondition(new LanguagesProvider())));
		Map<String, Group> files = new LinkedHashMap<>();
		files.put("reasons", group(configura, 10, 0, null, "[]", "development", "oraylen"));
		files.put("software", group(configura, 20, 1, 1, "[ { interests:picked: [development] } ]", "yui", "templify"));
		files.put("german", group(configura, 30, 0, null, "[ { language: de } ]", "stammtisch"));

		groups = provider(new Groups(files));
		GroupChecks checks = new GroupChecks(conditions, new DefaultRequirementChecks(new FixedHomeGuild(guild()), fluctlights), groups);
		picks = new ItemPicks(new Picks(), groups, checks, facts);
		conditions.scope("interests").register(new PickedCondition(picks));
		speaks(DiscordLocale.GERMAN);
	}

	/**
	 * Makes the member speak the language, and only it.
	 */
	public void speaks(DiscordLocale language) {
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(language).build());
	}

	/**
	 * @return the member as Yui knows them
	 */
	public Fluctlight member() {
		return fluctlights.get(MEMBER).orElseThrow();
	}

	// The member, in Discord's cache of Yui's guild.
	private Guild guild() {
		when(user.getIdLong()).thenReturn(MEMBER);
		Guild guild = mock(Guild.class);
		Member member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		when(guild.getMemberById(MEMBER)).thenReturn(member);
		when(guild.getMember(user)).thenReturn(member);

		return guild;
	}

	private static Group group(Configura configura, int order, int min, Integer max, String requires, String... ids) {
		Map<ConfigId, Item> items = new LinkedHashMap<>();
		for (String id : ids) items.put(ConfigId.of(id), new Item(RoleRef.of(id), null));

		try {
			return new Group(order, configura.mapper().readValue(requires, Requirements.class), min, max, items);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> ObjectProvider<T> provider(T value) {
		ObjectProvider<T> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(value);

		return provider;
	}

	private static final class Picks extends InMemoryRepository<ItemPickEntity, ItemPickEntity.Key> implements ItemPickRepository {
		private Picks() {
			super(pick -> new ItemPickEntity.Key(pick.getUserId(), pick.getItem()));
		}

		@Override
		public List<ItemPickEntity> findByUserId(Long userId) {
			return findAll(pick -> pick.getUserId().equals(userId));
		}
	}
}
