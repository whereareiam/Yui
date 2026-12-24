package me.whereareiam.yui.links.member;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.links.api.LinkService;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.links.member.model.LinkEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

/**
 * Takes what the sources say into {@link LinkedMembers}, and tells the rest of Links.
 */
@Service
@RequiredArgsConstructor
public class DefaultLinkService implements LinkService {
	private final @NotNull LinkedMembers members;
	private final @NotNull ApplicationEventPublisher events;

	@Override
	public void linked(@NotNull LinkTarget target, long member, @NotNull String account) {
		members.add(target, member, account);
		events.publishEvent(new LinkEvent.Linked(target, member));
	}

	@Override
	public void unlinked(@NotNull LinkTarget target, long member, @NotNull String account) {
		members.remove(target, member, account);
	}

	@Override
	public void replace(@NotNull LinkTarget target, @NotNull Map<Long, Set<String>> links) {
		members.replace(target, links);
		events.publishEvent(new LinkEvent.Listed(target));
	}
}
