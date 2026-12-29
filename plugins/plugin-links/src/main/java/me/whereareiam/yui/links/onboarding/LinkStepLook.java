package me.whereareiam.yui.links.onboarding;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.links.api.model.LinkInvitation;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.links.message.GeneratedOnboardingMessages;
import me.whereareiam.yui.links.message.OnboardingMessages;
import me.whereareiam.yui.links.source.LinkSources;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the step on the onboarding message: the source's invitation with its button, and one to go on
 * without where the accounts are not required.
 */
@Component
@RequiredArgsConstructor
@WithPlugin("onboarding")
class LinkStepLook {
	/**
	 * The path of the button that begins linking.
	 */
	static final String LINK = "onboarding-link";
	/**
	 * The path of the button that asks the source right away whether the account is linked.
	 */
	static final String CHECK = "onboarding-check";
	/**
	 * The path of the button that goes on without an account.
	 */
	static final String LATER = "onboarding-later";

	private static final OnboardingMessages MESSAGES = new GeneratedOnboardingMessages();

	private final @NotNull AskedTargets targets;
	private final @NotNull LinkSources sources;
	private final @NotNull Embeds embeds;
	private final @NotNull OnboardingService onboarding;
	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;

	/**
	 * @param target  what is to be linked, which the buttons carry
	 * @param named   whether the message names the target, since there are several
	 * @param session the member's journey
	 * @param reader  the member, the only one who may use the buttons
	 * @return the message
	 */
	@NotNull MessageEditData step(@NotNull LinkTarget target, boolean named, @NotNull String session, long reader) {
		LinkInvitation invitation = sources.find(target).orElseThrow().invitation(target.getName(), reader);
		EmbedBuilder embed = embeds.primary().setTitle(invitation.getTitle()).setDescription(invitation.getDescription());
		if (named) embed.setFooter(target.getName());

		String carried = target.toString();
		ComponentAttributes attributes = JourneyKeys.forSession(session, reader);
		Button link = invitation.getPage() == null
				? interactions.createButton(ButtonStyle.PRIMARY, LINK, invitation.getButton(), carried, attributes).getButton()
				: Button.link(invitation.getPage(), invitation.getButton());
		List<Button> buttons = new ArrayList<>(List.of(link));
		if (invitation.getPage() != null)
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, CHECK,
					texts.resolve(MESSAGES.check(), reader), carried, attributes).getButton());
		if (!targets.isRequired())
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, LATER,
					onboarding.notNow(reader), carried, attributes).getButton());

		return new MessageEditBuilder().setEmbeds(embed.build()).setComponents(ActionRow.of(buttons)).build();
	}
}
