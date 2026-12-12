package me.whereareiam.yui.posts.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.posts.api.model.Post;
import me.whereareiam.yui.posts.message.GeneratedPostMessages;
import me.whereareiam.yui.posts.message.PostMessages;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.MessageTopLevelComponentUnion;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Function;

/**
 * Draws a post: its texts in its style and its buttons, in the server's language for its message or in a member's
 * for the translate button's reply. A text the installation has not written is left out.
 */
@Component
@RequiredArgsConstructor
public class PostRenderer {
	/**
	 * The path of the translate button. It carries nothing, so it works on a post posted before a restart; the post is
	 * found by its message.
	 */
	static final String TRANSLATE = "translate";

	/**
	 * The path of a post's action buttons. A button's key is its place among the post's buttons, so it works on a post
	 * posted before a restart; the post is found by its message.
	 */
	static final String ACTION = "action";

	private static final int ROW = 5;

	private static final PostMessages MESSAGES = new GeneratedPostMessages();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	/**
	 * @param post a post
	 * @return whether the installation wrote a title or a description for it
	 */
	boolean written(@NotNull Post post) {
		return texts.has(post.getTitle()) || texts.has(post.getDescription());
	}

	/**
	 * @param kept a post with its buttons
	 * @return its message, in the server's language: its action buttons in their order, then the translate button,
	 * five to a row
	 */
	@NotNull MessageCreateData message(@NotNull KeptPost kept) {
		Post post = kept.getPost();
		List<Button> buttons = new ArrayList<>();
		for (int index = 0; index < kept.getButtons().size(); index++) {
			String label = texts.resolve(kept.getButtons().get(index).label());
			buttons.add(interactions.createKeyedButton(ButtonStyle.PRIMARY, ACTION, String.valueOf(index), label));
		}
		if (post.isTranslate())
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, TRANSLATE, texts.resolve(MESSAGES.translate())));

		List<ActionRow> rows = new ArrayList<>();
		for (int start = 0; start < buttons.size(); start += ROW)
			rows.add(ActionRow.of(buttons.subList(start, Math.min(start + ROW, buttons.size()))));

		return new MessageCreateBuilder().setEmbeds(embed(post, texts::resolve)).setComponents(rows).build();
	}

	/**
	 * @param post   a post
	 * @param reader a member
	 * @return the post in the member's language
	 */
	@NotNull MessageEmbed embed(@NotNull Post post, @NotNull Fluctlight reader) {
		return embed(post, message -> texts.resolve(message, reader));
	}

	/**
	 * @param message a post's message
	 * @return a digest of what it shows
	 */
	static @NotNull String digest(@NotNull MessageCreateData message) {
		StringBuilder shown = new StringBuilder();
		message.getEmbeds().forEach(embed -> shown.append(embed.toData()));
		message.getComponents().stream()
				.map(MessageTopLevelComponentUnion::asActionRow)
				.flatMap(row -> row.getButtons().stream())
				.forEach(button -> shown.append(button.getCustomId()).append(button.getStyle()).append(button.getLabel()));

		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(shown.toString().getBytes(StandardCharsets.UTF_8));

			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("Every Java has SHA-256", e);
		}
	}

	private MessageEmbed embed(Post post, Function<Message, String> resolve) {
		EmbedBuilder embed = post.getStyle().embed(embeds);
		if (texts.has(post.getTitle())) embed.setTitle(resolve.apply(post.getTitle()));
		if (texts.has(post.getDescription())) embed.setDescription(resolve.apply(post.getDescription()));
		if (texts.has(post.getImage())) embed.setImage(resolve.apply(post.getImage()));

		return embed.build();
	}
}
