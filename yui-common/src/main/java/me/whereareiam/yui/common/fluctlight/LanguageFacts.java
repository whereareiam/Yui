package me.whereareiam.yui.common.fluctlight;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageAddedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageRemovedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightLanguageChangedEvent;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * The languages a member speaks, as a fact: each language of {@code languages.yml} with a role gives that role to
 * whoever speaks it. A changed language is announced once it is committed; clearing a profile resets the languages
 * itself, so there is nothing else to forget.
 */
@Component
@RequiredArgsConstructor
public class LanguageFacts implements FactSource {
	/**
	 * The fact, as its condition names it.
	 */
	public static final String FACT = "language";

	private final @NotNull FluctlightService fluctlights;
	private final @NotNull LanguagesProvider languages;
	private final @NotNull Facts facts;

	@Override
	public @NotNull String fact() {
		return FACT;
	}

	@Override
	public @NotNull List<FactRole> roles(long member) {
		return fluctlights.get(member).map(this::roles).orElse(List.of());
	}

	@Override
	public void forget(long member) {
		// The clear that forgets a member resets their languages.
	}

	@TransactionalEventListener
	public void onLanguageChanged(@NotNull FluctlightLanguageChangedEvent event) {
		facts.changed(event.getFluctlight().getId(), this);
	}

	@TransactionalEventListener
	public void onAdditionalLanguageAdded(@NotNull FluctlightAdditionalLanguageAddedEvent event) {
		facts.changed(event.getFluctlight().getId(), this);
	}

	@TransactionalEventListener
	public void onAdditionalLanguageRemoved(@NotNull FluctlightAdditionalLanguageRemovedEvent event) {
		facts.changed(event.getFluctlight().getId(), this);
	}

	private List<FactRole> roles(Fluctlight fluctlight) {
		Languages listed = languages.get();

		return listed.all().keySet().stream()
				.flatMap(language -> listed.role(language).stream()
						.map(role -> new FactRole(role, fluctlight.speaks(language), language.getLocale())))
				.toList();
	}
}
