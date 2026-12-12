package me.whereareiam.yui.common.fact;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Announces changed facts as {@link FactChangedEvent}s, which {@link FactRoleKeeper} makes the roles follow.
 */
@Service
@RequiredArgsConstructor
public class DefaultFacts implements Facts {
	private final @NotNull ApplicationEventPublisher events;

	@Override
	public void changed(long member, @NotNull FactSource source) {
		events.publishEvent(new FactChangedEvent(member, source.fact()));
	}
}
