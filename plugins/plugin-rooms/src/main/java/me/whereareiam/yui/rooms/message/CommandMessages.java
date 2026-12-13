package me.whereareiam.yui.rooms.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/commands.yml}: the texts Discord shows for {@code /room}.
 */
@Messages("rooms.commands")
public interface CommandMessages {
	@NotNull Room room();

	interface Room {
		@Default("Open your room's panel, or open a room, from one of your presets if you like")
		@NotNull Message description();

		@Default("/room, or /room preset: Ranked")
		@NotNull Message example();

		@NotNull Variables variables();
	}

	interface Variables {
		@Default("One of your presets: opens your room with it, or loads it into the room you have")
		@NotNull Message preset();
	}
}
