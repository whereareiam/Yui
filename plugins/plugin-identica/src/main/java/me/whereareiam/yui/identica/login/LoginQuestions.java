package me.whereareiam.yui.identica.login;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.DirectNotes;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.identica.connection.model.NetworkEvent;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.entity.LoginQuestionEntity;
import me.whereareiam.yui.identica.look.LoginLook;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.CloseReason;
import me.whereareiam.yui.identica.protocol.model.LoginQuestion;
import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/**
 * Asks members in a direct message whether a login is theirs, and changes the message once nobody waits for the answer
 * any more, also when that happened while Yui was away.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginQuestions {
	private static final Duration PERIOD = Duration.ofMinutes(1);
	// The network says itself that a question expired; this long it has for that.
	private static final Duration GRACE = Duration.ofSeconds(30);

	private final @NotNull WaitingQuestions waiting;
	private final @NotNull Networks networks;
	private final @NotNull DirectNotes notes;
	private final @NotNull LoginLook look;
	private final @NotNull Scheduler scheduler;
	private final @NotNull Clock clock;

	/**
	 * Starts looking for questions that expired.
	 */
	public void resume() {
		scheduler.every("identica-questions", Duration.ofSeconds(0), PERIOD, this::expire);
	}

	@EventListener
	public void onTold(@NotNull NetworkEvent.Told told) {
		switch (told.message()) {
			case LoginQuestion question -> ask(told, question);
			case NetworkMessage.LoginClosed closed -> close(told.network(), closed);
			default -> {
			}
		}
	}

	private void ask(NetworkEvent.Told told, LoginQuestion question) {
		if (question.getExpiresAt() <= clock.millis()) return;

		LoginQuestionEntity added = waiting.add(told.network(), told.instance(), question).orElse(null);
		if (added == null) return;

		String id = added.getId();
		notes.send(question.getUser(), look.question(told.network(), question, id)).whenComplete((message, unreachable) -> {
			if (unreachable != null) {
				waiting.remove(id);
				BotRequest undelivered = BotRequest.of(BotAction.LOGIN_UNDELIVERED).with("question", question.getQuestion());
				networks.tell(told.network(), told.instance(), undelivered);
				return;
			}

			if (!waiting.sent(id, message)) edit(question.getUser(), message, look.expired(question.getUser()));
		});
	}

	private void close(String network, NetworkMessage.LoginClosed closed) {
		waiting.close(network, closed.question()).ifPresent(question -> {
			long reader = question.getUserId();
			edit(reader, question.getMessageId(), closed.reason() == CloseReason.ANSWERED ? look.elsewhere(reader) : look.expired(reader));
		});
	}

	private void expire() {
		for (LoginQuestionEntity question : waiting.expire(clock.instant().minus(GRACE)))
			edit(question.getUserId(), question.getMessageId(), look.expired(question.getUserId()));
	}

	private void edit(long reader, @Nullable Long message, MessageEditData change) {
		if (message == null) return;

		notes.edit(reader, message, change).exceptionally(failure -> {
			log.debug("[Identica] Could not change a direct message about a login", failure);
			return null;
		});
	}
}
