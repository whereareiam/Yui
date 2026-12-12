package me.whereareiam.yui.posts.api.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.posts.api.type.PostKind;
import me.whereareiam.yui.posts.api.type.PostStyle;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A message Yui keeps posted in a channel. Its title, description and image are texts in every language Yui has, the
 * image as a link; the post shows them in the server's language, and {@link #isTranslate()} adds a button that shows
 * them to a member in theirs. A text the installation has not written is left out. Its {@link #getButtons() buttons}
 * set off actions of Yui or its plugins.
 *
 * <pre>{@code
 * posts.keep(Post.builder()
 *         .id("events:winter")
 *         .channel(announcements)
 *         .kind(PostKind.KEPT)
 *         .translate(true)
 *         .title(MESSAGES.winter().title())
 *         .description(MESSAGES.winter().description())
 *         .image(MESSAGES.winter().image())
 *         .button(ActionButton.builder().action("tickets:open").with("topic", "winter").build())
 *         .build());
 * }</pre>
 */
@Value
@Builder
public class Post {
	/**
	 * How many buttons a message holds, Discord's limit.
	 */
	public static final int MAX_BUTTONS = 25;

	/**
	 * Names the post. The posts of Posts' own files are named by the files; a plugin's are qualified with its id, as
	 * {@code events:winter}, so they never meet.
	 */
	@NotNull String id;

	/**
	 * The channel it is posted in, by id.
	 */
	long channel;

	@NotNull PostKind kind;

	/**
	 * Whether it carries the button that shows it to a member in their own language.
	 */
	boolean translate;

	@Builder.Default
	@NotNull PostStyle style = PostStyle.PRIMARY;

	@NotNull Message title;

	@NotNull Message description;

	/**
	 * The link of an image shown under the text, as a text, so a language may show its own.
	 */
	@NotNull Message image;

	/**
	 * The buttons under it, in their order, each setting off an action. With the translate button they are at most
	 * {@value #MAX_BUTTONS}.
	 */
	@Singular
	@NotNull List<ActionButton> buttons;

	/**
	 * When a {@link PostKind#NEWEST} post moves to the bottom; other kinds do not read it.
	 */
	@Builder.Default
	@NotNull Newest newest = new Newest(15, Duration.ofMinutes(2));

	/**
	 * When a post kept as the newest moves to the bottom of its channel: after so many messages, once the channel was
	 * quiet for so long. A quiet channel with a message or two keeps it where it is.
	 */
	@Value
	public static class Newest {
		/**
		 * How many messages must come after it.
		 */
		int after;

		/**
		 * How long the channel must then be quiet.
		 */
		@NotNull Duration quiet;
	}
}
