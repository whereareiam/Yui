package me.whereareiam.yui.tickets.manage;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.tickets.Tickets;
import me.whereareiam.yui.tickets.manage.detail.OpenerDetails;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The action {@code tickets:manage}, under every ticket's panel: a panel only the presser sees, with the controls of
 * what they may do in the ticket now, and for its helpers what other plugins know of its openers; of a closed ticket,
 * Reopen for those who may open it again.
 */
@Component
@RequiredArgsConstructor
public class ManageAction {
	private static final TicketMessages.Panel MESSAGES = new GeneratedTicketMessages().panel();
	private static final int PEOPLE = 10;

	private final @NotNull ManagedTicket managed;
	private final @NotNull PanelService panels;
	private final @NotNull ObjectProvider<Topics> topics;
	private final @NotNull OpenerDetails details;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Action("manage")
	public void manage(@NotNull ActionContext context) {
		managed.find(context, standing -> true).thenAccept(found -> found.ifPresent(ticket -> {
			List<ActionControl> controls = ticket.open() ? open(ticket) : closed(ticket.getStanding());
			if (controls.isEmpty()) {
				managed.denied(context.getInteraction());
				return;
			}

			Message description = ticket.open() ? MESSAGES.description() : MESSAGES.closed();
			panels.reply(context.getInteraction(), context.getMember(), Panel.builder()
					.id("manage-" + ticket.getTicket().getChannelId())
					.channel(ticket.getTicket().getChannelId())
					.content((PanelDrawing) () -> List.of(header(ticket, description, context.getMember())))
					.controls(controls)
					.build());
		}));
	}

	private List<ActionControl> open(ManagedTicket.Found ticket) {
		List<ActionControl> controls = new ArrayList<>();
		for (Control control : Control.values()) {
			if (!control.shown.test(ticket)) continue;

			switch (control.kind) {
				case BUTTON -> controls.add(button(control.action));
				case PICKER -> controls.add(picker(control.action));
				case MENU -> move(ticket.getTicket().getTopic()).ifPresent(controls::add);
			}
		}

		return controls;
	}

	private static List<ActionControl> closed(TicketRights.Standing standing) {
		return standing.closes() ? List.of(button("reopen")) : List.of();
	}

	private Optional<ActionControl> move(String current) {
		List<ActionMenu.Option> options = topics.getObject().all().keySet().stream()
				.filter(topic -> !topic.equals(current))
				.limit(ActionMenu.MAX_OPTIONS)
				.map(topic -> new ActionMenu.Option(topic, Message.of(Tickets.ID + ".topics." + topic + ".name")))
				.toList();
		if (options.isEmpty()) return Optional.empty();

		return Optional.of(ActionMenu.builder().action(action("move")).input("topic").options(options).build());
	}

	private MessageEmbed header(ManagedTicket.Found ticket, Message description, Fluctlight reader) {
		EmbedBuilder header = embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(ticket.getTicket().getNumber()), reader))
				.setDescription(texts.resolve(description, reader));
		if (ticket.getStanding().helps()) details.of(ticket.getTicket().getOpeners(), reader).forEach(header::addField);

		return header.build();
	}

	/**
	 * The controls of an open ticket's Manage, in order, each with whom it is shown to.
	 */
	@RequiredArgsConstructor
	private enum Control {
		CLAIM("claim", Kind.BUTTON, found -> found.getStanding().claims()),
		UNCLAIM("unclaim", Kind.BUTTON, found -> found.getStanding().getClaimer() != null && found.getStanding().acts()),
		JOIN("join", Kind.BUTTON, found -> found.getStanding().joins() && !inside(found)),
		PAUSE("pause", Kind.BUTTON, found -> found.getStanding().acts() && !paused(found)),
		RESUME("resume", Kind.BUTTON, found -> found.getStanding().acts() && paused(found)),
		CLOSE("close", Kind.BUTTON, found -> found.getStanding().closes()),
		ADD_OPENER("add-opener", Kind.PICKER, found -> found.getStanding().acts()),
		ADD_HELPER("add-helper", Kind.PICKER, found -> found.getStanding().acts()),
		REMOVE("remove", Kind.PICKER, found -> found.getStanding().acts()),
		MOVE("move", Kind.MENU, found -> found.getStanding().acts());

		private final String action;
		private final Kind kind;
		private final Predicate<ManagedTicket.Found> shown;

		private static boolean paused(ManagedTicket.Found found) {
			return found.getConversation() != null && found.getConversation().isClosingPaused();
		}

		private static boolean inside(ManagedTicket.Found found) {
			return found.getConversation() != null && found.getConversation().partOf(found.getStanding().getMember()).isPresent();
		}
	}

	/**
	 * What a control of Manage is: a button, a member picker or the topic menu.
	 */
	private enum Kind {
		BUTTON, PICKER, MENU
	}

	private static ActionButton button(String name) {
		return ActionButton.builder().action(action(name)).build();
	}

	private static ActionPicker picker(String name) {
		return ActionPicker.builder()
				.action(action(name))
				.input("members")
				.target(EntitySelectMenu.SelectTarget.USER)
				.max(PEOPLE)
				.build();
	}

	private static String action(String name) {
		return Tickets.ID + ":" + name;
	}
}
