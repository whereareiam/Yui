package me.whereareiam.yui.interests.service;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.api.service.HeldFactRoles.Held;
import me.whereareiam.yui.interests.entity.TopicPickEntity;
import me.whereareiam.yui.interests.model.Topic;
import me.whereareiam.yui.interests.model.Topics;
import me.whereareiam.yui.interests.repository.InMemoryTopicPickRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TopicPicksTest {
	private static final long MEMBER = 42L;

	private InMemoryTopicPickRepository repository;
	private HeldFactRoles roles;
	private TopicPicks picks;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		repository = new InMemoryTopicPickRepository();
		roles = new HeldFactRoles();
		Topics topics = new Topics(Map.of("development", new Topic(RoleRef.of("1")), "minecraft", new Topic(RoleRef.of("2"))));
		ObjectProvider<Topics> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(topics);

		picks = new TopicPicks(repository, roles, provider, MappedAtlas.empty());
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
}
