package me.whereareiam.yui.interests.service;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.type.member.LanguageCondition;
import me.whereareiam.yui.interests.condition.GroupChecks;
import me.whereareiam.yui.interests.condition.PickedCondition;
import me.whereareiam.yui.interests.entity.ItemPickEntity;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.model.Item;
import me.whereareiam.yui.interests.repository.ItemPickRepository;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ItemPicksTest {
	private static final long MEMBER = 42L;

	private final User user = mock(User.class);
	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final RecordingFacts facts = new RecordingFacts();
	private ItemPicks picks;

	@BeforeEach
	void setUp() throws IOException {
		Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		Conditions conditions = new PermissionConfiguration().conditions(configura, List.of(new LanguageCondition()));
		Map<String, Group> files = new LinkedHashMap<>();
		files.put("reasons", group(configura, 10, null, "[]", "development", "oraylen"));
		files.put("software", group(configura, 20, 1, "[ { interests:picked: [development] } ]", "yui", "templify"));
		files.put("german", group(configura, 30, null, "[ { language: de } ]", "stammtisch"));

		ObjectProvider<Groups> groups = provider(new Groups(files));
		GroupChecks checks = new GroupChecks(conditions, new DefaultRequirementChecks(new FixedHomeGuild(guild()), fluctlights), groups);
		picks = new ItemPicks(new Picks(), groups, checks, facts);
		conditions.scope("interests").register(new PickedCondition(picks));
		speaks(DiscordLocale.GERMAN);
	}

	@Test
	void picking_AnnouncesTheChangeAndHoldsTheItemsRoles() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		assertEquals(Set.of("development"), picks.active(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT)), facts.changes());
		assertEquals(new FactRole(RoleRef.of("development"), true, "development"), picks.roles(MEMBER).getFirst());
		assertEquals(new FactRole(RoleRef.of("oraylen"), false, "oraylen"), picks.roles(MEMBER).get(1));
	}

	@Test
	void aGroup_IsShownWhenItsRequiresHolds() {
		assertEquals(List.of("reasons", "german"), picks.shownGroups(MEMBER).join());

		picks.pick(MEMBER, "reasons", List.of("development")).join();

		assertEquals(List.of("reasons", "software", "german"), picks.shownGroups(MEMBER).join());
	}

	@Test
	void picking_KeepsTheOtherGroupsPicksAndAtMostTheGroupsMaximum() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		picks.pick(MEMBER, "software", List.of("yui", "templify")).join();

		assertEquals(Set.of("development", "yui"), picks.active(MEMBER));
	}

	@Test
	void unpickingWhatAGroupFollowsFrom_KeepsItsPicksButTheyCountAsNotPicked() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();
		picks.pick(MEMBER, "software", List.of("yui")).join();

		picks.pick(MEMBER, "reasons", List.of("oraylen")).join();

		assertEquals(Set.of("oraylen"), picks.active(MEMBER));
		assertEquals(Set.of("oraylen", "yui"), picks.picked(MEMBER));
		assertEquals(new FactRole(RoleRef.of("yui"), false, "yui"), picks.roles(MEMBER).get(2));
	}

	@Test
	void anotherFactChanging_HidesTheGroupThatFollowsFromIt() {
		picks.pick(MEMBER, "german", List.of("stammtisch")).join();
		speaks(DiscordLocale.ENGLISH_US);

		picks.refresh(MEMBER).join();

		assertEquals(Set.of(), picks.active(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT), new Changed(MEMBER, ItemPicks.FACT)), facts.changes());
	}

	@Test
	void aGroupShownAgain_CountsItsPicksAgain() {
		picks.pick(MEMBER, "german", List.of("stammtisch")).join();
		speaks(DiscordLocale.ENGLISH_US);
		picks.refresh(MEMBER).join();
		speaks(DiscordLocale.GERMAN);

		picks.refresh(MEMBER).join();

		assertEquals(Set.of("stammtisch"), picks.active(MEMBER));
	}

	@Test
	void pickingTheSameItems_AnnouncesNoChange() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		picks.pick(MEMBER, "reasons", List.of("development")).join();

		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT)), facts.changes());
	}

	@Test
	void forgetting_DropsThePicksAndTheirRoles() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		picks.forget(MEMBER);

		assertEquals(Set.of(), picks.picked(MEMBER));
		assertEquals(new FactRole(RoleRef.of("development"), false, "development"), picks.roles(MEMBER).getFirst());
	}

	private void speaks(DiscordLocale language) {
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(language).build());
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

	private static Group group(Configura configura, int order, Integer max, String requires, String... ids) throws IOException {
		Map<ConfigId, Item> items = new LinkedHashMap<>();
		for (String id : ids) items.put(ConfigId.of(id), new Item(RoleRef.of(id), null));

		return new Group(order, configura.mapper().readValue(requires, Requirements.class), 0, max, items);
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
