package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.interests.entity.TopicPickEntity;
import me.whereareiam.yui.interests.model.Topics;
import me.whereareiam.yui.interests.repository.TopicPickRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Owns the topics each member picked: keeps them in {@code interests_picks} and answers Yui, as a {@link FactSource},
 * that a member holds the role of each topic they picked and not of the others.
 */
@Component
@RequiredArgsConstructor
public class TopicPicks implements FactSource {
	/**
	 * The fact, as {@link me.whereareiam.yui.api.event.FactChangedEvent} names it.
	 */
	public static final String FACT = "interests:topics";

	private final TopicPickRepository picks;
	private final Facts facts;
	private final ObjectProvider<Topics> topics;

	/**
	 * @return the ids of the topics the member picked
	 */
	public Set<String> of(long member) {
		return picks.findByUserId(member).stream().map(TopicPickEntity::getTopic).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/**
	 * Makes the member's picks the given topics, of those {@code topics.yml} offers: the others are dropped. A change
	 * is announced, which makes the roles follow.
	 */
	public void pick(long member, Collection<String> picked) {
		Set<String> wanted = picked.stream().filter(topics.getObject().all()::containsKey).collect(Collectors.toSet());
		if (store(member, wanted)) facts.changed(member, this);
	}

	@Override
	public @NotNull String fact() {
		return FACT;
	}

	@Override
	public @NotNull List<FactRole> roles(long member) {
		Set<String> picked = of(member);

		return topics.getObject().all().entrySet().stream()
				.filter(topic -> topic.getValue().getRole() != null)
				.map(topic -> new FactRole(topic.getValue().getRole(), picked.contains(topic.getKey()), topic.getKey()))
				.toList();
	}

	@Override
	public void forget(long member) {
		store(member, Set.of());
	}

	// Makes the stored picks the wanted ones; whether that changed any.
	private boolean store(long member, Set<String> wanted) {
		Set<String> had = of(member);
		had.stream().filter(topic -> !wanted.contains(topic)).forEach(topic -> picks.deleteById(new TopicPickEntity.Key(member, topic)));
		wanted.stream().filter(topic -> !had.contains(topic)).forEach(topic -> picks.save(new TopicPickEntity(member, topic)));

		return !had.equals(wanted);
	}
}
