package me.whereareiam.yui.assistant.chat.answer;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.model.chat.Attachment;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * The text files attached to a message, such as crash logs: {@code .txt} and {@code .log} up to 200 KB. Images and
 * other files are left out. Downloading blocks, so it runs on the thread the answer runs on.
 */
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class AttachedFiles {
	/**
	 * The largest file read, in bytes.
	 */
	static final int MOST_BYTES = 200 * 1024;

	/**
	 * Reads a message's text files.
	 *
	 * @param message the message
	 * @return the files, each with its text; a file that cannot be downloaded is left out
	 */
	static @NotNull List<Attachment> read(@NotNull Message message) {
		List<Attachment> files = new ArrayList<>();
		for (Message.Attachment attachment : message.getAttachments()) {
			if (!readable(attachment.getFileName(), attachment.getSize())) continue;

			try (InputStream stream = attachment.getProxy().download().get()) {
				files.add(new Attachment(attachment.getFileName(), new String(stream.readNBytes(MOST_BYTES), StandardCharsets.UTF_8)));
			} catch (IOException | ExecutionException exception) {
				log.warn("[Assistant] The attachment {} could not be read", attachment.getFileName(), exception);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();

				return files;
			}
		}

		return files;
	}

	/**
	 * Whether a file is read: a text file small enough.
	 *
	 * @param name its name
	 * @param size its size in bytes
	 * @return whether it is read
	 */
	static boolean readable(@NotNull String name, int size) {
		String lower = name.toLowerCase(Locale.ROOT);

		return (lower.endsWith(".txt") || lower.endsWith(".log")) && size <= MOST_BYTES;
	}
}
