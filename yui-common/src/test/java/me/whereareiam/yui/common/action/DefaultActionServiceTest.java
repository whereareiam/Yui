package me.whereareiam.yui.common.action;

import com.fasterxml.jackson.core.JsonProcessingException;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Audiences;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.command.config.AudiencesTemplate;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.language.config.LanguagesProvider;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.location.ChannelTypeCondition;
import me.whereareiam.yui.common.permission.location.ScopeCondition;
import me.whereareiam.yui.common.permission.member.LanguageCondition;
import me.whereareiam.yui.common.permission.member.PermissionCondition;
import me.whereareiam.yui.common.permission.member.RoleCondition;
import me.whereareiam.yui.common.service.interaction.DefaultReplies;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.IMentionable;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.components.selections.EntitySelectInteraction;
import net.dv8tion.jda.api.interactions.components.selections.StringSelectInteraction;
import net.dv8tion.jda.api.interactions.modals.ModalInteraction;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Binds buttons and menus to the actions of a plugin, {@code tickets}, and runs them: the startup check that names a
 * wrong control by its place, a press with the control's requirements and the action's own refusal, a menu's chosen
 * values and a form's values in the action's input.
 */
class DefaultActionServiceTest {
	private static final String PLACE = "panels/server: guide.buttons[0]";
	private static final Guild GUILD = mock(Guild.class);

	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private final ActionRegistry registry = new ActionRegistry();
	private final Tickets tickets = new Tickets();
	private final Set<String> written = Set.of("panels.server.guide.buttons.0");
	private DefaultActionService actions;

	@BeforeEach
	void setUp() {
		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(), List.of(
				new PermissionCondition(), new RoleCondition(MappedAtlas.empty()), new LanguageCondition(new LanguagesProvider()),
				new ScopeCondition(), new ChannelTypeCondition()
		));
		Audiences audiences = new AudiencesTemplate(configura).supply(new Audiences());
		audiences.all().forEach(conditions::name);

		ActionInputs inputs = new ActionInputs(configura);
		TextService texts = new WrittenTexts(written);
		ActionRunner runner = new ActionRunner(registry, inputs, texts, new DefaultReplies(texts, new PlainEmbeds()), checks());
		actions = new DefaultActionService(registry, inputs, runner, conditions);

