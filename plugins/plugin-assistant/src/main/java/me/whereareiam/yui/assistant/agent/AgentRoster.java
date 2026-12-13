package me.whereareiam.yui.assistant.agent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.Parley;
import me.whereareiam.parley.ProviderProtocol;
import me.whereareiam.parley.provider.anthropic.AnthropicProtocol;
import me.whereareiam.parley.provider.openai.OpenAiProtocol;
import me.whereareiam.parley.provider.typesafe.TypeSafeProtocol;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.assistant.model.AgentEntries;
import me.whereareiam.yui.assistant.model.config.AssistantSettings;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The agents of {@code agents/}, built with Parley from {@code settings.yml} as the plugin starts and again on
 * {@code /yui reload}, which also makes the chains forget what failed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentRoster implements Reloadable {
	private final AtomicReference<Map<String, RunningAgent>> agents = new AtomicReference<>(Map.of());
	private final AtomicReference<Path> folder = new AtomicReference<>();

	private final @NotNull ObjectProvider<AssistantSettings> settings;
	private final @NotNull ObjectProvider<AgentEntries> entries;
	private final @NotNull AgentFactory factory;
	private final @NotNull SandboxKeeper keeper;
	private final @NotNull Clock clock;

	/**
	 * Builds the agents.
	 *
	 * @param folder the plugin's folder, which holds {@code notes/} and {@code sandbox/}
	 */
	public void start(@NotNull Path folder) {
		this.folder.set(folder);
		build();
	}

	@Override
	public void reload() {
		if (folder.get() != null) build();
	}

	/**
	 * The agents now running, in the order of {@code agents/}.
	 *
	 * @return the agents
	 */
	public @NotNull List<RunningAgent> agents() {
		return List.copyOf(agents.get().values());
	}

	/**
	 * One running agent.
	 *
	 * @param name its name
	 * @return the agent, or empty when none has the name
	 */
	public @NotNull Optional<RunningAgent> agent(@NotNull String name) {
		return Optional.ofNullable(agents.get().get(name));
	}

	/**
	 * Fills an agent's sandbox anew.
	 *
	 * @param agent the agent
	 * @return when it is filled; failed with the reason when a source could not be read
	 */
	public @NotNull CompletableFuture<Void> refresh(@NotNull RunningAgent agent) {
		return keeper.refresh(agent);
	}

	private void build() {
		AssistantSettings current = settings.getObject();
		if (current.getProviders().isEmpty()) {
			agents.getAndSet(Map.of()).values().forEach(RunningAgent::close);
			keeper.keep(List.of());
			log.info("[Assistant] settings.yml names no providers, so no agent answers");
			return;
		}

		agents.get().values().forEach(RunningAgent::close);

		List<ProviderProtocol> protocols = List.of(new AnthropicProtocol(), new OpenAiProtocol(), new TypeSafeProtocol());
		Parley parley = Parley.of(ParleyMapping.settings(current), protocols, clock);
		Home home = new Home(folder.get(), ZoneId.of(current.getTimeZone()));
		Map<String, RunningAgent> built = new LinkedHashMap<>();
		entries.getObject().getAgents().forEach((name, entry) -> built.put(name, factory.build(parley, name, entry, home)));
		agents.set(built);

		keeper.keep(List.copyOf(built.values()));
		log.info("[Assistant] {} agents run: {}", built.size(), built.keySet());
	}
}
