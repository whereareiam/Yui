package me.whereareiam.yui.links;

import me.whereareiam.yui.links.api.LinkSource;
import me.whereareiam.yui.links.api.model.LinkInvitation;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * A plugin that lets members link accounts, as Links sees it.
 */
public final class FakeSource implements LinkSource {
	private final List<String> names;
	private final List<String> begun = new ArrayList<>();
	private final Set<Long> linked = new HashSet<>();
	private String page;

	public FakeSource(String... names) {
		this.names = List.of(names);
	}

	/**
	 * @return the names members began to link an account of
	 */
	public List<String> begun() {
		return begun;
	}

	/**
	 * Has the source say that the member is linked, when it is asked.
	 */
	public void knows(long member) {
		linked.add(member);
	}

	/**
	 * Has its invitations open a page.
	 */
	public void opens(String address) {
		page = address;
	}

	@Override
	public @NotNull List<String> names() {
		return names;
	}

	@Override
	public @NotNull LinkInvitation invitation(@NotNull String name, long reader) {
		return new LinkInvitation("Link " + name, "How to link it", "Link account", page);
	}

	@Override
	public void begin(@NotNull String name, @NotNull ButtonInteractionEvent click) {
		begun.add(name);
	}

	@Override
	public @NotNull CompletableFuture<Boolean> isLinked(@NotNull String name, long member) {
		return CompletableFuture.completedFuture(linked.contains(member));
	}
}
