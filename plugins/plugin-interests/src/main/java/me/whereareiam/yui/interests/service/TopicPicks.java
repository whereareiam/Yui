package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.model.FactRole;
import me.whereareiam.yui.api.service.FactRoles;
import me.whereareiam.yui.interests.entity.TopicPickEntity;
import me.whereareiam.yui.interests.model.Topic;
import me.whereareiam.yui.interests.model.Topics;
import me.whereareiam.yui.interests.repository.TopicPickRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Owns the topics each member picked: keeps them in {@code interests_picks}, makes each topic's role follow them
 * through core's {@link FactRoles}, and announces each change as a {@link FactChangedEvent}.
 */
@Component
@RequiredArgsConstructor
public class TopicPicks {
	/**
	 * The fact, as {@link FactChangedEvent} names it.
	 */
	public static final String FACT = "interests:topics";

	private final TopicPickRepository picks;
	private final FactRoles roles;
	private final ObjectProvider<Topics> topics;
	private final Atlas atlas;
	private final ApplicationEventPublisher events;

	/**
	 * @return the ids of the topics the member picked
	 */
	public Set<String> of(long member) {
		return picks.findByUserId(member).stream().map(TopicPickEntity::getTopic).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/**
	 * Makes the member's picks the given topics, of those {@code topics.yml} offers: the others are dropped.
	 */
	public void pick(long member, Collection<String> picked) {
		Set<String> wanted = picked.stream().filter(topics.getObject().all()::containsKey).collect(Collectors.toSet());
		Set<String> had = of(member);
		List<FactRole> holds = new ArrayList<>();
		boolean changed = false;

		for (String topic : had) {
			if (wanted.contains(topic)) continue;

			picks.deleteById(new TopicPickEntity.Key(member, topic));
			hold(topic, false).ifPresent(holds::add);
			changed = true;
		}
		for (String topic : wanted) {
			if (had.contains(topic)) continue;

			picks.save(new TopicPickEntity(member, topic));
			hold(topic, true).ifPresent(holds::add);
			changed = true;
		}

		if (!holds.isEmpty()) roles.hold(member, holds);
		if (changed) events.publishEvent(new FactChangedEvent(member, FACT));
	}

	/**
	 * Gives a member the roles of their picks again, such as one who rejoined.
	 */
	public void restore(long member) {
		List<FactRole> holds = of(member).stream().flatMap(topic -> hold(topic, true).stream()).toList();
		if (!holds.isEmpty()) roles.hold(member, holds);
	}

	/**
	 * Forgets the member's picks and takes their roles.
	 */
	public void forget(long member) {
		pick(member, Set.of());
	}

	private Optional<FactRole> hold(String topic, boolean holds) {
		Topic offered = topics.getObject().all().get(topic);
		if (offered == null || offered.getRole() == null) return Optional.empty();

		return Optional.of(new FactRole(String.valueOf(atlas.id(offered.getRole())), holds, "topic " + topic));
	}
}
