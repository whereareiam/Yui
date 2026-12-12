package me.whereareiam.yui.api.fact;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link Facts} without Yui, for the tests of Yui and its plugins: notes each change an owner announces, in its order,
 * instead of publishing it and changing roles.
 */
public final class RecordingFacts implements Facts {
	private final List<Changed> changes = new ArrayList<>();

	@Override
	public void changed(long member, @NotNull FactSource source) {
		changes.add(new Changed(member, source.fact()));
	}

	/**
	 * @return the changes announced so far, in their order
	 */
	public @NotNull List<Changed> changes() {
		return List.copyOf(changes);
	}

	/**
	 * One announced change: the member and the fact.
	 */
	public record Changed(long member, @NotNull String fact) {
	}
}
