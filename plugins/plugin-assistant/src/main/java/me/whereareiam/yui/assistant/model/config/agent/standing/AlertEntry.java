package me.whereareiam.yui.assistant.model.config.agent.standing;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code standing.alert} of an agent: when a member's standing falls into {@code band}, the agent calls one online member
 * of {@code roles} for help in the channel, and the audit trail records it.
 *
 * <pre>{@code
 * alert:
 *   band: angry
 *   roles: [admins]
 * }</pre>
 */
@Getter
@Setter
public class AlertEntry {
	/**
	 * The band of {@code bands} that calls for help.
	 */
	private @NotNull String band = "";

	/**
	 * The roles whose online members are called, one at a time, as Atlas names or ids; all of them when nobody is online.
	 */
	private @NotNull List<RoleRef> roles = new ArrayList<>();
}
