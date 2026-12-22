package me.whereareiam.yui.common.fluctlight;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageAddedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageRemovedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightLanguageChangedEvent;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.installation.api.Installation;
import me.whereareiam.yui.installation.api.model.Server;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Has the languages a person speaks follow them through every server: a change made here is told to the others once it
 * is stored, and one made elsewhere drops what this server remembers and brings its language roles up to date.
 */
@Component
@RequiredArgsConstructor
public class SharedLanguages {
	private final @NotNull Installation installation;
	private final @NotNull Server server;
	private final @NotNull FluctlightCache cache;
	private final @NotNull LanguageFacts facts;

	@TransactionalEventListener
	public void onLanguageChanged(@NotNull FluctlightLanguageChangedEvent event) {
		tell(event.getFluctlight());
	}

	@TransactionalEventListener
	public void onAdditionalLanguageAdded(@NotNull FluctlightAdditionalLanguageAddedEvent event) {
		tell(event.getFluctlight());
	}

	@TransactionalEventListener
	public void onAdditionalLanguageRemoved(@NotNull FluctlightAdditionalLanguageRemovedEvent event) {
		tell(event.getFluctlight());
	}

	/**
	 * Learns that a person changed their languages in another server.
	 *
	 * @param person the person's user id
	 */
	public void changedElsewhere(long person) {
		cache.invalidate(person);
		facts.changed(person);
	}

	private void tell(Fluctlight fluctlight) {
		installation.languagesChanged(fluctlight.getId(), server);
	}
}
