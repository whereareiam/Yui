package me.whereareiam.yui.api.deadline.prompt;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Set;

/**
 * Who may press the answers of a {@link Prompt}'s question; anyone else who presses one reads Yui's one refusal, in a
 * reply only they see, and the prompt carries on. Yui keeps it with the prompt, so it holds after a restart. A question
 * always names its answerers: one that any member may answer says so with {@link #anyone()}.
 *
 * <pre>{@code
 * Answerers.members(openers);          // these members alone, such as the openers of a ticket
 * Answerers.check("rooms:guests");     // whom the AnswererCheck of that id allows, asked at each press
 * Answerers.anyone();                  // every member who sees the question
 * }</pre>
 */
public sealed interface Answerers permits Answerers.Members, Answerers.Checked, Answerers.Anyone {
	/**
	 * @param members the ids of the members who may answer, at least one
	 * @return answerers that are these members alone
	 * @throws IllegalArgumentException when no member is given
	 */
	static @NotNull Answerers members(@NotNull Collection<Long> members) {
		if (members.isEmpty()) throw new IllegalArgumentException("A prompt's answerers name at least one member");

		return new Members(Set.copyOf(members));
	}

	/**
	 * @param check the id of the {@link AnswererCheck}; a plugin's own {@code Prompts} qualifies one without an id with
	 *              the plugin's
	 * @return answerers that are whom the check allows when they press
	 */
	static @NotNull Answerers check(@NotNull String check) {
		return new Checked(check);
	}

	/**
	 * @return answerers that are every member who sees the question
	 */
	static @NotNull Answerers anyone() {
		return new Anyone();
	}

	/**
	 * A fixed set of members.
	 */
	@Value
	class Members implements Answerers {
		/**
		 * The members' ids.
		 */
		@NotNull Set<Long> ids;
	}

	/**
	 * Whom an {@link AnswererCheck} allows, found by its id at each press.
	 */
	@Value
	class Checked implements Answerers {
		/**
		 * The check's id, such as {@code rooms:guests}.
		 */
		@NotNull String check;
	}

	/**
	 * Every member who sees the question.
	 */
	@Value
	class Anyone implements Answerers {
	}
}
