package me.whereareiam.yui.links.api;

import me.whereareiam.yui.links.api.model.LinkInvitation;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The accounts a plugin lets members link. A plugin that names {@code links} among its dependencies brings one as a bean,
 * proves in its own way whose an account is, and tells {@link LinkService} who is linked; Links gives the roles and asks
 * for the account in onboarding.
 *
 * <pre>{@code
 * @Component
 * public class ForumAccounts implements LinkSource {
 *     public List<String> names() { return List.of("forum"); }
 *     public LinkInvitation invitation(String name, long reader) { return new LinkInvitation(title, steps, "Link account", null); }
 *     public void begin(String name, ButtonInteractionEvent click) { click.replyModal(codeForm()).queue(); }
 *     public CompletableFuture<Boolean> isLinked(String name, long member) { return forum.hasAccount(member); }
 * }
 * }</pre>
 */
public interface LinkSource {
	/**
	 * @return the plugin's names for what can be linked now, which with its id make each a
	 *         {@link me.whereareiam.yui.links.api.model.LinkTarget}
	 */
	@NotNull List<String> names();

	/**
	 * @param name   one of {@link #names()}
	 * @param reader the user id of the member who reads it, whom a page may be made for
	 * @return what asks the member to link an account of it
	 */
	@NotNull LinkInvitation invitation(@NotNull String name, long reader);

	/**
	 * A member wants to link an account, and pressed the button of an invitation without a page. A source whose
	 * invitations all have one leaves it out.
	 *
	 * @param name  one of {@link #names()}
	 * @param click the click, not answered yet, which the source answers
	 */
	default void begin(@NotNull String name, @NotNull ButtonInteractionEvent click) {
		throw new UnsupportedOperationException("The invitation to link " + name + " has neither a page nor an answer to its button");
	}

	/**
	 * Asks the keeper of the links, for a member of whom Links knows no account.
	 *
	 * @param name   one of {@link #names()}
	 * @param member the member's user id
	 * @return completes with whether the member has an account linked; false when nobody could tell
	 */
	@NotNull CompletableFuture<Boolean> isLinked(@NotNull String name, long member);
}
