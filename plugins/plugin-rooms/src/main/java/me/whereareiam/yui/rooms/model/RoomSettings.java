package me.whereareiam.yui.rooms.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.rooms.type.Departure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code plugins/rooms/rooms.yml}: the doors members join to open a room, where every room opens, what a
 * member's first room starts with, how long Yui waits for an owner it asked, how many presets a member keeps, and the
 * embed a room's panel is drawn with. How long an empty room stays is {@code defaults.voice.empty} of
 * {@code conversations.yml}, since a room is a voice conversation. A part of its own is read through the constructor
 * marked {@code @JsonCreator}; the one without parameters holds its defaults.
 *
 * <pre>{@code
 * doors: [new-room]
 * category: rooms
 * defaults:
 *   limit: 0
 *   leaving: pass-on
 * waits:
 *   answer: 2m
 * presets: 5
 * embeds:
 *   panel: { extends: primary, color: "#8a5cf6" }
 * }</pre>
 */
@Getter
@Builder
@Jacksonized
@AllArgsConstructor
public class RoomSettings {
	/**
	 * The most presets the panel's menu can list, besides saving and deleting.
	 */
	public static final int PRESETS_MOST = 23;

	/**
	 * The voice channels that open a room for the member who joins them, by Atlas name or id, in any category.
	 */
	@Singular(ignoreNullCollections = true)
	private final @NotNull List<ChannelRef> doors;

	/**
	 * The category every room opens in, through a door, {@code /room} or {@code rooms:open}, by Atlas name or id; null for
	 * the category of the door a room was opened through, or the first door's for {@code /room} and {@code rooms:open},
	 * and without a door the categories of {@code defaults.voice} in {@code conversations.yml}.
	 */
	private final @Nullable CategoryRef category;

	@Builder.Default
	@JsonSetter(nulls = Nulls.SKIP)
	private final @NotNull Defaults defaults = new Defaults();

	@Builder.Default
	@JsonSetter(nulls = Nulls.SKIP)
	private final @NotNull Waits waits = new Waits();

	@Builder.Default
	@JsonSetter(nulls = Nulls.SKIP)
	private final int presets = 5;

	@Builder.Default
	@JsonSetter(nulls = Nulls.SKIP)
	private final @NotNull MessageEmbeds embeds = new MessageEmbeds();

	/**
	 * @return the most presets a member keeps, no more than the menu lists
	 */
	public int getPresets() {
		return Math.clamp(presets, 0, PRESETS_MOST);
	}

	/**
	 * What a member's first room starts with, and what happens when an owner leaves until they pick otherwise.
	 * Defaults: no limit, {@code pass-on}.
	 */
	@Getter
	public static class Defaults {
		/**
		 * The member limit; 0 for none.
		 */
		private final int limit;

		/**
		 * What happens when the owner leaves and others stay; also what an owner Yui asked and who did not answer gets.
		 */
		private final @NotNull Departure leaving;

		public Defaults() {
			this(0, Departure.PASS_ON);
		}

		@JsonCreator
		public Defaults(@JsonProperty("limit") int limit, @JsonProperty("leaving") @Nullable Departure leaving) {
			this.limit = Setup.clampLimit(limit);
			this.leaving = leaving == null || leaving == Departure.PASS_TO ? Departure.PASS_ON : leaving;
		}

		/**
		 * @return what happens to a room whose owner Yui asked and who did not answer: {@link #leaving}, or
		 * {@link Departure#PASS_ON} when that is to ask as well
		 */
		public @NotNull Departure unanswered() {
			return leaving == Departure.ASK ? Departure.PASS_ON : leaving;
		}
	}

	/**
	 * How long Yui waits for an owner it asked what happens to their room before the server's default does. Default: 2
	 * minutes.
	 */
	@Getter
	public static class Waits {
		private final @NotNull Duration answer;

		public Waits() {
			this(Duration.ofMinutes(2));
		}

		@JsonCreator
		public Waits(@JsonProperty("answer") @Nullable Duration answer) {
			this.answer = answer == null ? Duration.ofMinutes(2) : answer;
		}

		/**
		 * @return {@link #answer} as Java's duration
		 */
		public @NotNull java.time.Duration answerTime() {
			return java.time.Duration.ofSeconds(answer.getSeconds());
		}
	}

	/**
	 * The embed of each message everyone in a room reads: one of {@code style/embeds.yml} by name, or one written in
	 * place. The texts of {@code messages/<locale>/} are shown where the embed has none of its own.
	 */
	@Getter
	public static class MessageEmbeds {
		/**
		 * A room's panel.
		 */
		private final @NotNull Embed panel;

		public MessageEmbeds() {
			this(null);
		}

		@JsonCreator
		public MessageEmbeds(@JsonProperty("panel") @Nullable Embed panel) {
			this.panel = panel == null ? Embed.of("primary") : panel;
		}
	}
}
