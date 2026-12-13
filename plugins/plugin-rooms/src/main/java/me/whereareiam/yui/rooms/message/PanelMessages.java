package me.whereareiam.yui.rooms.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/panel.yml}: a room's panel, in the server's language, and its presets, in the language of the
 * owner who uses them.
 */
@Messages("rooms.panel")
public interface PanelMessages {
	@NotNull Fields fields();

	/**
	 * @return the label of {@code rooms:lock} in place of its own while the room is locked
	 */
	@Default("Unlock")
	@NotNull Message unlock();

	@NotNull Presets presets();

	/**
	 * What the panel shows of the room.
	 */
	interface Fields {
		@Default("Owned by {owner}. Only they can use the panel.")
		@NotNull Message owner(@NotNull String owner);

		@Default("Limit")
		@NotNull Message limit();

		@Default("None")
		@NotNull Message unlimited();

		@Default("Who may join")
		@NotNull Message admission();

		@Default("Seen by others")
		@NotNull Message visible();

		@Default("When the owner leaves")
		@NotNull Message leaving();

		@Default("🔒 Locked: nobody new may join, except invited members.")
		@NotNull Message locked();
	}

	/**
	 * The options of the panel's presets menu, and what the owner reads when they use it.
	 */
	interface Presets {
		/**
		 * @param name a preset's name
		 * @return the option that loads it
		 */
		@Default("📂 {name}")
		@NotNull Message load(@NotNull String name);

		@Default("💾 Save the current setup as…")
		@NotNull Message save();

		@Default("🗑 Delete a preset…")
		@NotNull Message delete();

		/**
		 * @param name a preset's name
		 * @return the option that deletes it
		 */
		@Default("🗑 {name}")
		@NotNull Message deleteOne(@NotNull String name);

		@Default("Pick a preset to delete.")
		@NotNull Message deletePicker();

		@Default("Save preset")
		@NotNull Message saveTitle();

		@Default("Name")
		@NotNull Message nameField();

		@Default("Saved the preset **{name}**.")
		@NotNull Message saved(@NotNull String name);

		@Default("You keep {most} presets already. Delete one first.")
		@NotNull Message full(int most);

		@Default("Deleted the preset **{name}**.")
		@NotNull Message deleted(@NotNull String name);

		@Default("Loaded the preset **{name}**.")
		@NotNull Message loaded(@NotNull String name);

		@Default("You have no preset called **{name}**.")
		@NotNull Message unknown(@NotNull String name);

		@Default("You have no presets.")
		@NotNull Message none();
	}
}
