package me.whereareiam.yui.common.authority.layout;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.type.authority.DeclaredChannelType;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.StandardGuildMessageChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import net.dv8tion.jda.api.requests.restaction.order.OrderAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Makes Discord's channels what {@code channels.yml} declares: makes each missing category and channel, keeps its name,
 * topic, category and order, and replaces a channel whose type changed. What Yui made that left the file is found, for
 * an operator to confirm deleting; channels Yui did not make are never touched. Runs on Authority's thread.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChannelLayout {
	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull TextService texts;
	private final @NotNull AuthorityAudit audit;

	/**
	 * Brings Discord in line with the layout.
	 *
	 * @return the Discord id of every category and channel of the layout, by key
	 */
	public @NotNull Map<DeclaredKey, Long> apply(@NotNull DeclaredLayout layout) {
		Guild guild = guild();
		if (guild == null) return Map.of();

		Map<DeclaredKey, Long> made = made();
		Map<DeclaredKey, Long> ids = new LinkedHashMap<>();
		Map<DeclaredKey, Category> categories = new LinkedHashMap<>();

		for (DeclaredLayout.Item item : layout.categories()) {
			Category category = Optional.ofNullable(made.get(item.getKey())).map(guild::getCategoryById).orElse(null);
			if (category == null) category = create(item, guild.createCategory(name(item)));
			else rename(item, category);

			categories.put(item.getKey(), category);
			ids.put(item.getKey(), category.getIdLong());
		}

		for (DeclaredLayout.Item item : layout.channels()) {
			Category parent = item.getCategory() == null ? null : categories.get(item.getCategory());
			GuildChannel channel = Optional.ofNullable(made.get(item.getKey())).map(guild::getGuildChannelById).orElse(null);
			if (channel != null && channel.getType() != type(item.getType())) {
				log.info("[Authority] {} became a {}; its old channel waits to be deleted", item.getKey().getName(), item.getType());
				persistence.forgetChannel(item.getKey().stored());
				persistence.madeChannel(DeclaredKey.retired(channel.getIdLong()).stored(), channel.getIdLong());
				channel = null;
			}

			if (channel == null) channel = create(item, creation(guild, parent, item));
			else keep(item, channel, parent);
			ids.put(item.getKey(), channel.getIdLong());
		}

		order(guild, layout, categories, ids);

		return ids;
	}

	/**
	 * Deletes a category or channel Yui made, as an operator confirmed.
	 */
	public void delete(@NotNull Leftover leftover, @NotNull String confirmer) {
		Guild guild = guild();
		GuildChannel channel = guild == null ? null : guild.getGuildChannelById(leftover.getChannel());
		if (channel != null) channel.delete().reason("Left channels.yml; " + confirmer + " confirmed").complete();

		forget(leftover);
		audit.deleted(leftover.getName(), confirmer);
		log.info("[Authority] Deleted {}, as {} confirmed", leftover.getName(), confirmer);
	}

	/**
	 * Leaves a category or channel an operator declined deleting as it is, and stops keeping it.
	 */
	public void letGo(@NotNull Leftover leftover) {
		forget(leftover);
		log.info("[Authority] Let go of {}: it stays as it is", leftover.getName());
	}

	/**
	 * Finds what Yui made that left the file; what is already gone from Discord is forgotten.
	 *
	 * @return the leftovers, which wait for an operator
	 */
	public @NotNull List<Leftover> leftovers(@NotNull DeclaredLayout layout) {
		Guild guild = guild();
		if (guild == null) return List.of();

		List<Leftover> leftovers = new ArrayList<>();
		made().forEach((key, id) -> {
			if (layout.keys().contains(key)) return;

			GuildChannel channel = guild.getGuildChannelById(id);
			if (channel == null) forget(new Leftover(key, id, key.getName()));
			else leftovers.add(new Leftover(key, id, channel.getName()));
		});

		return leftovers;
	}

	private void forget(Leftover leftover) {
		persistence.forgetChannel(leftover.getKey().stored());
		persistence.forgetChannelOverwrites(leftover.getChannel());
	}

	private <T extends GuildChannel> T create(DeclaredLayout.Item item, ChannelAction<T> action) {
		T channel = action.reason("Declared in channels.yml as " + item.getKey().getName()).complete();
		persistence.madeChannel(item.getKey().stored(), channel.getIdLong());
		audit.created(channel, item.getKey().getName());
		log.info("[Authority] Made {} for {}", channel.getName(), item.getKey().getName());

		return channel;
	}

	private ChannelAction<? extends GuildChannel> creation(Guild guild, @Nullable Category parent, DeclaredLayout.Item item) {
		String name = name(item);
		ChannelAction<? extends GuildChannel> action = switch (Objects.requireNonNull(item.getType())) {
			case TEXT -> parent == null ? guild.createTextChannel(name) : parent.createTextChannel(name);
			case ANNOUNCEMENT -> parent == null ? guild.createNewsChannel(name) : parent.createNewsChannel(name);
			case FORUM -> parent == null ? guild.createForumChannel(name) : parent.createForumChannel(name);
			case VOICE -> parent == null ? guild.createVoiceChannel(name) : parent.createVoiceChannel(name);
			case STAGE -> parent == null ? guild.createStageChannel(name) : parent.createStageChannel(name);
		};
		String topic = topic(item);
		if (topic != null && hasTopic(item.getType())) action = action.setTopic(topic);

		return action;
	}

	private void rename(DeclaredLayout.Item item, GuildChannel channel) {
		String name = name(item);
		if (sameName(item.getType(), name, channel.getName())) return;

		channel.getManager().setName(name).reason("Named in channels.yml").complete();
	}

	// Its name, topic and category, each changed only when it differs.
	private void keep(DeclaredLayout.Item item, GuildChannel channel, @Nullable Category parent) {
		rename(item, channel);

		String topic = Objects.requireNonNullElse(topic(item), "");
		if (channel instanceof StandardGuildMessageChannel message && !topic.equals(Objects.toString(message.getTopic(), "")))
			message.getManager().setTopic(topic).reason("Topic in channels.yml").complete();
		if (channel instanceof ForumChannel forum && !topic.equals(Objects.toString(forum.getTopic(), "")))
			forum.getManager().setTopic(topic).reason("Topic in channels.yml").complete();

		long parentId = parent == null ? 0 : parent.getIdLong();
		if (channel instanceof ICategorizableChannel placed && placed.getParentCategoryIdLong() != parentId)
			placed.getManager().setParent(parent).reason("Category in channels.yml").complete();
	}

	// Categories in the file's order, and Yui's channels in the file's order within each category, in the places they hold.
	private void order(Guild guild, DeclaredLayout layout, Map<DeclaredKey, Category> categories, Map<DeclaredKey, Long> ids) {
		List<GuildChannel> declaredCategories = new ArrayList<>(categories.values());
		sort(guild.modifyCategoryPositions(), declaredCategories);

		for (Map.Entry<DeclaredKey, Category> category : categories.entrySet()) {
			List<GuildChannel> inside = layout.channels().stream()
					.filter(item -> category.getKey().equals(item.getCategory()))
					.map(item -> guild.getGuildChannelById(ids.get(item.getKey())))
					.filter(Objects::nonNull)
					.toList();
			sort(category.getValue().modifyTextChannelPositions(), inside);
			sort(category.getValue().modifyVoiceChannelPositions(), inside);
		}
	}

	private static void sort(OrderAction<GuildChannel, ?> action, List<? extends GuildChannel> wanted) {
		List<GuildChannel> current = new ArrayList<>(action.getCurrentOrder());
		List<Integer> slots = new ArrayList<>();
		List<GuildChannel> ours = new ArrayList<>();
		for (GuildChannel channel : wanted) {
			int slot = current.indexOf(channel);
			if (slot < 0) continue;
			slots.add(slot);
			ours.add(channel);
		}
		slots.sort(Integer::compare);

		List<GuildChannel> target = new ArrayList<>(current);
		for (int index = 0; index < slots.size(); index++) target.set(slots.get(index), ours.get(index));
		if (target.equals(current)) return;

		for (int index = 0; index < target.size(); index++) action.selectPosition(target.get(index)).moveTo(index);
		action.complete();
	}

	private Map<DeclaredKey, Long> made() {
		Map<DeclaredKey, Long> made = new HashMap<>();
		persistence.madeChannels().forEach((stored, id) -> DeclaredKey.parse(stored).ifPresent(key -> made.put(key, id)));
		return made;
	}

	private String name(DeclaredLayout.Item item) {
		return text(item, "name").orElse(item.getKey().getName());
	}

	private @Nullable String topic(DeclaredLayout.Item item) {
		return text(item, "topic").orElse(null);
	}

	// A text of messages/<locale>/channels.yml, in Yui's own language: Discord shows one name to everyone.
	private Optional<String> text(DeclaredLayout.Item item, String field) {
		String section = item.isCategory() ? "categories" : "channels";
		Message message = Message.of("channels." + section + "." + item.getKey().getName() + "." + field);
		return texts.has(message) ? Optional.of(texts.resolve(message, settings.getObject().getLocale())) : Optional.empty();
	}

	private @Nullable Guild guild() {
		String id = settings.getObject().getGuild();
		return id == null ? null : jda.getGuildById(id);
	}

	private static ChannelType type(@Nullable DeclaredChannelType type) {
		if (type == null) return ChannelType.CATEGORY;

		return switch (type) {
			case TEXT -> ChannelType.TEXT;
			case ANNOUNCEMENT -> ChannelType.NEWS;
			case FORUM -> ChannelType.FORUM;
			case VOICE -> ChannelType.VOICE;
			case STAGE -> ChannelType.STAGE;
		};
	}

	private static boolean hasTopic(@Nullable DeclaredChannelType type) {
		return type == DeclaredChannelType.TEXT || type == DeclaredChannelType.ANNOUNCEMENT || type == DeclaredChannelType.FORUM;
	}

	// Discord writes the names of text-like channels in lower case with dashes for spaces.
	private static boolean sameName(@Nullable DeclaredChannelType type, String wanted, String actual) {
		Function<String, String> discord = hasTopic(type) ? name -> name.toLowerCase(Locale.ROOT).replace(' ', '-') : Function.identity();
		return discord.apply(wanted).equals(actual);
	}

	/**
	 * A category or channel Yui made that is no longer in the file.
	 */
	@Value
	public static class Leftover {
		/**
		 * Its key, as Yui stores it.
		 */
		@NotNull DeclaredKey key;

		/**
		 * The channel, by id.
		 */
		long channel;

		/**
		 * Its name.
		 */
		@NotNull String name;
	}
}
