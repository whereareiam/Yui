package me.whereareiam.yui.common.journey.position;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.session.store.JourneySessionStore;
import me.whereareiam.yui.api.journey.session.store.JourneySessionStoreRegistry;
import me.whereareiam.yui.api.model.journey.definition.JourneyDefinition;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import me.whereareiam.yui.common.conversation.DefaultConversationService;
import me.whereareiam.yui.common.journey.JourneyDefinitionRegistry;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Starts the journeys that ran when Yui stopped, where each stood. At startup, once every plugin is attached, it asks
 * each journey's configuration to rebuild the journey from its position, starts it again at its step, and then closes
 * the kept conversations nobody took up. A plugin attached later gets its journeys back the same way, and a plugin
 * that stops has its journeys put aside: gone from memory, their positions kept for its return.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JourneyResumption implements LifecycleTask {
	private static final EnumSet<JourneyStatus> EVERY = EnumSet.allOf(JourneyStatus.class);

	private final @NotNull JourneyPositions positions;
	private final @NotNull JourneyDefinitionRegistry definitions;
	private final @NotNull JourneyService journeys;
	private final @NotNull JourneySessionStoreRegistry stores;
	private final @NotNull DefaultConversationService conversations;
	private final @NotNull Registry<LifecycleTask> lifecycleRegistry;
	private volatile boolean started;

	@PostConstruct
	public void registerSelf() {
		lifecycleRegistry.register(this);
	}

	@Override
	public @NotNull String getName() {
		return "RESUME_JOURNEYS";
	}

	@Override
	public @NotNull Collection<String> getDependencies() {
		return List.of("INIT_PLUGINS");
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		started = true;
		List<JourneyPosition> waiting = positions.all();

		return resume(waiting).thenCompose(ignored -> {
			int kept = positions.all().size();
			if (!waiting.isEmpty())
				log.info("[Journeys] {} journeys ran before the restart: {} carry on, {} could not be rebuilt",
						waiting.size(), kept, waiting.size() - kept);

			return conversations.closeUnclaimed();
		});
	}

	/**
	 * A plugin attached after startup: the journeys it configures come back.
	 */
	public void attached(@NotNull Collection<String> journeyIds) {
		if (!started) return;

		resume(positions.all().stream().filter(position -> journeyIds.contains(position.getJourneyId())).toList());
	}

	/**
	 * A plugin stopped: the journeys it configures leave memory without ending, and keep their positions.
	 */
	public void suspend(@NotNull Collection<String> journeyIds) {
		for (JourneySessionStore store : stores.all())
			for (String journeyId : journeyIds) {
				List<String> running = store.findAll(journeyId, EVERY).stream().map(JourneySession::getId).toList();
				if (!running.isEmpty())
					log.info("[Journeys] Put aside {} running {} journeys until their plugin is back", running.size(), journeyId);
				running.forEach(store::delete);
			}
	}

	private CompletableFuture<Void> resume(List<JourneyPosition> waiting) {
		return CompletableFuture.allOf(waiting.stream().map(this::resume).toArray(CompletableFuture[]::new));
	}

	private CompletableFuture<Void> resume(JourneyPosition position) {
		JourneyDefinition<Object> definition = definitions.get(position.getJourneyId()).orElse(null);
		if (definition == null) return CompletableFuture.completedFuture(null);
		if (journeys.find(position.getJourneyId(), position.getParticipantId(), EVERY, Object.class).isPresent())
			return CompletableFuture.completedFuture(null);

		return definition.getConfiguration().resume(position)
				.thenAccept(request -> request.ifPresentOrElse(
						found -> journeys.start(found.resumedFrom(position)),
						() -> {
							log.info("[Journeys] The {} journey of {} cannot be rebuilt and ends",
									position.getJourneyId(), position.getParticipantId());
							positions.remove(position.getJourneyId(), position.getParticipantId());
						}))
				.exceptionally(failure -> {
					log.warn("[Journeys] Could not resume the journey {} of {}: {}",
							position.getJourneyId(), position.getParticipantId(), failure.getMessage());
					return null;
				});
	}
}
