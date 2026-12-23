package me.whereareiam.yui.assistant.tool;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.exceptions.InsufficientPermissionException;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Reactions for one message: the tool {@code react} adds an emoji to the message the agent answers, and never to
 * another, at most {@link #MOST} times. The agent answers in words as well; on a message it only listens to, it may
 * answer with only {@link Instructions#SKIP} and stay silent but for the reaction.
 */
@RequiredArgsConstructor
public final class ReactionFeature implements AgentFeature {
	/**
	 * The most reactions one answer adds.
	 */
	static final int MOST = 2;

	/**
	 * Told with what a tool did: the words beside a tool call are not the answer, and a small model takes them for it.
	 */
	static final String UNPOSTED = "Nothing you wrote beside this was posted: if you answer in words, write the whole answer now.";

	/**
	 * The most code points one unicode emoji has, a family or a flag with its joiners among them.
	 */
	private static final int LONGEST = 16;

	/**
	 * The message the agent answers, the only one it reacts to.
	 */
	private final @NotNull Message message;
	private final AtomicInteger added = new AtomicInteger();

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		Tool react = Tool.named("react")
				.describedAs("Adds one emoji reaction to the message you are answering. Answer in words as well. At most " + MOST
						+ " reactions per answer.")
				.text("emoji", "A unicode emoji, such as 👍, or the name of one of the server's own emojis")
				.action(arguments -> react(arguments.text("emoji").strip()));

		return new Contribution(List.of(), List.of(react));
	}

	/**
	 * @return whether the agent reacted while answering
	 */
	public boolean reacted() {
		return added.get() > 0;
	}

	private String react(String written) {
		if (added.get() >= MOST) return "You already reacted " + MOST + " times to this message; no more.";

		Optional<Emoji> emoji = emoji(written);
		if (emoji.isEmpty()) return "There is no emoji " + written + " here; nothing was added.";

		try {
			message.addReaction(emoji.get()).complete();
		} catch (InsufficientPermissionException missing) {
			return "You may not add reactions in this channel; nothing was added.";
		} catch (ErrorResponseException refused) {
			return "Discord refused the reaction: " + refused.getMeaning();
		}
		added.incrementAndGet();

		return "Reacted with " + written + ". " + UNPOSTED;
	}

	// A unicode emoji as written, or one of the server's own by its name, with or without colons.
	private Optional<Emoji> emoji(String written) {
		if (unicode(written)) return Optional.of(Emoji.fromUnicode(written));
		if (!message.isFromGuild()) return Optional.empty();

		String name = written.replaceAll("^:|:$", "");

		return message.getGuild().getEmojisByName(name, true).stream().findFirst().map(Emoji.class::cast);
	}

	private static boolean unicode(String text) {
		int[] points = text.codePoints().toArray();
		if (points.length == 0 || points.length > LONGEST || points[0] < 0x80) return false;

		return Arrays.stream(points).allMatch(point -> Character.isEmoji(point) || Character.isEmojiComponent(point));
	}
}
