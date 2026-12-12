package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.deadline.prompt.Prompts;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.common.conversation.ConversationLedger;
import me.whereareiam.yui.common.conversation.held.OpenConversation;
import me.whereareiam.yui.common.conversation.held.OpenVoice;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

/**
 * Closes conversations: at once when code asks, on their own {@code idle} after the last message or click or
 * {@code after} they opened, with the reminders of {@code remind} and the warning {@code warn} before, and when code
 * asked to close one that stays quiet; a voice conversation once its channel stood {@code empty}, without a warning, and
 * never on {@code idle}. Each of these is a stored {@link Prompt} or {@link Deadline} of the conversation's channel, so
 * it outlives a restart. A message or a click, or Keep open on the warning, calls off a
 * close that waits. A conversation whose closing is paused only closes when code asks. A closing conversation's
 * transcript is made first, while its messages are still there. Only the people in a conversation may press Keep
 * open.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationClosing {
	/**
	 * The action of a close after the idle time.
	 */
	static final String IDLE = "conversation.idle";

	/**
	 * The action of a close after the lifetime.
	 */
	static final String OPEN_TOO_LONG = "conversation.open-too-long";

	/**
	 * The action of a close asked for unless someone writes.
	 */
	static final String QUIET = "conversation.quiet";

	/**
	 * The action of a close after a voice conversation's channel stood empty.
	 */
	static final String NOBODY_PRESENT = "conversation.nobody-present";

	/**
	 * The action of Keep open on the warning.
	 */
	static final String KEEP_OPEN = "conversation.keep-open";

	/**
	 * The answerer check of its prompts: who is in the conversation when they press.
	 */
	static final String MEMBERS = "conversation.members";

	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationTranscript transcript;
	private final @NotNull ConversationWarning warning;
	private final @NotNull Prompts prompts;
	private final @NotNull Deadlines deadlines;
	private final @NotNull ApplicationEventPublisher events;
	private final @NotNull Clock clock;

	/**
	 * Starts counting down a conversation's idle time and its lifetime, unless its closing is paused; for a voice
	 * conversation, its empty time while nobody is in its channel instead of its idle time. What is counted down already,
	 * of a conversation taken up after a restart, carries on.
	 *
	 * @param conversation the conversation
	 */
	public void watch(@NotNull OpenConversation conversation) {
		if (conversation.isClosingPaused()) return;

		long channel = conversation.getChannel().getIdLong();
		me.whereareiam.yui.api.model.type.Duration after = conversation.getSetup().getClose().getAfter();
		if (after != null && !prompts.isAsked(key(OPEN_TOO_LONG, channel))) prompts.ask(warning.lifetime(conversation, after));
		if (conversation instanceof OpenVoice voice) {
			if (!voice.getPresent().isEmpty()) filled(voice);
			if (voice.getPresent().isEmpty() && deadlines.find(key(NOBODY_PRESENT, channel)).isEmpty()) emptied(voice);
			return;
		}

		if (!prompts.isAsked(key(IDLE, channel))) restartIdle(conversation);
	}

	/**
	 * The last member left a voice conversation's channel: it closes once the channel stood empty for {@code empty},
	 * unless its closing is paused.
	 *
	 * @param conversation the conversation
	 */
	public void emptied(@NotNull OpenVoice conversation) {
		me.whereareiam.yui.api.model.type.Duration empty = conversation.getSetup().getPlacement().getVoice().getEmpty();
		if (conversation.isClosingPaused() || empty == null) return;

		long channel = conversation.getChannel().getIdLong();
		Instant closes = clock.instant().plusSeconds(empty.getSeconds());
		deadlines.set(new Deadline(key(NOBODY_PRESENT, channel), NOBODY_PRESENT, Long.toString(channel), closes));
	}

	/**
	 * Someone is in a voice conversation's channel again: the close its emptiness waited for is called off.
	 *
	 * @param conversation the conversation
	 */
	public void filled(@NotNull OpenVoice conversation) {
		deadlines.cancel(key(NOBODY_PRESENT, conversation.getChannel().getIdLong()));
	}

	/**
	 * A message or a click arrived, or someone asked to keep it open: a close that waits is called off and the idle
	 * time starts again.
	 *
	 * @param conversation the conversation
	 */
	public void touched(@NotNull OpenConversation conversation) {
		long channel = conversation.getChannel().getIdLong();
		deadlines.cancel(key(QUIET, channel));
		if (warnedOfLifetime(conversation)) prompts.cancel(key(OPEN_TOO_LONG, channel));
		if (!conversation.isClosingPaused() && !(conversation instanceof OpenVoice)) restartIdle(conversation);
	}

	/**
	 * Its closing is paused: nothing closes it on its own until it is watched again; a close asked by
	 * {@link #closeIfQuiet} stays.
	 *
	 * @param conversation the conversation
	 */
	public void pause(@NotNull OpenConversation conversation) {
		long channel = conversation.getChannel().getIdLong();
		prompts.cancel(key(IDLE, channel));
		prompts.cancel(key(OPEN_TOO_LONG, channel));
		deadlines.cancel(key(NOBODY_PRESENT, channel));
	}

	/**
	 * Closes it, without a warning, unless a message arrives within the time.
	 *
	 * @param conversation the conversation
	 * @param within       how long it waits
	 */
	public void closeIfQuiet(@NotNull OpenConversation conversation, @NotNull Duration within) {
		long channel = conversation.getChannel().getIdLong();
		deadlines.set(new Deadline(key(QUIET, channel), QUIET, Long.toString(channel), clock.instant().plus(within)));
	}

	/**
	 * Closes a conversation now, without a warning.
	 *
	 * @param conversation the conversation
	 * @param reason       why
	 * @return completes once it is closed
	 */
	public @NotNull CompletableFuture<Void> close(@NotNull OpenConversation conversation, @NotNull ConversationClosedEvent.Reason reason) {
		log.info("[Conversations] Closed the {} conversation in {} ({})", conversation.getPurpose(),
				conversation.getChannel().getIdLong(), reason);
		forget(conversation);
		if (ledger.remove(conversation)) events.publishEvent(new ConversationClosedEvent(conversation.asConversation(), reason));

		return transcript.send(conversation).thenCompose(ignored -> conversation.shut());
	}

	/**
	 * Forgets a conversation whose channel is gone, without closing anything.
	 *
	 * @param conversation the conversation
	 */
	public void lost(@NotNull OpenConversation conversation) {
		log.info("[Conversations] The {} conversation in {} lost its channel", conversation.getPurpose(),
				conversation.getChannel().getIdLong());
		forget(conversation);
		if (ledger.remove(conversation))
			events.publishEvent(new ConversationClosedEvent(conversation.asConversation(), ConversationClosedEvent.Reason.CHANNEL_GONE));
	}

	/**
	 * A close that waited came: the conversation of the deadline's channel closes, if it is still open.
	 *
	 * @param deadline the deadline, whose subject is the channel
	 * @param reason   why it closes
	 */
	void passed(@NotNull Deadline deadline, @NotNull ConversationClosedEvent.Reason reason) {
		ledger.byChannel(Long.parseLong(deadline.getSubject())).ifPresent(conversation -> close(conversation, reason));
	}

	/**
	 * Keep open was pressed on the warning of the deadline's channel.
	 *
	 * @param deadline the answer, whose subject is the channel
	 */
	void keptOpen(@NotNull Deadline deadline) {
		ledger.byChannel(Long.parseLong(deadline.getSubject())).ifPresent(this::touched);
	}

	/**
	 * @param prompt a prompt of a conversation's channel
	 * @param member who pressed one of its answers
	 * @return whether they are in the conversation now, whatever their part
	 */
	boolean isIn(@NotNull Prompt prompt, long member) {
		return ledger.byChannel(prompt.getChannel()).flatMap(conversation -> conversation.asConversation().partOf(member)).isPresent();
	}

	/**
	 * @return the key of a conversation's prompt or deadline of an action
	 */
	static @NotNull String key(@NotNull String action, long channel) {
		return action + ":" + channel;
	}

	private void restartIdle(OpenConversation conversation) {
		Prompt idle = warning.idle(conversation, clock.instant());
		if (idle != null) prompts.ask(idle);
	}

	// Whether the warning of its lifetime is out: a message then calls that close off for good.
	private boolean warnedOfLifetime(OpenConversation conversation) {
		Conversations.Close close = conversation.getSetup().getClose();
		if (close.getAfter() == null) return false;

		long warn = close.getWarn() == null ? 0 : close.getWarn().getSeconds();
		Instant warned = conversation.getOpenedAt().plusSeconds(close.getAfter().getSeconds() - warn);

		return !clock.instant().isBefore(warned);
	}

	private void forget(OpenConversation conversation) {
		long channel = conversation.getChannel().getIdLong();
		prompts.cancel(key(IDLE, channel));
		prompts.cancel(key(OPEN_TOO_LONG, channel));
		deadlines.cancel(key(QUIET, channel));
		deadlines.cancel(key(NOBODY_PRESENT, channel));
	}
}
