package me.whereareiam.yui.identica.connection.network;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.identica.connection.model.Arrival;
import me.whereareiam.yui.identica.connection.model.NetworkEvent;
import me.whereareiam.yui.identica.network.NetworkNames;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.exchange.ExchangeJson;
import me.whereareiam.yui.identica.protocol.exchange.NetworkRequest;
import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import me.whereareiam.yui.identica.protocol.model.Result;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server's networks, which call Yui: takes what their instances say and brings them what Yui asks. A network without
 * an instance online is {@link ResultStatus#OFFLINE}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Networks {
	private static final Duration LONGEST_ANSWER = Duration.ofSeconds(10);
	private static final Duration LONGEST_DELIVERY = Duration.ofMinutes(1);

	private final @NotNull ExchangeJson json;
	private final @NotNull Scheduler scheduler;
	private final @NotNull NetworkNames names;
	private final @NotNull ApplicationEventPublisher events;
	private final @NotNull Clock clock;

	private final @NotNull Map<String, Network> networks = new ConcurrentHashMap<>();
	private final @NotNull Map<String, Asked> asked = new ConcurrentHashMap<>();

	/**
	 * Takes an instance's messages, and gives it Yui's when it waits for them.
	 *
	 * @param name    the id of the network the request was proven to be from
	 * @param request the request
	 * @return completes with the answer's body, once there is a message or the instance waited long enough
	 */
	public @NotNull CompletableFuture<String> exchange(@NotNull String name, @NotNull NetworkRequest request) {
		Network network = network(name);
		Arrival arrival = network.arrive(request);
		if (arrival.getGone() != null) lost(arrival.getGone());

		// Before its messages, which are shown with the name.
		String called = request.getNetworkName();
		if (names.isNew(name, called)) network.getLane().run("identica-name", () -> names.keep(name, called));

		List<String> received = new ArrayList<>();
		for (JsonNode message : request.getMessages()) {
			String id = message.path("id").asText();
			if (!id.isBlank()) received.add(id);
			if (!id.isBlank() && network.takes(id)) take(network, request.getInstance(), message);
		}
		if (arrival.isFirst()) scheduler.run("identica-connected", () -> events.publishEvent(new NetworkEvent.Connected(name)));
		if (request.getPatience().isZero()) return CompletableFuture.completedFuture(json.answer(received, List.of()));

		CompletableFuture<List<String>> held = network.hold(request);
		if (!held.isDone()) {
			ScheduledJob release = scheduler.after("identica-release", request.getPatience(), () -> network.release(held));
			held.whenComplete((messages, failure) -> release.cancel());
		}

		return held.thenApply(messages -> json.answer(received, messages));
	}

	/**
	 * Asks a network, of the instances that have to hear it.
	 *
	 * @param name    the network
	 * @param request what is asked, not the answer to a question of an instance
	 * @return completes with the best answer within ten seconds, never with a failure
	 */
	public @NotNull CompletableFuture<Result> ask(@NotNull String name, @NotNull BotRequest request) {
		List<String> online = network(name).online();
		if (online.isEmpty()) return CompletableFuture.completedFuture(Result.of(ResultStatus.OFFLINE));
		if (request.getAction().getReach() != BotAction.Reach.EVERY) return ask(name, online.getFirst(), request);

		List<CompletableFuture<Result>> answers = online.stream().map(instance -> ask(name, instance, request)).toList();

		return CompletableFuture.allOf(answers.toArray(CompletableFuture[]::new))
				.thenApply(all -> BestResult.of(answers.stream().map(CompletableFuture::join).toList()));
	}

	/**
	 * Asks one instance, such as the one that asked whether a login is the member's.
	 *
	 * @param name     the network
	 * @param instance the instance
	 * @param request  what is asked
	 * @return completes with its answer within ten seconds, never with a failure
	 */
	public @NotNull CompletableFuture<Result> ask(
			@NotNull String name,
			@NotNull String instance,
			@NotNull BotRequest request
	) {
		Network network = network(name);
		String id = UUID.randomUUID().toString();
		CompletableFuture<Result> answer = new CompletableFuture<>();
		Asked question = new Asked(network.getName(), answer);
		asked.put(id, question);

		question.run = network.send(instance, id, json.message(id, request));
		if (question.run == null) answer.complete(Result.of(ResultStatus.OFFLINE));

		// The member is told that nobody answered, so the message must not reach the instance after that.
		ScheduledJob timeout = scheduler.after("identica-answer", LONGEST_ANSWER, () -> answer.complete(Result.of(ResultStatus.NO_ANSWER)));

		return answer.whenComplete((result, failure) -> {
			timeout.cancel();
			asked.remove(id);
			network.withdraw(id);
		});
	}

	/**
	 * Tells one instance something it has no answer to; one that is gone is not told, since no other could use it.
	 *
	 * @param name     the network
	 * @param instance the instance it is for
	 * @param request  what it is told
	 */
	public void tell(@NotNull String name, @NotNull String instance, @NotNull BotRequest request) {
		Network network = network(name);
		String id = UUID.randomUUID().toString();
		if (network.send(instance, id, json.message(id, request)) == null) return;

		scheduler.after("identica-withdraw", LONGEST_DELIVERY, () -> network.withdraw(id));
	}

	@PreDestroy
	void close() {
		networks.values().forEach(Network::releaseAll);
	}

	private void take(Network network, String instance, JsonNode written) {
		NetworkMessage message = json.message(written).orElse(null);
		if (message == null) {
			log.warn("[Identica] Could not read a message of {} of the type {}", network.getName(), written.path("type").asText());
			return;
		}

		if (message instanceof Result result) {
			Asked question = asked.get(result.getRequest());
			if (question != null && question.network.equals(network.getName())) question.answer.complete(result);
			return;
		}

		network.getLane().run("identica-message", () -> events.publishEvent(new NetworkEvent.Told(network.getName(), instance, message)));
	}

	// An instance that started again knows nothing of what the start before it was asked.
	private void lost(String run) {
		asked.values().stream()
				.filter(question -> run.equals(question.run))
				.forEach(question -> question.answer.complete(Result.of(ResultStatus.NO_ANSWER)));
	}

	private Network network(String name) {
		return networks.computeIfAbsent(name, key -> new Network(key, scheduler.serial("identica-" + key), clock));
	}

	/**
	 * What an instance was asked and has not answered yet.
	 */
	@RequiredArgsConstructor
	private static final class Asked {
		private final @NotNull String network;
		private final @NotNull CompletableFuture<Result> answer;
		private volatile @Nullable String run;
	}
}
