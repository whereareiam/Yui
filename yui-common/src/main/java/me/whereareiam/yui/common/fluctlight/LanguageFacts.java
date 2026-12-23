package me.whereareiam.yui.common.fluctlight;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageAddedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageRemovedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightLanguageChangedEvent;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * The languages a member speaks, as a fact. A changed language is announced once it is committed. The languages
 * are the person's, in every server they share with Yui, so clearing a member's profile in one keeps them.
 */
@Component
@RequiredArgsConstructor
public class LanguageFacts implements FactSource {
	/**
	 * The fact, as its condition names it.
	 */
	public static final String FACT = "language";

	private final @NotNull Facts facts;

	@Override
	public @NotNull String fact() {
		return FACT;
	}

	@Override
	public void forget(long member) {
		// A person's languages follow them through every server; what one server forgets is not theirs to lose.
	}

	@TransactionalEventListener
	public void onLanguageChanged(@NotNull FluctlightLanguageChangedEvent event) {
		changed(event.getFluctlight().getId());
	}

	@TransactionalEventListener
	public void onAdditionalLanguageAdded(@NotNull FluctlightAdditionalLanguageAddedEvent event) {
		changed(event.getFluctlight().getId());
	}

	@TransactionalEventListener
	public void onAdditionalLanguageRemoved(@NotNull FluctlightAdditionalLanguageRemovedEvent event) {
		changed(event.getFluctlight().getId());
	}

	/**
	 * Announces that the languages a member speaks changed.
	 */
	void changed(long member) {
		facts.changed(member, this);
	}
}
