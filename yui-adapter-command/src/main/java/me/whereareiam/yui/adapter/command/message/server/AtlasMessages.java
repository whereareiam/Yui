package me.whereareiam.yui.adapter.command.message.server;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.atlas}: the names of Atlas, a line each, with what Discord calls what they stand for now.
 */
public interface AtlasMessages {
	@Default("List the names of Atlas and what they stand for in the server")
	@NotNull Message description();

	@Default("/yui atlas roles")
	@NotNull Message example();

	@NotNull Variables variables();

	@Default("Atlas: {plural}")
	@NotNull Message title(@NotNull String plural);

	@Default("No name of atlas/ has this kind.")
	@NotNull Message empty();

	@Default("Atlas knows no kind named {asked}. Kinds: {known}")
	@NotNull Message unknown(@NotNull String asked, @NotNull String known);

	@Default("`{name}` → {things}")
	@NotNull Message line(@NotNull String name, @NotNull String things);

	/**
	 * An id the server has nothing of the kind for.
	 */
	@Default("⚠️ {id} is missing")
	@NotNull Message missing(@NotNull String id);

	interface Variables {
		@Default("The kind, such as roles, channels or categories; without it, the number of names of each kind")
		@NotNull Message kind();
	}
}
