package me.whereareiam.yui.interests.service;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.interests.entity.TopicPickEntity;
import me.whereareiam.yui.interests.model.Topic;
import me.whereareiam.yui.interests.model.Topics;
import me.whereareiam.yui.interests.repository.TopicPickRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TopicPicksTest {
	private static final long MEMBER = 42L;
	private static final RoleRef DEVELOPMENT = RoleRef.of("1");
	private static final RoleRef MINECRAFT = RoleRef.of("2");

	private Picks repository;
	private RecordingFacts facts;
	private TopicPicks picks;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		repository = new Picks();
		facts = new RecordingFacts();
		Map<String, Topic> offered = new LinkedHashMap<>();
		offered.put("development", new Topic(DEVELOPMENT));
		offered.put("minecraft", new Topic(MINECRAFT));
		offered.put("cooking", new Topic(null));
		ObjectProvider<Topics> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(new Topics(offered));

		picks = new TopicPicks(repository, facts, provider);
	}

	@Test
	void picking_KeepsThePicksAndAnnouncesTheChange() {
		repository.save(new TopicPickEntity(MEMBER, "minecraft"));

		picks.pick(MEMBER, List.of("development"));

		assertEquals(Set.of("development"), picks.of(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, TopicPicks.FACT)), facts.changes());
	}

	@Test
	void pickingTheSameTopics_AnnouncesNoChange() {
		repository.save(new TopicPickEntity(MEMBER, "development"));

		picks.pick(MEMBER, List.of("development"));

		assertEquals(List.of(), facts.changes());
	}

	@Test
	void aTopicTheFileDoesNotOffer_IsNotKept() {
		picks.pick(MEMBER, List.of("gardening"));

		assertEquals(Set.of(), picks.of(MEMBER));
		assertEquals(List.of(), facts.changes());
	}

	@Test
	void roles_HoldThePickedTopicsAndNotTheOthers() {
		repository.save(new TopicPickEntity(MEMBER, "development"));

		assertEquals(List.of(
				new FactRole(DEVELOPMENT, true, "development"),
				new FactRole(MINECRAFT, false, "minecraft")
		), picks.roles(MEMBER));
	}

	@Test
	void forgetting_DropsThePicksWithoutAnnouncing() {
		repository.save(new TopicPickEntity(MEMBER, "development"));

		picks.forget(MEMBER);

		assertEquals(Set.of(), picks.of(MEMBER));
		assertEquals(List.of(), facts.changes());
	}

	@Test
	void ofAMember_AreTheirStoredPicks() {
		repository.save(new TopicPickEntity(MEMBER, "development"));

		assertEquals(Set.of("development"), picks.of(MEMBER));
	}

	private static final class Picks extends InMemoryRepository<TopicPickEntity, TopicPickEntity.Key> implements TopicPickRepository {
		private Picks() {
			super(pick -> new TopicPickEntity.Key(pick.getUserId(), pick.getTopic()));
		}

		@Override
		public List<TopicPickEntity> findByUserId(Long userId) {
			return findAll(pick -> pick.getUserId().equals(userId));
		}
	}
}
