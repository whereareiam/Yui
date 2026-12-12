package me.whereareiam.yui.interests.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.service.GroupPage;
import me.whereareiam.yui.interests.service.ItemPicks;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The pages of the interests step on the onboarding message: which group each member is on, and what a pick, Back or
 * Next does. The groups shown are found again on every move, since a pick may show or hide the groups after it. After
 * a restart a member starts again on the first group, their picks kept.
 */
@Component
@RequiredArgsConstructor
public class OnboardingPages {
	static final String PICK = "page";
	static final String BACK = "page-back";
	static final String NEXT = "page-next";

	private static final Words WORDS = new GeneratedWords();

	private final OnboardingService onboarding;
	private final InteractionService interactions;
	private final FluctlightService fluctlights;
	private final ItemPicks picks;
	private final GroupPage page;
	private final TextService texts;
	private final Map<Long, String> current = new ConcurrentHashMap<>();

	/**
	 * Shows the first group shown to the member.
	 *
	 * @return completes with false when no group is shown to them, and the step goes on
	 */
	public @NotNull CompletableFuture<Boolean> first(long member, @NotNull String session) {
		return picks.shownGroups(member).thenApply(shown -> {
			if (shown.isEmpty()) return false;

			show(member, session, shown.getFirst(), shown);

			return true;
		});
	}

	/**
	 * The member picked in the menu of the group they are on: saved, and the page shown again.
	 */
	public @NotNull CompletableFuture<Void> pick(long member, @NotNull String session, @NotNull String group, @NotNull List<String> items) {
		return picks.pick(member, group, items).thenCompose(saved -> picks.shownGroups(member)).thenAccept(shown -> {
			if (!shown.isEmpty()) show(member, session, shown.contains(group) ? group : shown.getFirst(), shown);
		});
	}

	/**
	 * The member went back a page.
	 */
	public @NotNull CompletableFuture<Void> back(long member, @NotNull String session) {
		return picks.shownGroups(member).thenAccept(shown -> {
			int at = shown.indexOf(current.get(member));
			if (at > 0) show(member, session, shown.get(at - 1), shown);
		});
	}

	/**
	 * The member went on.
	 *
	 * @return completes with true when they were on the last group, and the step is done
	 */
	public @NotNull CompletableFuture<Boolean> next(long member, @NotNull String session) {
		String on = current.get(member);
		if (on != null && !page.complete(member, on)) return CompletableFuture.completedFuture(false);

		return picks.shownGroups(member).thenApply(shown -> {
			int at = shown.indexOf(on);
			if (at + 1 < shown.size()) {
				show(member, session, shown.get(at + 1), shown);
				return false;
			}

			current.remove(member);

			return true;
		});
	}

	private void show(long member, String session, String group, List<String> shown) {
		Fluctlight fluctlight = fluctlights.get(member).orElse(null);
		if (fluctlight == null) return;

		current.put(member, group);
		ComponentAttributes attributes = JourneyKeys.forSession(session, member).with(GroupPage.GROUP, group);
		List<Button> buttons = new ArrayList<>();
		if (shown.indexOf(group) > 0)
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, BACK, texts.resolve(WORDS.back(), fluctlight), attributes));
		buttons.add(interactions.createButton(ButtonStyle.SUCCESS, NEXT, texts.resolve(WORDS.next(), fluctlight), attributes)
				.withDisabled(!page.complete(member, group)));

		onboarding.show(member, page.embed(fluctlight, group), List.of(
				ActionRow.of(page.menu(fluctlight, group, PICK, attributes)),
				ActionRow.of(buttons)
		));
	}
}