		GenericApplicationContext plugin = new GenericApplicationContext();
		ExtensionContext extension = mock(ExtensionContext.class);
		ExtensionDescriptor descriptor = mock(ExtensionDescriptor.class);
		when(descriptor.getId()).thenReturn("tickets");
		when(extension.descriptor()).thenReturn(descriptor);
		plugin.registerBean(ExtensionContext.class, () -> extension);
		plugin.registerBean(Tickets.class, () -> tickets);
		plugin.refresh();
		new ActionScanner(new GenericApplicationContext(), registry).scan(plugin);
	}

	@Test
	void bind_WhileYuiStarts_WaitsForEveryPlugin() {
		ActionBinding binding = actions.bind(PLACE, open("socialismus"));

		assertFalse(binding.checked().toCompletableFuture().isDone());

		actions.startupFinished();

		assertTrue(binding.checked().toCompletableFuture().isDone());
	}

	@Test
	void startup_StopsAtAnUnknownAction_NamingItsPlace() {
		actions.bind(PLACE, ActionButton.builder().action("tickets:reopen").build());

		IllegalStateException stopped = assertThrows(IllegalStateException.class, actions::startupFinished);

		assertTrue(stopped.getMessage().contains(PLACE + ".action: there is no action tickets:reopen"), stopped.getMessage());
	}

	@Test
	void startup_StopsAtAWrongField_NamingItsPath() {
		actions.bind(PLACE, ActionButton.builder().action("tickets:open").with("topc", "socialismus").build());

		IllegalStateException stopped = assertThrows(IllegalStateException.class, actions::startupFinished);

		assertTrue(stopped.getMessage().contains(PLACE + ".with.topc"), stopped.getMessage());
	}

	@Test
	void startup_StopsAtAnUnknownCondition_NamingItsPath() {
		actions.bind(PLACE, open("socialismus").toBuilder().requires(requires("- owns: product")).build());

		IllegalStateException stopped = assertThrows(IllegalStateException.class, actions::startupFinished);

		assertTrue(stopped.getMessage().contains(PLACE + ".requires"), stopped.getMessage());
	}

	@Test
	void bind_AfterYuiStarted_RefusesAWrongButtonAtOnce() {
		actions.startupFinished();

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
				() -> actions.bind(PLACE, ActionButton.builder().action("tickets:ping").with("topic", "x").build()));

		assertEquals(PLACE + ".with: tickets:ping takes no input", refused.getMessage());
	}

	@Test
	void run_CallsTheActionWithItsInput() {
		ActionBinding binding = started(open("socialismus"));

		binding.run(context(member()));

		assertEquals(List.of("open socialismus"), tickets.calls);
	}

	@Test
	void run_RefusesAMemberTheRequirementsStop_InAReplyOnlyTheySee() {
		ActionBinding binding = started(open("socialismus").toBuilder().requires(requires("- audience: moderator")).build());
		Reply reply = new Reply();

		binding.run(context(member(), reply));

		assertTrue(tickets.calls.isEmpty());
		assertEquals("actions.problem.denied", reply.text());
		verify(reply.action).setEphemeral(true);
	}

	@Test
	void run_LetsAMemberTheRequirementsHold() {
		ActionBinding binding = started(open("socialismus").toBuilder().requires(requires("- audience: moderator")).build());

		binding.run(context(member(Permission.MODERATE_MEMBERS)));

		assertEquals(List.of("open socialismus"), tickets.calls);
	}

	@Test
	void run_AnswersTheActionsOwnRefusal_InAReplyOnlyTheySee() {
		ActionBinding binding = started(open("taken"));
		Reply reply = new Reply();

		binding.run(context(member(), reply));

		assertEquals("tickets.actions.open.already", reply.text());
		verify(reply.action).setEphemeral(true);
	}

	@Test
	void run_AnswersAnActionNoLongerOffered() {
		ActionBinding binding = started(open("socialismus"));
		registry.unregister("tickets");
		Reply reply = new Reply();

		binding.run(context(member(), reply));

		assertEquals("actions.problem.unavailable", reply.text());
	}

	@Test
	void bind_RefusesAMenuOptionTheActionDoesNotTake_NamingTheOption() {
		actions.startupFinished();
		ActionMenu menu = ActionMenu.builder().action("tickets:limit").input("limit").option(option("two")).build();

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> actions.bind(PLACE, menu));

		assertTrue(refused.getMessage().startsWith(PLACE + ".options[0].with.limit"), refused.getMessage());
	}

	@Test
	void bind_RefusesAMenuThatTakesMoreThanItHas() {
		actions.startupFinished();
		ActionMenu menu = ActionMenu.builder().action("tickets:topics").input("topics").option(option("a")).max(2).build();

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> actions.bind(PLACE, menu));

		assertTrue(refused.getMessage().startsWith(PLACE + ".max"), refused.getMessage());
	}

	@Test
	void run_GivesTheMenusChosenValueToTheAction() {
		ActionMenu menu = ActionMenu.builder().action("tickets:limit").input("limit").option(option("2")).option(option("5")).build();
		ActionBinding binding = started(menu);
		StringSelectInteraction select = interaction(StringSelectInteraction.class);
		when(select.getValues()).thenReturn(List.of("5"));

		binding.run(context(select));

		assertEquals(List.of("limit 5"), tickets.calls);
	}

	@Test
	void run_RefusesAnOptionTheMenuNoLongerHas() {
		ActionBinding binding = started(ActionMenu.builder().action("tickets:limit").input("limit").option(option("2")).build());
		StringSelectInteraction select = interaction(StringSelectInteraction.class);
		when(select.getValues()).thenReturn(List.of("9"));
		Reply reply = new Reply();
		when(select.replyEmbeds(any(MessageEmbed.class))).thenAnswer(call -> {
			reply.embeds.add(call.getArgument(0));
			return reply.action;
		});

		binding.run(context(select));

		assertTrue(tickets.calls.isEmpty());
		assertEquals("actions.problem.unavailable", reply.text());
	}

	@Test
	void run_GivesThePickedIdsToTheAction_AsAListWhenItTakesMore() {
		ActionBinding binding = started(ActionPicker.builder().action("tickets:invite").input("members")
				.target(EntitySelectMenu.SelectTarget.USER).max(5).build());
		EntitySelectInteraction select = interaction(EntitySelectInteraction.class);
		IMentionable first = mock(IMentionable.class);
		IMentionable second = mock(IMentionable.class);
		when(first.getId()).thenReturn("7");
		when(second.getId()).thenReturn("8");
		when(select.getValues()).thenReturn(List.of(first, second));

		binding.run(context(select));

		assertEquals(List.of("invite [7, 8]"), tickets.calls);
	}

	@Test
	void run_GivesAFormsValuesToTheActionBesideItsInput() {
		ActionBinding binding = started(ActionButton.builder().action("tickets:close").with("ticket", "7").build());
		ModalInteraction form = interaction(ModalInteraction.class);
		ModalMapping reason = mock(ModalMapping.class);
		when(reason.getCustomId()).thenReturn("reason");
		when(reason.getAsString()).thenReturn("solved");
		when(form.getValues()).thenReturn(List.of(reason));

		binding.run(context(form));

		assertEquals(List.of("close 7 solved"), tickets.calls);
	}

	@Test
	void label_IsTheButtonsOwnWhenWritten_ElseTheActions() {
		ActionBinding own = started(open("a").toBuilder().label(Message.of("panels.server.guide.buttons.0")).build());
		ActionBinding unwritten = started(open("b").toBuilder().label(Message.of("panels.server.guide.buttons.1")).build());

		assertEquals("panels.server.guide.buttons.0", own.label().getKey());
		assertEquals("tickets.actions.open.label", unwritten.label().getKey());
	}

	private ActionBinding started(ActionControl control) {
		actions.startupFinished();

		return actions.bind(PLACE, control);
	}

	private static ActionMenu.Option option(String value) {
		return new ActionMenu.Option(value, Message.of("tickets.options." + value));
	}

	// An interaction of a member who meets nothing in particular, for runs without requirements.
	private static <I extends IReplyCallback> I interaction(Class<I> type) {
		I interaction = mock(type);
		User user = mock(User.class);
		Member member = member();
		when(interaction.getUser()).thenReturn(user);
		when(interaction.getMember()).thenReturn(member);

		return interaction;
	}

	private static ActionContext context(IReplyCallback interaction) {
		Fluctlight fluctlight = Fluctlight.builder().user(interaction.getUser()).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new ActionContext(fluctlight, interaction, mock(MessageChannel.class), null, null);
	}

	private static ActionButton open(String topic) {
		return ActionButton.builder().action("tickets:open").with("topic", topic).build();
	}

	private Requirements requires(String yaml) {
		try {
			return configura.mapper().readValue(yaml, Requirements.class);
		} catch (JsonProcessingException e) {
			throw new IllegalArgumentException(e);
		}
	}

	// Requirement checks of Yui's guild, 1, whose members the presses come from.
	private static RequirementChecks checks() {
		return new DefaultRequirementChecks(new FixedHomeGuild(GUILD), new InMemoryFluctlightService(DiscordLocale.ENGLISH_US));
	}

	private static ActionContext context(Member member) {
		return context(member, new Reply());
	}

	private static ActionContext context(Member member, Reply reply) {
		User user = mock(User.class);
		IReplyCallback interaction = mock(IReplyCallback.class);
		when(interaction.getUser()).thenReturn(user);
		when(interaction.getMember()).thenReturn(member);
		when(interaction.replyEmbeds(any(MessageEmbed.class))).thenAnswer(call -> {
			reply.embeds.add(call.getArgument(0));
			return reply.action;
		});
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new ActionContext(fluctlight, interaction, mock(MessageChannel.class), null, null);
	}

	private static Member member(Permission... permissions) {
		Member member = mock(Member.class);
		when(member.getGuild()).thenReturn(GUILD);
		Set<Permission> held = Set.of(permissions);
		when(member.hasPermission(anyCollection())).thenAnswer(call -> held.containsAll(call.<Collection<Permission>>getArgument(0)));

		return member;
	}

	/** The reply an action's interaction sends, for the text the member reads. */
	private static final class Reply {
		private final ReplyCallbackAction action = mock(ReplyCallbackAction.class);
		private final List<MessageEmbed> embeds = new ArrayList<>();

		private Reply() {
			when(action.setEphemeral(true)).thenReturn(action);
		}

		String text() {
			return embeds.getFirst().getDescription();
		}
	}

	public record Topic(String topic) {
	}

	public record Limit(int limit) {
	}

	public record Topics(List<String> topics) {
	}

	public record Invite(List<Long> members) {
	}

	public record Close(long ticket, String reason) {
	}

	public static class Tickets {
		private final List<String> calls = new ArrayList<>();

		@Action("open")
		public void open(ActionContext context, Topic input) {
			if (input.topic().equals("taken")) throw new ActionRefusedException(Message.of("tickets.actions.open.already"));
			calls.add("open " + input.topic());
		}

		@Action("ping")
		public void ping(ActionContext context) {
			calls.add("ping");
		}

		@Action("limit")
		public void limit(ActionContext context, Limit input) {
			calls.add("limit " + input.limit());
		}

		@Action("topics")
		public void topics(ActionContext context, Topics input) {
			calls.add("topics " + input.topics());
		}

		@Action("invite")
		public void invite(ActionContext context, Invite input) {
			calls.add("invite " + input.members());
		}

		@Action("close")
		public void close(ActionContext context, Close input) {
			calls.add("close " + input.ticket() + " " + input.reason());
		}
	}

	/** Texts as their keys, of which only the given ones are written. */
	private record WrittenTexts(Set<String> written) implements TextService {
		private static final KeyTextService KEYS = new KeyTextService();

		@Override
		public @NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale) {
			return KEYS.resolve(message, locale);
		}

		@Override
		public @NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader) {
			return KEYS.resolve(message, reader);
		}

		@Override
		public @NotNull String resolve(@NotNull Message message, long user) {
			return KEYS.resolve(message, user);
		}

		@Override
		public @NotNull String resolve(@NotNull Message message) {
			return KEYS.resolve(message);
		}

		@Override
		public boolean has(@NotNull Message message) {
			return written.contains(message.getKey());
		}

		@Override
		public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
			return KEYS.resolve(content, values);
		}

		@Override
		public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
			return KEYS.plain(content, values);
		}

		@Override
		public @NotNull String resolve(
				@NotNull Content content,
				@NotNull Map<String, ? extends Value> values,
				@NotNull DiscordLocale locale
		) {
			return KEYS.resolve(content, values, locale);
		}

		@Override
		public @NotNull String plain(
				@NotNull Content content,
				@NotNull Map<String, ? extends Value> values,
				@NotNull DiscordLocale locale
		) {
			return KEYS.plain(content, values, locale);
		}

		@Override
		public @NotNull DiscordLocale language(long user) {
			return KEYS.language(user);
		}

		@Override
		public @NotNull List<String> faults(@NotNull Content content, @NotNull Predicate<String> known) {
			return KEYS.faults(content, known);
		}
	}
}
