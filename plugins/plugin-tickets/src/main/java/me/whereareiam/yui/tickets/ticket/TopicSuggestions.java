package me.whereareiam.yui.tickets.ticket;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.tickets.model.Topic;
import me.whereareiam.yui.tickets.model.Topics;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Suggests a ticket's topic: the first topic, in the file's order, whose {@code suggest} holds for the member and where
 * they ask, with a command or a button or in a message to an agent of Assistant. Each list is bound once for the topics
 * as read, and again when {@code /reload} reads other topics; an unknown condition stops the plugin with the topic's
 * path.
 */
@Component
@RequiredArgsConstructor
public class TopicSuggestions {
	private final @NotNull Conditions conditions;
	private final @NotNull RequirementChecks checks;
	private final @NotNull ObjectProvider<Topics> topics;
	private @Nullable Bound bound;

	/**
	 * Binds the topics as read now, so a mistake in one is found when the plugin starts.
	 */
	public void bind() {
		places();
	}

	/**
	 * @param interaction where the member asks, and who they are
	 * @return the suggested topic's id, empty when none holds
	 */
	public @NotNull CompletableFuture<Optional<String>> suggest(@NotNull Interaction interaction) {
		return suggest(place -> checks.check(place, interaction));
	}

	/**
	 * @param message where the member asks, and who they are: its author
	 * @return the suggested topic's id, empty when none holds
	 */
	public @NotNull CompletableFuture<Optional<String>> suggest(@NotNull Message message) {
		return suggest(place -> checks.check(place, message));
	}

	private CompletableFuture<Optional<String>> suggest(Function<DeferredPlace, CompletableFuture<Verdict>> check) {
		List<Map.Entry<String, CompletableFuture<Verdict>>> checked = places().entrySet().stream()
				.map(place -> Map.entry(place.getKey(), check.apply(place.getValue())))
				.toList();

		return CompletableFuture.allOf(checked.stream().map(Map.Entry::getValue).toArray(CompletableFuture[]::new))
				.thenApply(done -> checked.stream()
						.filter(place -> place.getValue().join().passed())
						.map(Map.Entry::getKey)
						.findFirst());
	}

	@PreDestroy
	synchronized void close() {
		if (bound != null) bound.places().values().forEach(DeferredPlace::close);
		bound = null;
	}

	private synchronized Map<String, DeferredPlace> places() {
		Topics now = topics.getObject();
		if (bound != null && bound.topics() == now) return bound.places();

		Map<String, DeferredPlace> places = new LinkedHashMap<>();
		try {
			for (Map.Entry<String, Topic> topic : now.all().entrySet()) {
				if (!topic.getValue().isSuggested()) continue;

				places.put(topic.getKey(), conditions.deferredPlace("topics.yml at " + topic.getKey() + ".suggest",
						topic.getValue().getSuggest(), PermissionParts.ACTOR, PermissionParts.LOCATION));
			}
		} catch (ConditionException exception) {
			places.values().forEach(DeferredPlace::close);
			throw exception;
		}

		close();
		bound = new Bound(now, places);

		return places;
	}

	private record Bound(Topics topics, Map<String, DeferredPlace> places) {
	}
}
