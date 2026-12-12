package me.whereareiam.yui.common.journey;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.group.JourneyGroupDefinition;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.model.journey.definition.JourneyDefinition;
import me.whereareiam.yui.api.model.journey.definition.descriptor.JourneyGroupDescriptor;
import me.whereareiam.yui.api.model.journey.definition.descriptor.JourneyStepDescriptor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Holds the steps, groups and configurations that Yui and its plugins register for each journey, and assembles a
 * journey's {@link JourneyDefinition} from them when it is asked for, caching it until a registration of the journey
 * changes. What a plugin's context registered goes when the context closes.
 */
@Slf4j
@Component
@SuppressWarnings("unchecked")
public class JourneyDefinitionRegistry {
	private final @NotNull Map<String, JourneyBucket> journeysById = new ConcurrentHashMap<>();
	private final @NotNull Map<ApplicationContext, Set<RegistrationRef>> contextIndex = new ConcurrentHashMap<>();
	private final @NotNull Map<String, JourneyDefinition<Object>> definitionCache = new ConcurrentHashMap<>();

	/**
	 * Registers a step of a journey.
	 *
	 * @param context   the context the step belongs to; the step goes when it closes
	 * @param journeyId the journey the step joins
	 * @param step      the step: its id, code, group (blank for none) and order
	 * @param <S>       journey state type
	 * @throws IllegalStateException when the journey already has another step of the id
	 */
	public <S> void registerStep(
			@NotNull ApplicationContext context,
			@NotNull String journeyId,
			@NotNull JourneyStepDescriptor<S> step
	) {
		String groupId = step.getGroupId() == null ? "" : step.getGroupId().trim();
		JourneyStepDefinition<Object> definition = (JourneyStepDefinition<Object>) step.getDefinition();

		JourneyBucket bucket = journeysById.computeIfAbsent(journeyId, _ -> new JourneyBucket());
		JourneyStepDescriptor<Object> registration = new JourneyStepDescriptor<>(step.getStepId(), definition, groupId, step.getOrder());
		JourneyStepDescriptor<Object> previous = bucket.stepsById.putIfAbsent(step.getStepId(), registration);
		if (previous != null && previous.getDefinition() != definition)
			throw new IllegalStateException("Duplicate journey step: " + key(journeyId, step.getStepId()));

		track(context, new RegistrationRef(journeyId, step.getStepId(), RegistrationType.STEP));
	}

	public <S> void registerGroup(
			@NotNull ApplicationContext context,
			@NotNull String journeyId,
			@NotNull String groupId,
			int order,
			@NotNull JourneyGroupDefinition<S> definition
	) {
		JourneyBucket bucket = journeysById.computeIfAbsent(journeyId, _ -> new JourneyBucket());
		JourneyGroupDefinition<Object> untyped = (JourneyGroupDefinition<Object>) definition;
		JourneyGroupDescriptor<Object> registration = new JourneyGroupDescriptor<>(groupId, order, untyped);
		JourneyGroupDescriptor<Object> previous = bucket.groupsById.putIfAbsent(groupId, registration);
		if (previous != null && previous.getDefinition() != definition)
			throw new IllegalStateException("Duplicate journey group: " + key(journeyId, groupId));

		track(context, new RegistrationRef(journeyId, groupId, RegistrationType.GROUP));
	}

	public void registerConfiguration(
			@NotNull ApplicationContext context,
			@NotNull String journeyId,
			@NotNull JourneyConfigurationDefinition definition
	) {
		JourneyBucket bucket = journeysById.computeIfAbsent(journeyId, _ -> new JourneyBucket());
		synchronized (bucket) {
			JourneyConfigurationDefinition previous = bucket.getConfiguration();
			if (previous != null && previous != definition)
				throw new IllegalStateException("Duplicate journey configuration for journey: " + journeyId);

			if (previous == null) bucket.setConfiguration(definition);
		}

		track(context, new RegistrationRef(journeyId, null, RegistrationType.CONFIGURATION));
	}

	public @NotNull Optional<JourneyDefinition<Object>> get(@Nullable String journeyId) {
		if (journeyId == null || journeyId.isBlank()) return Optional.empty();

		JourneyDefinition<Object> cached = definitionCache.computeIfAbsent(journeyId, this::buildDefinition);
		if (cached.getSteps().isEmpty()) return Optional.empty();

		return Optional.of(cached);
	}

	public @NotNull Collection<JourneyDefinition<Object>> all() {
		return journeysById.keySet().stream()
				.map(this::get)
				.flatMap(Optional::stream)
				.toList();
	}

	/**
	 * @return the journeys whose configuration the context registered
	 */
	public @NotNull Set<String> configuredBy(@NotNull ApplicationContext context) {
		return contextIndex.getOrDefault(context, Set.of()).stream()
				.filter(registration -> registration.type() == RegistrationType.CONFIGURATION)
				.map(RegistrationRef::journeyId)
				.collect(Collectors.toUnmodifiableSet());
	}

