package me.whereareiam.yui.rooms.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.rooms.type.Departure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code plugins/rooms/rooms.yml}: the doors members join to open a room, where every room opens, what a
 * member's first room starts with, how long Yui waits for an owner it asked, and how many presets a member keeps. How
 * long an empty room stays is {@code defaults.voice.empty} of {@code conversations.yml}, since a room is a voice
 * conversation. Yui reads the file through the constructors marked {@code @JsonCreator}; the constructors without
 * parameters hold the defaults.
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
 * }</pre>
 */
@Getter
public class RoomSettings {
	/**
	 * The most presets the panel's menu can list, besides saving and deleting.
	 */
	public static final int PRESETS_MOST = 23;

	/**
	 * The voice channels that open a room for the member who joins them, by Atlas name or id, in any category.
	 */
	private final @NotNull List<ChannelRef> doors;

	/**
	 * The category every room opens in, through a door, {@code /room} or {@code rooms:open}, by Atlas name or id; null for
	 * the category of the door a room was opened through, or the first door's for {@code /room} and {@code rooms:open},
	 * and without a door the categories of {@code defaults.voice} in {@code conversations.yml}.
	 */
	private final @Nullable CategoryRef category;

	private final @NotNull Defaults defaults;

	private final @NotNull Waits waits;

	/**
	 * The most presets a member keeps.
	 */
	private final int presets;

	public RoomSettings() {
		this(List.of(), null, new Defaults(), new Waits(), 5);
	}

	@JsonCreator
	public RoomSettings(
			@JsonProperty("doors") @Nullable List<ChannelRef> doors,
			@JsonProperty("category") @Nullable CategoryRef category,
			@JsonProperty("defaults") @Nullable Defaults defaults,
			@JsonProperty("waits") @Nullable Waits waits,
			@JsonProperty("presets") @Nullable Integer presets
	) {
		this.doors = doors == null ? List.of() : List.copyOf(doors);
		this.category = category;
		this.defaults = defaults == null ? new Defaults() : defaults;
		this.waits = waits == null ? new Waits() : waits;
		this.presets = presets == null ? 5 : Math.clamp(presets, 0, PRESETS_MOST);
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
}
