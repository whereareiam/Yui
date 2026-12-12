package me.whereareiam.yui.interests.model;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The files of {@code plugins/interests/groups/}, each a group by its file's name, in the order they are asked. An
 * item's id is unique across the groups, since {@code interests:picked} names items alone; the ids of groups and items
 * are checked as the files are read.
 */
public class Groups {
	/**
	 * The most items a group may have: what one Discord menu offers.
	 */
	public static final int MOST_ITEMS = 25;

	private final Map<String, Group> groups;
	private final Map<String, String> owners;

	public Groups() {
		this(Map.of());
	}

	/**
	 * @param groups the groups by their files' names
	 * @throws IllegalArgumentException when two groups have the same item, a group has more than 25 items, or its
	 *                                  {@code min} or {@code max} cannot be met
	 */
	public Groups(@NotNull Map<String, Group> groups) {
		Map<String, String> owners = new HashMap<>();
		groups.forEach((id, group) -> {
			if (group.getItems().size() > MOST_ITEMS)
				throw new IllegalArgumentException("The group groups/" + id + " has more than " + MOST_ITEMS + " items");
			if (group.getMin() < 0 || group.getMin() > group.most())
				throw new IllegalArgumentException("The group groups/" + id + " asks for " + group.getMin() + " of " + group.most());
			if (group.getMax() != null && group.getMax() < 1)
				throw new IllegalArgumentException("The group groups/" + id + " allows at most " + group.getMax() + " items");

			group.getItems().keySet().forEach(item -> {
				String other = owners.putIfAbsent(item, id);
				if (other != null) throw new IllegalArgumentException("The item " + item + " is in groups/" + other + " and groups/" + id);
			});
		});

		Map<String, Group> ordered = new LinkedHashMap<>();
		Comparator<Map.Entry<String, Group>> asked = Comparator.comparingInt(entry -> entry.getValue().getOrder());
		groups.entrySet().stream()
				.sorted(asked.thenComparing(Map.Entry::getKey))
				.forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
		this.groups = Collections.unmodifiableMap(new LinkedHashMap<>(ordered));
		this.owners = Map.copyOf(owners);
	}

	/**
	 * @return every group by id, in the order they are asked
	 */
	public @NotNull Map<String, Group> all() {
		return groups;
	}

	/**
	 * @return the ids of the groups, in the order they are asked
	 */
	public @NotNull List<String> ids() {
		return List.copyOf(groups.keySet());
	}

	public @NotNull Optional<Group> group(@NotNull String id) {
		return Optional.ofNullable(groups.get(id));
	}

	/**
	 * @return the id of the group the item belongs to
	 */
	public @NotNull Optional<String> groupOf(@NotNull String item) {
		return Optional.ofNullable(owners.get(item));
	}

	public @NotNull Optional<Item> item(@NotNull String item) {
		return groupOf(item).map(groups::get).map(group -> group.getItems().get(item));
	}
}
