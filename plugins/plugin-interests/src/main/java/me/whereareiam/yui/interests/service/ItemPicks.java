package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.interests.condition.GroupChecks;
import me.whereareiam.yui.interests.entity.ItemPickEntity;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.model.Item;
import me.whereareiam.yui.interests.repository.ItemPickRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Owns the items each member picked: keeps them in {@code interests_item_picks} with whether their group is shown to the
 * member, and answers Yui, as a {@link FactSource}, that a member holds the role of each picked item of a shown group.
 * Each change of what counts as picked is announced through {@link Facts}. A picked item of a group that stops being
 * shown is kept and counts again once the group is shown again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ItemPicks implements FactSource {
	/**
	 * The fact, named as the condition that reads it.
	 */
	public static final String FACT = "interests:picked";

	private final ItemPickRepository picks;
	private final ObjectProvider<Groups> groups;
	private final GroupChecks checks;
	private final Facts facts;

	@Override
	public @NotNull String fact() {
		return FACT;
	}

	@Override
	public @NotNull List<FactRole> roles(long member) {
		Set<String> active = active(member);

		return groups.getObject().all().values().stream()
				.flatMap(group -> group.getItems().entrySet().stream())
				.filter(item -> item.getValue().getRole() != null)
				.map(item -> new FactRole(item.getValue().getRole(), active.contains(item.getKey()), item.getKey()))
				.toList();
	}

	/**
	 * @return the role of an item, empty when the item has none or no group offers it
	 */
	public @NotNull Optional<RoleRef> role(@NotNull String item) {
		return groups.getObject().item(item).map(Item::getRole);
	}

	@Override
	public void forget(long member) {
		picks.findByUserId(member).forEach(row -> picks.deleteById(new ItemPickEntity.Key(member, row.getItem())));
	}

	/**
	 * @return every item the member picked, those of hidden groups included
	 */
	public @NotNull Set<String> picked(long member) {
		return picks.findByUserId(member).stream().map(ItemPickEntity::getItem).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/**
	 * @return the items that count as picked: those of groups shown to the member
	 */
	public @NotNull Set<String> active(long member) {
		return picks.findByUserId(member).stream()
				.filter(ItemPickEntity::isShown)
				.map(ItemPickEntity::getItem)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/**
	 * @return the ids of the groups shown to the member now, in the order they are asked, once their conditions are
	 * checked
	 */
	public @NotNull CompletableFuture<List<String>> shownGroups(long member) {
		List<String> ids = groups.getObject().ids();
		List<CompletableFuture<Boolean>> shown = ids.stream().map(group -> checks.holds(group, member)).toList();

		return logged(member, "find the groups shown to", CompletableFuture.allOf(shown.toArray(CompletableFuture[]::new))
				.thenApply(done -> IntStream.range(0, ids.size())
						.filter(index -> shown.get(index).getNow(false))
						.mapToObj(ids::get)
						.toList()));
	}

	/**
	 * Makes the member's picks of one group the given items, of those the group offers and at most as many as it
	 * allows; the groups that follow from them are shown or hidden.
	 *
	 * @return completes once the picks are settled and announced
	 */
	public @NotNull CompletableFuture<Void> pick(long member, @NotNull String group, @NotNull Collection<String> items) {
		Group offered = groups.getObject().group(group).orElse(null);
		if (offered == null) return CompletableFuture.completedFuture(null);

		Set<String> wanted = offered.getItems().keySet().stream().filter(items::contains).limit(offered.most()).collect(Collectors.toSet());
		Set<String> before = active(member);
		for (ItemPickEntity row : picks.findByUserId(member))
			if (offered.getItems().containsKey(row.getItem()) && !wanted.contains(row.getItem()))
				picks.deleteById(new ItemPickEntity.Key(member, row.getItem()));
		Set<String> had = picked(member);
		for (String item : wanted)
			if (!had.contains(item)) picks.save(new ItemPickEntity(member, item, true));

		return logged(member, "settle the picks of", settle(member).thenRun(() -> announce(member, before)));
	}

	/**
	 * Shows or hides the member's picks by the groups shown to them now, such as after another of their facts changed.
	 *
	 * @return completes once the picks are settled and announced
	 */
	public @NotNull CompletableFuture<Void> refresh(long member) {
		Set<String> before = active(member);

		return logged(member, "settle the picks of", settle(member).thenRun(() -> announce(member, before)));
	}

	// Marks each pick shown or hidden by its group, in the order the groups are asked, so a group that follows from
	// another's picks sees them; again until nothing changes, since a group may follow from a later one.
	private CompletableFuture<Void> settle(long member) {
		return pass(member, 0).thenRun(() -> hideOrphans(member, groups.getObject()));
	}

	private CompletableFuture<Void> pass(long member, int pass) {
		if (pass > groups.getObject().all().size()) return CompletableFuture.completedFuture(null);

		return mark(member, groups.getObject().ids(), 0, false)
				.thenCompose(changed -> changed ? pass(member, pass + 1) : CompletableFuture.completedFuture(null));
	}

	// Marks the picks of the group at the index, then of the groups after it, one after the other.
	private CompletableFuture<Boolean> mark(long member, List<String> ids, int index, boolean changed) {
		if (index == ids.size()) return CompletableFuture.completedFuture(changed);

		String group = ids.get(index);
		return checks.holds(group, member).thenCompose(shown -> {
			boolean marked = mark(member, group, shown);

			return mark(member, ids, index + 1, changed || marked);
		});
	}

	// Marks the member's picks of one group shown or hidden; whether any changed.
	private boolean mark(long member, String group, boolean shown) {
		Map<String, ItemPickEntity> rows = rows(member);
		boolean changed = false;
		for (String item : groups.getObject().all().get(group).getItems().keySet()) {
			ItemPickEntity row = rows.get(item);
			if (row == null || row.isShown() == shown) continue;

			picks.save(new ItemPickEntity(member, item, shown));
			changed = true;
		}

		return changed;
	}

	// A pick of an item no group offers any more counts as not picked; its role, unknown now, is the server's to take.
	private void hideOrphans(long member, Groups now) {
		for (ItemPickEntity row : picks.findByUserId(member))
			if (row.isShown() && now.groupOf(row.getItem()).isEmpty()) picks.save(new ItemPickEntity(member, row.getItem(), false));
	}

	// Announces the change, which makes the roles follow, when what counts as picked changed.
	private void announce(long member, Set<String> before) {
		if (!active(member).equals(before)) facts.changed(member, this);
	}

	// Logs a failure where it happens, and hands it on to the caller.
	private static <T> CompletableFuture<T> logged(long member, String what, CompletableFuture<T> future) {
		return future.whenComplete((done, failure) -> {
			if (failure != null) log.warn("[Interests] Could not {} {}: {}", what, member, failure.getMessage(), failure);
		});
	}

	private Map<String, ItemPickEntity> rows(long member) {
		Map<String, ItemPickEntity> rows = new LinkedHashMap<>();
		picks.findByUserId(member).forEach(row -> rows.put(row.getItem(), row));

		return rows;
	}
}
