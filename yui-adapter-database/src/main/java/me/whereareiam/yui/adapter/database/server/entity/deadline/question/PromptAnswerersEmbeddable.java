package me.whereareiam.yui.adapter.database.server.entity.deadline.question;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Who may answer a prompt's question, in its row of {@code yui_prompts}, with the members of a fixed set in
 * {@code yui_prompt_answerers}; its columns are empty when the prompt has no question.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptAnswerersEmbeddable {
	@Enumerated(EnumType.STRING)
	@Column(name = "answerers", length = 16)
	private @Nullable Kind kind;

	@Column(name = "answerer_check", length = 128)
	private @Nullable String check;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "yui_prompt_answerers", joinColumns = @JoinColumn(name = "prompt_key"))
	@Column(name = "member_id", nullable = false)
	private @NotNull Set<Long> members = new HashSet<>();

	/**
	 * @param answerers who may answer, as the row keeps them
	 */
	public PromptAnswerersEmbeddable(@NotNull Answerers answerers) {
		switch (answerers) {
			case Answerers.Members fixed -> {
				kind = Kind.MEMBERS;
				members.addAll(fixed.getIds());
			}
			case Answerers.Checked checked -> {
				kind = Kind.CHECK;
				check = checked.getCheck();
			}
			case Answerers.Anyone ignored -> kind = Kind.ANYONE;
		}
	}

	/**
	 * @return who may answer, as the row keeps them
	 * @throws IllegalStateException when the row keeps a question without them
	 */
	public @NotNull Answerers toAnswerers() {
		if (kind == null) throw new IllegalStateException("A kept question names no answerers");

		return switch (kind) {
			case MEMBERS -> Answerers.members(members);
			case CHECK -> Answerers.check(Objects.requireNonNull(check, "A kept answerer check has no id"));
			case ANYONE -> Answerers.anyone();
		};
	}

	/**
	 * Which of {@link Answerers} a row keeps, as its {@code answerers} column spells it.
	 */
	enum Kind {
		MEMBERS,
		CHECK,
		ANYONE
	}
}