	public void unregisterByContext(@NotNull ApplicationContext context) {
		Set<RegistrationRef> registrations = contextIndex.remove(context);
		if (registrations == null) return;

		registrations.forEach(ref -> {
			String id = ref.id();
			RegistrationType type = ref.type();
			if ((type == RegistrationType.STEP || type == RegistrationType.GROUP) && id == null)
				throw new IllegalStateException(type + " registration id cannot be null");

			switch (ref.type()) {
				case STEP -> unregisterStep(ref.journeyId(), id);
				case GROUP -> unregisterGroup(ref.journeyId(), id);
				case CONFIGURATION -> unregisterConfiguration(ref.journeyId());
			}
		});
	}

	private void track(@NotNull ApplicationContext context, @NotNull RegistrationRef registration) {
		contextIndex.computeIfAbsent(context, _ -> ConcurrentHashMap.newKeySet()).add(registration);
		invalidate(registration.journeyId());
	}

	private void unregisterStep(@NotNull String journeyId, @NotNull String stepId) {
		JourneyBucket bucket = journeysById.get(journeyId);
		if (bucket == null) return;

		JourneyStepDescriptor<Object> removed = bucket.stepsById.remove(stepId);
		if (removed == null) return;

		invalidate(journeyId);
		cleanupBucketIfEmpty(journeyId, bucket);
	}

	private void unregisterGroup(@NotNull String journeyId, @NotNull String groupId) {
		JourneyBucket bucket = journeysById.get(journeyId);
		if (bucket == null) return;

		JourneyGroupDescriptor<Object> removed = bucket.groupsById.remove(groupId);
		if (removed == null) return;

		invalidate(journeyId);
		cleanupBucketIfEmpty(journeyId, bucket);
	}

	private void unregisterConfiguration(@NotNull String journeyId) {
		JourneyBucket bucket = journeysById.get(journeyId);
		if (bucket == null) return;

		JourneyConfigurationDefinition removed;
		synchronized (bucket) {
			removed = bucket.getConfiguration();
			bucket.setConfiguration(null);
		}
		if (removed == null) return;

		invalidate(journeyId);
		cleanupBucketIfEmpty(journeyId, bucket);
	}

	private @NotNull JourneyDefinition<Object> buildDefinition(@NotNull String journeyId) {
		JourneyBucket bucket = journeysById.get(journeyId);
		if (bucket == null) return new JourneyDefinition<>(journeyId, List.of(), List.of(), new JourneyConfigurationDefinition() {});

		List<JourneyStepDescriptor<Object>> steps = bucket.stepsById.values().stream()
				.sorted(Comparator
						.comparingInt((JourneyStepDescriptor<Object> step) -> step.getOrder())
						.thenComparing(JourneyStepDescriptor::getStepId))
				.toList();
		List<JourneyGroupDescriptor<Object>> groups = bucket.groupsById.values().stream()
				.sorted(Comparator
						.comparingInt((JourneyGroupDescriptor<Object> group) -> group.getOrder())
						.thenComparing(JourneyGroupDescriptor::getGroupId))
				.toList();

		requireKnownGroups(journeyId, steps, groups);

		JourneyConfigurationDefinition configuration = bucket.getConfiguration() == null
				? new JourneyConfigurationDefinition() {}
				: bucket.getConfiguration();

		return new JourneyDefinition<>(journeyId, steps, groups, configuration);
	}

	private void requireKnownGroups(
			@NotNull String journeyId,
			@NotNull List<JourneyStepDescriptor<Object>> steps,
			@NotNull List<JourneyGroupDescriptor<Object>> groups
	) {
		Set<String> groupIds = groups.stream().map(JourneyGroupDescriptor::getGroupId).collect(Collectors.toSet());
		for (JourneyStepDescriptor<Object> step : steps) {
			String groupId = step.getGroupId();
			if (groupId != null && !groupId.isBlank() && !groupIds.contains(groupId))
				throw new IllegalStateException("Journey step references unknown group: " + key(journeyId, step.getStepId()));
		}
	}

	private @NotNull String key(@NotNull String journeyId, @NotNull String id) {
		return journeyId + ':' + id;
	}

	private void invalidate(@NotNull String journeyId) {
		definitionCache.remove(journeyId);
		log.debug("Invalidated journey definition cache for {}", journeyId);
	}

	private void cleanupBucketIfEmpty(@NotNull String journeyId, @NotNull JourneyBucket bucket) {
		if (!bucket.stepsById.isEmpty()) return;
		if (!bucket.groupsById.isEmpty()) return;
		if (bucket.getConfiguration() != null) return;

		journeysById.remove(journeyId, bucket);
	}

	private static final class JourneyBucket {
		private final @NotNull Map<String, JourneyStepDescriptor<Object>> stepsById = new ConcurrentHashMap<>();
		private final @NotNull Map<String, JourneyGroupDescriptor<Object>> groupsById = new ConcurrentHashMap<>();

		@Getter
		@Setter
		private @Nullable JourneyConfigurationDefinition configuration;
	}

	private record RegistrationRef(@NotNull String journeyId, @Nullable String id, @NotNull RegistrationType type) {
	}

	private enum RegistrationType {
		STEP,
		GROUP,
		CONFIGURATION
	}
}
