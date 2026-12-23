package me.whereareiam.yui.common.fact;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.fluctlight.FluctlightClearedEvent;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * A cleared profile ({@code /clear}) has every source forget the member, in the clear's transaction so that whoever
 * listens for the clear afterwards finds the facts gone, and each fact is announced as changed.
 */
@Component
@RequiredArgsConstructor
class FactClearing {
	private final @NotNull FactSources sources;
	private final @NotNull Facts facts;

	@EventListener
	public void onCleared(@NotNull FluctlightClearedEvent event) {
		long member = event.getFluctlight().getId();
		for (FactSource source : sources.all())
			if (sources.forget(source, member)) facts.changed(member, source);
	}
}
