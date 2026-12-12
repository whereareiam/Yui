package me.whereareiam.yui.common.message;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.message.ResolvedMessage;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;

import java.util.List;

/**
 * Turns a resolved message into text for Discord: what translators wrote is kept with its markdown, and every value
 * the code inserted is escaped, so a member named {@code **Bob**} is shown as written.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class DiscordRenderer {
	static String render(ResolvedMessage message) {
		return render(message.getParts());
	}

	private static String render(List<ResolvedMessage.Part> parts) {
		StringBuilder text = new StringBuilder();
		for (ResolvedMessage.Part part : parts) {
			switch (part) {
				case ResolvedMessage.Literal literal -> text.append(literal.text());
				case ResolvedMessage.Filled value -> text.append(MarkdownSanitizer.escape(value.text()));
				case ResolvedMessage.Linked linked -> text.append(linked(linked));
			}
		}

		return text.toString();
	}

	// Discord links only addresses, as [content](address); a link of another kind shows its content alone.
	private static String linked(ResolvedMessage.Linked linked) {
		String content = render(linked.parts());
		if (linked.link().action() != Value.Link.Action.OPEN_URL) return content;

		return "[" + content + "](" + linked.link().target() + ")";
	}
}
