package me.whereareiam.yui.api.persistence;

import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A plugin's table in memory, for tests of the classes that read and change it through a Spring Data repository: the
 * rows by id, in the order they were first saved, with the methods Spring Data's repositories have, so a repository
 * that declares only those is made by naming it, and a query of its own is one filter.
 *
 * <pre>{@code
 * final class Picks extends InMemoryRepository<TopicPickEntity, TopicPickEntity.Key> implements TopicPickRepository {
 *     Picks() {
 *         super(pick -> new TopicPickEntity.Key(pick.getUserId(), pick.getTopic()));
 *     }
 *
 *     public List<TopicPickEntity> findByUserId(Long userId) {
 *         return findAll(pick -> pick.getUserId().equals(userId));
 *     }
 * }
 * }</pre>
 *
 * @param <T>  the entity
 * @param <ID> its id, the type the repository names
 */
public abstract class InMemoryRepository<T, ID> {
	private final Map<ID, T> rows = new LinkedHashMap<>();
	private final Function<T, ID> id;

	/**
	 * @param id gives an entity's id, as its {@code @Id} fields or {@code @IdClass} make it
	 */
	protected InMemoryRepository(@NotNull Function<T, ID> id) {
		this.id = id;
	}

	/**
	 * @param entity the row, replacing the one of its id
	 * @return the row
	 */
	public @NotNull T save(@NotNull T entity) {
		rows.put(id.apply(entity), entity);

		return entity;
	}

	public @NotNull Optional<T> findById(@NotNull ID key) {
		return Optional.ofNullable(rows.get(key));
	}

	public boolean existsById(@NotNull ID key) {
		return rows.containsKey(key);
	}

	public @NotNull List<T> findAll() {
		return List.copyOf(rows.values());
	}

	public long count() {
		return rows.size();
	}

	public void deleteById(@NotNull ID key) {
		rows.remove(key);
	}

	public void delete(@NotNull T entity) {
		rows.remove(id.apply(entity));
	}

	/**
	 * @param filter which rows a query of the repository's own selects
	 * @return those rows, in the order they were first saved
	 */
	protected @NotNull List<T> findAll(@NotNull Predicate<T> filter) {
		return rows.values().stream().filter(filter).toList();
	}
}
