package me.whereareiam.yui.api.service;

import me.whereareiam.yui.api.model.FactRole;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

/**
 * Gives and takes the roles that follow facts about members: the languages they speak, that they are verified, what
 * a plugin records. The owner of a fact calls it when the fact changes, with every role of that change; roles follow
 * facts one way, so a role removed by hand stays removed until the fact changes again. Only a role the member does
 * not already hold as asked is changed, and the roles one call changes are logged and posted together as the audit
 * entry {@code member.role}.
 *
 * <pre>{@code
 * factRoles.hold(member.getIdLong(), List.of(
 *         new FactRole(englishRole, true, "language en-US"),
 *         new FactRole(germanRole, false, "language de")
 * ));
 * }</pre>
 */
public interface FactRoles {
	/**
	 * Makes a member of Yui's guild hold each given role, or not.
	 *
	 * @param member the member's user id
	 * @param holds  the roles of one change
	 * @return completes once the roles are changed; a member or role Yui cannot find, or a change Discord refuses, is
	 * logged and completes too
	 */
	@NotNull CompletableFuture<Void> hold(long member, @NotNull Collection<FactRole> holds);
}
