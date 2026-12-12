package me.whereareiam.yui.interests.service;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.api.service.HeldFactRoles.Held;
import me.whereareiam.yui.interests.entity.TopicPickEntity;
import me.whereareiam.yui.interests.model.Topic;
import me.whereareiam.yui.interests.model.Topics;
import me.whereareiam.yui.interests.repository.TopicPickRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TopicPicksTest {
	private static final long MEMBER = 42L;

	private Picks repository;
	private HeldFactRoles roles;
	private TopicPicks picks;
	private List<Object> published;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		repository = new Picks();
		roles = new HeldFactRoles();
		Topics topics = new Topics(Map.of("development", new Topic(RoleRef.of("1")), "minecraft", new Topic(RoleRef.of("2"))));
		ObjectProvider<Topics> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(topics);

		published = new ArrayList<>();

		picks = new TopicPicks(repository, roles, provider, MappedAtlas.empty(), published::add);
	}

	@Test
	void picking_GivesTheNewAndTakesTheDroppedRoles() {
		repository.save(new TopicPickEntity(MEMBER, "minecraft"));

		picks.pick(MEMBER, List.of("development"));

		assertEquals(Set.of("development"), picks.of(MEMBER));
		assertEquals(List.of(
				new Held(MEMBER, "2", false, "topic minecraft"),
				new Held(MEMBER, "1", true, "topic development")
		), roles.holds());
		assertEquals(List.of(new FactChangedEvent(MEMBER, TopicPicks.FACT)), published);
	}

	@Test
	void pickingTheSameTopics_AnnouncesNoChange() {
		repository.save(new TopicPickEntity(MEMBER, "development"));

		picks.pick(MEMBER, List.of("development"));

		assertEquals(List.of(), published);
	}

	@Test
	void aTopicTheFileDoesNotOffer_IsNotKept() {
		picks.pick(MEMBER, List.of("cooking"));

		assertEquals(Set.of(), picks.of(MEMBER));
		assertEquals(List.of(), roles.holds());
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
