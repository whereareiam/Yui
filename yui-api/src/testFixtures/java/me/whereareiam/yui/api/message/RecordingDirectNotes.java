package me.whereareiam.yui.api.message;

import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * {@link DirectNotes} that reach nobody: keeps each note, with what it shows after its last change. A person the test
 * makes {@link #unreachable} takes none.
 */
public final class RecordingDirectNotes implements DirectNotes {
	private final List<Note> sent = new ArrayList<>();
	private final Set<Long> unreachable = new HashSet<>();

	/**
	 * @param person takes no direct messages from now on
	 */
	public void unreachable(long person) {
		unreachable.add(person);
	}

	/**
	 * @return the notes, oldest first; the first has the id 1
	 */
	public @NotNull List<Note> sent() {
		return List.copyOf(sent);
	}

	@Override
	public @NotNull CompletableFuture<Long> send(long person, @NotNull MessageCreateData note) {
		if (unreachable.contains(person)) return CompletableFuture.failedFuture(new IllegalStateException("Takes no direct messages"));

		sent.add(new Note(person, note.getEmbeds(), note.getComponentTree().findAll(Button.class)));

		return CompletableFuture.completedFuture((long) sent.size());
	}

	@Override
	public @NotNull CompletableFuture<Void> edit(long person, long note, @NotNull MessageEditData change) {
		if (note < 1 || note > sent.size()) return CompletableFuture.failedFuture(new IllegalStateException("There is no note " + note));

		sent.set((int) note - 1, new Note(person, change.getEmbeds(), change.getComponentTree().findAll(Button.class)));

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * One note: whom it went to, and what it shows.
	 */
	@Getter
	public static final class Note {
		private final long person;
		private final @NotNull List<MessageEmbed> embeds;
		private final @NotNull List<Button> buttons;

		private Note(long person, @NotNull List<MessageEmbed> embeds, @NotNull List<Button> buttons) {
			this.person = person;
			this.embeds = List.copyOf(embeds);
			this.buttons = List.copyOf(buttons);
		}
	}
}
