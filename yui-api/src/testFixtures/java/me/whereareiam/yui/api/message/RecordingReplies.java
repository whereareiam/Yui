package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Replies that answer nobody and record each as {@code <kind> <key>}, such as {@code warning interactions.refused},
 * or {@code show <description>} for an embed: for tests that read what was answered, not how it looks.
 */
public final class RecordingReplies implements Replies {
	private final List<String> recorded = new ArrayList<>();

	@Override
	public void success(@NotNull IReplyCallback interaction, @NotNull Message text) {
		recorded.add("success " + text.getKey());
	}

	@Override
	public void info(@NotNull IReplyCallback interaction, @NotNull Message text) {
		recorded.add("info " + text.getKey());
	}

	@Override
	public void warning(@NotNull IReplyCallback interaction, @NotNull Message text) {
		recorded.add("warning " + text.getKey());
	}

	@Override
	public void error(@NotNull IReplyCallback interaction, @NotNull Message text) {
		recorded.add("error " + text.getKey());
	}

	@Override
	public void show(@NotNull IReplyCallback interaction, @NotNull MessageEmbed embed) {
		recorded.add("show " + embed.getDescription());
	}

	/**
	 * @return the replies so far, oldest first
	 */
	public @NotNull List<String> recorded() {
		return List.copyOf(recorded);
	}
}
