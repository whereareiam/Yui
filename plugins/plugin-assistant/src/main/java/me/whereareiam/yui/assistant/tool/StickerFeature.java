package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.parley.model.feature.Tool;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.sticker.GuildSticker;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * The server's stickers for one message: the tool {@code assistant_sticker} sends one of them with the answer, by name,
 * at most one an answer. The model reads each sticker's name, description and related emoji in the tool's description.
 * A sticker alone, with no text, is an answer too.
 */
public final class StickerFeature implements AgentFeature {
	private final @NotNull Message message;
	private final @NotNull List<GuildSticker> stickers;
	private final AtomicReference<GuildSticker> chosen = new AtomicReference<>();

	/**
	 * @param message the message the agent answers, in a server
	 */
	public StickerFeature(@NotNull Message message) {
		this.message = message;
		this.stickers = message.getGuild().getStickers().stream().filter(GuildSticker::isAvailable).toList();
	}

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		if (stickers.isEmpty()) return new Contribution(List.of(), List.of());

		Tool sticker = Tool.named("assistant_sticker")
				.describedAs("Sends one of the server's stickers with your answer, at most one. Write your answer as well, or nothing "
						+ "else to send the sticker alone. The stickers: " + list() + ".")
				.text("name", "The sticker's name")
				.action(arguments -> choose(arguments.text("name").strip()));

		return new Contribution(List.of(), List.of(sticker));
	}

	/**
	 * @return the sticker the agent chose while answering, if it did
	 */
	public @NotNull Optional<GuildSticker> chosen() {
		return Optional.ofNullable(chosen.get());
	}

	private String choose(String name) {
		if (chosen.get() != null) return "You already chose " + chosen.get().getName() + "; one sticker per answer.";
		if (message.isFromGuild() && !message.getGuild().getSelfMember().hasPermission(message.getGuildChannel(), Permission.MESSAGE_SEND))
			return "You may not send messages in this channel, so no sticker either.";

		Optional<GuildSticker> found = stickers.stream().filter(sticker -> sticker.getName().equalsIgnoreCase(name)).findFirst();
		if (found.isEmpty()) return "There is no sticker " + name + " here.";

		chosen.set(found.get());

		return "The sticker " + found.get().getName() + " goes with your answer. " + ReactionFeature.UNPOSTED;
	}

	private String list() {
		return stickers.stream().map(StickerFeature::describe).collect(Collectors.joining("; "));
	}

	private static String describe(GuildSticker sticker) {
		String description = sticker.getDescription() == null || sticker.getDescription().isBlank() ? "" : ", " + sticker.getDescription();
		String tags = sticker.getTags().isEmpty() ? "" : ", " + String.join(" ", sticker.getTags());

		return sticker.getName() + description + tags;
	}
}
