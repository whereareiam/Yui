package me.whereareiam.yui.common.authority.layout;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.dv8tion.jda.api.requests.restaction.order.OrderAction;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Puts what Yui keeps in the order its files give, in the places those things hold now, so what Yui does not keep stays
 * where it is: channels within a category, categories, roles.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OrderSlots {
	/**
	 * Orders the action's entities: the wanted ones in their order, in the slots they hold, the others as they are.
	 *
	 * @param action the order of every entity of the kind
	 * @param wanted Yui's own, in the order wanted; one the action does not hold is left out
	 * @param <T>    the entities' type
	 */
	public static <T> void sort(@NotNull OrderAction<T, ?> action, @NotNull List<? extends T> wanted) {
		List<T> current = new ArrayList<>(action.getCurrentOrder());
		List<T> target = target(current, wanted);
		if (target.equals(current)) return;

		for (int index = 0; index < target.size(); index++) action.selectPosition(target.get(index)).moveTo(index);
		action.complete();
	}

	/**
	 * @param current every entity in its order now
	 * @param wanted  Yui's own, in the order wanted
	 * @param <T>     the entities' type
	 * @return every entity in the order wanted: Yui's own in the slots they hold, the others where they are
	 */
	public static <T> @NotNull List<T> target(@NotNull List<T> current, @NotNull List<? extends T> wanted) {
		List<Integer> slots = new ArrayList<>();
		List<T> ours = new ArrayList<>();
		for (T entity : wanted) {
			int slot = current.indexOf(entity);
			if (slot < 0) continue;

			slots.add(slot);
			ours.add(entity);
		}
		slots.sort(Integer::compare);

		List<T> target = new ArrayList<>(current);
		for (int index = 0; index < slots.size(); index++) target.set(slots.get(index), ours.get(index));

		return target;
	}
}
