package me.whereareiam.yui.common.journey.session;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Decides which store keeps a new journey session, and remembers which store holds a session once it is known, so a
 * session is looked up in its own store first.
 */
@Component
@RequiredArgsConstructor
public class JourneyStoreRouting {
	private static final @NotNull String IN_MEMORY = "in-memory";

	private final @NotNull Environment environment;
	private final @NotNull Map<String, String> sessionRoutes = new ConcurrentHashMap<>();

	public @NotNull String resolveStoreId(
			@NotNull String journeyId,
			@Nullable String requestStore,
			@NotNull JourneyConfigurationDefinition configuration
	) {
		return Stream.<Supplier<String>>of(
						() -> requestStore,
						() -> environment.getProperty("journey.store.overrides." + journeyId),
						configuration::sessionStore,
						() -> environment.getProperty("journey.store.default")
				)
				.map(Supplier::get)
				.filter(store -> store != null && !store.isBlank())
				.findFirst()
				.orElse(IN_MEMORY);
	}

	public @Nullable String getStoreId(@Nullable String sessionId) {
		if (sessionId == null || sessionId.isBlank()) return null;

		return sessionRoutes.get(sessionId);
	}

	public void bind(@NotNull String sessionId, @NotNull String storeId) {
		sessionRoutes.put(sessionId, storeId);
	}

	public void unbind(@NotNull String sessionId) {
		sessionRoutes.remove(sessionId);
	}
}
