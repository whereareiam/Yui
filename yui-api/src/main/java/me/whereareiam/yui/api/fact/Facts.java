package me.whereareiam.yui.api.fact;

import org.jetbrains.annotations.NotNull;

/**
 * Where the owner of a fact says that it changed. Yui announces the change as a
 * {@link me.whereareiam.yui.api.event.FactChangedEvent}, so whatever depends on the member's facts (who may see a
 * channel) is checked again, and once it is committed makes the member hold the source's roles as it answers them.
 * Roles follow facts one way: a role removed by hand stays removed until that fact of the member changes again or
 * they rejoin.
 *
 * <pre>{@code
 * members.save(new VerifiedMemberEntity(member, clock.instant()));
 * facts.changed(member, this);
 * }</pre>
 */
public interface Facts {
	/**
	 * Announces that the source's fact changed for the member, after the change is stored.
	 *
	 * @param member the member's user id
	 * @param source the fact's owner
	 */
	void changed(long member, @NotNull FactSource source);
}
