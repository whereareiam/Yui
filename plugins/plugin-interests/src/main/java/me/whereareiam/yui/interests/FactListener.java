package me.whereareiam.yui.interests;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.interests.service.ItemPicks;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Another fact of a member changed, such as their languages: the groups that follow from it are shown or hidden, and
 * their picks with them. Interests' own changes are settled where they happen.
 */
@Component
@RequiredArgsConstructor
public class FactListener {
	private final ItemPicks picks;

	@EventListener
	public void onChanged(FactChangedEvent event) {
		if (!ItemPicks.FACT.equals(event.getFact())) picks.refresh(event.getMember());
	}
}
