package me.whereareiam.yui.rooms.departure;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.deadline.prompt.Prompts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.room.Room;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The question to an owner who left their room while others stay, when their setup says to ask: a prompt in the room's
 * chat, in the server's language, that only the owner may answer: keep the room, pass it on, close it, or pass it to
 * a member in it, picked from a menu of those who own no room, in the order they came. When nobody
 * answers within {@code waits.answer} of {@code rooms.yml}, the server's default happens. Yui keeps the prompt, so its
 * question, answers and deadline outlive a restart.
 */
@Component
@RequiredArgsConstructor
public class LeavingPrompt {
	static final String KEEP = "leaving.keep";
	static final String PASS_ON = "leaving.pass-on";
	static final String CLOSE = "leaving.close";
	static final String PASS_TO = "leaving.pass-to";
	static final String UNANSWERED = "leaving.unanswered";
	private static final RoomMessages.Leaving MESSAGES = new GeneratedRoomMessages().leaving();

	private final @NotNull Prompts prompts;
	private final @NotNull TextService texts;
	private final @NotNull RoomTexts words;
	private final @NotNull ObjectProvider<RoomSettings> settings;
	private final @NotNull Clock clock;

	/**
	 * Asks a room's owner what happens to it, in place of a question asked before.
	 *
	 * @param room  the room
	 * @param heirs the members it may pass to, in the order they came
	 */
	public void ask(@NotNull Room room, @NotNull List<Long> heirs) {
		RoomSettings current = settings.getObject();
		Instant due = clock.instant().plus(current.getWaits().answerTime());
		String fallback = words.departure(current.getDefaults().unanswered(), 0);
		String title = texts.resolve(MESSAGES.title(words.memberName(room.owner())));
		String description = texts.resolve(MESSAGES.description(current.getWaits().getAnswer().toString(), fallback));

		List<Prompt.Answer> answers = new ArrayList<>(List.of(
				Prompt.Answer.button(texts.resolve(MESSAGES.keep()), KEEP),
				Prompt.Answer.button(texts.resolve(MESSAGES.passOn()), PASS_ON),
				Prompt.Answer.button(texts.resolve(MESSAGES.close()), CLOSE)
		));
		List<Prompt.Answer.Option> options = heirs.stream()
				.limit(Prompt.Answer.MOST_OPTIONS)
				.map(member -> Prompt.Answer.option(words.memberName(member), Long.toString(member)))
				.toList();
		if (!options.isEmpty()) answers.add(Prompt.Answer.menu(texts.resolve(MESSAGES.passTo()), PASS_TO, options));

		prompts.ask(Prompt.builder()
				.key(key(room.channel()))
				.channel(room.channel())
				.subject(Long.toString(room.channel()))
				.dueAt(due)
				.defaultAction(UNANSWERED)
				.question(new Prompt.Question(title, description, answers, Answerers.members(List.of(room.owner())), null))
				.build());
	}

	/**
	 * Takes the question back, such as when the owner came back or the room was handed over or closed.
	 *
	 * @param channel the room's channel, by id
	 */
	public void cancel(long channel) {
		prompts.cancel(key(channel));
	}

	/**
	 * @param channel a room's channel, by id
	 * @return whether its owner is asked and did not answer yet
	 */
	public boolean isAsked(long channel) {
		return prompts.isAsked(key(channel));
	}

	private static String key(long channel) {
		return "leaving." + channel;
	}
}
