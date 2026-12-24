package me.whereareiam.yui.installation.api;

import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Stores which server each direct message belongs to, and which sent each note in one.
 */
public interface DirectMessagePersistence {
	/**
	 * @return the id of the server each direct message belongs to, by the direct message's channel id
	 */
	@NotNull Map<Long, Long> load();

	/**
	 * @param channel the direct message's channel id
	 * @param server  the id of the server it belongs to from now on
	 */
	void save(long channel, long server);

	/**
	 * @param message a note's message id
	 * @return the id of the server that sent it, when it is kept
	 */
	@NotNull Optional<Long> note(long message);

	/**
	 * @param message a note's message id
	 * @param server  the id of the server that sent it
	 * @param sentAt  when it was sent
	 */
	void saveNote(long message, long server, @NotNull Instant sentAt);

	/**
	 * @param before notes sent before this are forgotten
	 */
	void forgetNotes(@NotNull Instant before);
}
