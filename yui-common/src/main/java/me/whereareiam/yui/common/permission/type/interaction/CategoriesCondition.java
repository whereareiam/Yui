package me.whereareiam.yui.common.permission.type.interaction;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code categories: socialismus}: the interaction happened in a channel of one of the listed categories, each an
 * Atlas name or an id; in a thread, the category of the channel it is in counts.
 */
@Component
@RequiredArgsConstructor
public final class CategoriesCondition implements ConditionType.Single<Interaction, CategoriesCondition.Settings> {
	private final @NotNull Atlas atlas;

	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The categories the interaction's channel may be in.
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
	public @NotNull Class<Interaction> subject() {
		return Interaction.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Interaction subject, @NotNull Settings settings) {
		Long category = category(subject.getGuildChannel());
		if (category == null) return Outcome.when(false);

		return Outcome.when(settings.getCategories().stream().anyMatch(listed -> atlas.ids(listed).contains(category)));
	}

	private static @Nullable Long category(@Nullable GuildChannel channel) {
		if (channel == null) return null;
		if (channel instanceof ThreadChannel thread && thread.getParentChannel() instanceof ICategorizableChannel parent)
			return parent.getParentCategoryIdLong() == 0 ? null : parent.getParentCategoryIdLong();
		if (channel instanceof ICategorizableChannel categorizable)
			return categorizable.getParentCategoryIdLong() == 0 ? null : categorizable.getParentCategoryIdLong();

		return null;
	}
}
