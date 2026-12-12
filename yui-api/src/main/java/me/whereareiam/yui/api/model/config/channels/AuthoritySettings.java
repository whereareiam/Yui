package me.whereareiam.yui.api.model.config.channels;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code authority.yml}: how Yui keeps the channels of {@code channels/}: where changes that destroy something are
 * confirmed, who confirms them, how many members may lose access at once, and how often every member is checked again.
 *
 * <pre>{@code
 * confirmations: yui-confirmations
 * confirmers:
 *   - audience: operator
 * mass-take: 10
 * check-every: 1h
 * }</pre>
 */
@Getter
@Setter
public class AuthoritySettings {
	/**
	 * Where changes that wait for confirmation are announced: an Atlas name, such as a channel of {@code channels/}, or
	 * an id. Without one, they are only listed by {@code /yui authority pending}.
	 */
	private @Nullable ChannelRef confirmations;

	/**
	 * Who may confirm or decline a waiting change; operators unless the file says otherwise.
	 */
	private @NotNull Requirements confirmers;

	/**
	 * How many members may lose access to one channel in one check before the change waits for confirmation, such as
	 * when a plugin whose condition a channel names has stopped; 10 unless the file says otherwise.
	 */
	@JsonProperty("mass-take")
	private int massTake;

	/**
	 * How often every member is checked again, for conditions that change with time, such as {@code joined: 7d}; every
	 * hour unless the file says otherwise.
	 */
	@JsonProperty("check-every")
	private @NotNull Duration checkEvery;
}
