package me.whereareiam.yui.common.permission.type.location;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.permission.Location;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code categories: socialismus}: the member acts in a channel of one of the listed categories, each an
 * Atlas name or an id; in a thread, the category of the channel it is in counts.
 */
@Component
@RequiredArgsConstructor
public final class CategoriesCondition implements ConditionType.Single<Location, CategoriesCondition.Settings> {
	private final @NotNull Atlas atlas;

	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The categories the channel may be in.
		 */
		private final @NotNull List<CategoryRef> categories;

		@JsonCreator
		private Settings(@JsonProperty("categories") @NotNull List<CategoryRef> categories) {
			this.categories = categories;
		}
	}

	@Override
	public @NotNull String name() {
		return "categories";
	}

	@Override
	public @NotNull Class<Location> subject() {
		return Location.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Location subject, @NotNull Settings settings) {
		Long category = subject.channel().map(CategoriesCondition::category).orElse(null);
		if (category == null) return Outcome.when(false);

		return Outcome.when(settings.getCategories().stream().anyMatch(listed -> atlas.ids(listed).contains(category)));
	}

	private static @Nullable Long category(Channel channel) {
		if (channel instanceof ThreadChannel thread && thread.getParentChannel() instanceof ICategorizableChannel parent)
			return parent.getParentCategoryIdLong() == 0 ? null : parent.getParentCategoryIdLong();
		if (channel instanceof ICategorizableChannel categorizable)
			return categorizable.getParentCategoryIdLong() == 0 ? null : categorizable.getParentCategoryIdLong();

		return null;
	}
}
