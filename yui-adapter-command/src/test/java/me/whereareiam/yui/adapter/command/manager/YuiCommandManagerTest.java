package me.whereareiam.yui.adapter.command.manager;

import com.fasterxml.jackson.core.JsonProcessingException;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.definition.ProvidedDefinition;
import me.whereareiam.yui.adapter.command.exception.CommandExceptionHandlers;
import me.whereareiam.yui.adapter.command.exception.DefaultExceptionFormatter;
import me.whereareiam.yui.adapter.command.exception.DefaultExceptionHandlerRegistry;
import me.whereareiam.yui.adapter.command.exception.ExceptionReplies;
import me.whereareiam.yui.adapter.command.factory.YuiCommandFactories;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightInteractionMapper;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightParser;
import me.whereareiam.yui.adapter.command.permission.CommandAdmission;
import me.whereareiam.yui.adapter.command.permission.CommandCooldowns;
import me.whereareiam.yui.adapter.command.permission.CommandDefaultPermissions;
import me.whereareiam.yui.adapter.command.permission.CommandPlaces;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.model.CommandCooldown;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Audiences;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.limit.DefaultLimits;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.member.PermissionCondition;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.incendo.cloud.discord.jda6.JDAInteraction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.threeten.extra.MutableClock;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Every command Yui's manager registers runs only once its admission lets the use run: a refusal never reaches the
 * command's handler, and its {@code CommandException} reaches Yui's reply although Cloud hands it over wrapped.
 */
class YuiCommandManagerTest {
	private static final long MEMBER = 42L;
	private static final CommandErrorMessages MESSAGES = new GeneratedCommandErrorMessages();

	private final MutableClock clock = MutableClock.of(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final KeyTextService texts = new KeyTextService();
	private final List<Interaction> ran = new ArrayList<>();
	private final List<MessageEmbed> replies = new ArrayList<>();
	private Guild guild;
	private User user;
	private YuiCommandManager manager;

	@BeforeEach
	void setUp() throws JsonProcessingException {
		guild = mock(Guild.class, Answers.RETURNS_DEEP_STUBS);
		user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);

		CommandDefinitionRegistry definitions = new CommandDefinitionRegistry();
		CommandDefinition clear = CommandDefinition.builder()
				.aliases(List.of("clear"))
				.requires(configura.mapper().readValue("- permission: MANAGE_SERVER", Requirements.class))
				.cooldown(new CommandCooldown(true, Duration.ofSeconds(10), null))
				.build();
		definitions.put("clear", new ProvidedDefinition("yui", Source.INTERNAL, clear));

		manager = manager(definitions);
		manager.command(manager.commandBuilder("clear")
				.meta(YuiCommandMetaKeys.DEFINITION, "clear")
				.handler(context -> ran.add(context.sender())));
	}

	@Test
	void aUseTheAdmissionLets_RunsTheCommand() {
		Interaction use = use(Permission.MANAGE_SERVER);

		run(use);

		assertEquals(List.of(use), ran);
		assertEquals(List.of(), replies);
	}

	@Test
	void aUseTheRequirementsStop_IsAnsweredWithYuisReplyAndNeverRuns() {
		Interaction use = use();

		run(use);

		assertEquals(List.of(), ran);
		assertEquals(List.of(title(MESSAGES.requirement().title(), use)), titles());
	}

	@Test
	void aSecondUseWithinTheCooldown_IsAnsweredWithYuisReplyAndNeverRuns() {
		Interaction first = use(Permission.MANAGE_SERVER);
		Interaction second = use(Permission.MANAGE_SERVER);

		run(first);
		run(second);

		assertEquals(List.of(first), ran);
		assertEquals(List.of(title(MESSAGES.cooldown().title(), second)), titles());
	}

	private YuiCommandManager manager(CommandDefinitionRegistry definitions) {
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("audiences", new Audiences());
		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(), List.of(new PermissionCondition()));
		DefaultRequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(guild), fluctlights);
		DefaultLimits limits = new DefaultLimits(beans.getBeanProvider(LimitPersistence.class), clock);
		CommandAdmission admission = new CommandAdmission(definitions, new CommandPlaces(conditions, definitions), checks,
				new CommandCooldowns(limits, clock));
		YuiCommandFactories factories = new YuiCommandFactories(definitions, new FluctlightParser(fluctlights),
				new CommandDefaultPermissions(beans.getBeanProvider(Audiences.class)), texts);

		YuiCommandManager made = new YuiCommandManager(new FluctlightInteractionMapper(fluctlights), new ManualScheduler(clock),
				factories, admission, new FixedHomeGuild(guild));
		ExceptionReplies answers = new ExceptionReplies(made);
		DefaultExceptionHandlerRegistry registry = new DefaultExceptionHandlerRegistry(answers, texts, new PlainEmbeds());
		new CommandExceptionHandlers(registry, new DefaultExceptionFormatter(answers, texts, registry, new PlainEmbeds()))
				.install(made.exceptionController());

		return made;
	}

	// Runs the command as Cloud's listener does, with the interaction it came from, and waits until it ran or its failure
	// was answered.
	private void run(Interaction use) {
		JDAInteraction interaction = JDAInteraction.builder().user(user).guild(guild).interactionEvent(use.getInteractionEvent()).build();
		manager.commandExecutor()
				.executeCommand(use, "clear", context -> context.store(JDA6CommandManager.CONTEXT_JDA_INTERACTION, interaction))
				.handle((result, failure) -> null)
				.join();
	}

	// A use of the command by the member, in Yui's guild, holding the given permissions; Yui's replies are kept.
	private Interaction use(Permission... permissions) {
		Member member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		Set<Permission> held = Set.of(permissions);
		when(member.hasPermission(anyCollection())).thenAnswer(call -> held.containsAll(call.<Collection<Permission>>getArgument(0)));

		ReplyCallbackAction reply = mock(ReplyCallbackAction.class);
		when(reply.setEphemeral(anyBoolean())).thenReturn(reply);
		GenericCommandInteractionEvent event = mock(GenericCommandInteractionEvent.class);
		when(event.getUser()).thenReturn(user);
		when(event.getMember()).thenReturn(member);
		when(event.replyEmbeds(any(MessageEmbed.class))).thenAnswer(call -> {
			replies.add(call.getArgument(0));
			return reply;
		});
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new Interaction(fluctlight, guild, event, null, List.of());
	}

	private List<String> titles() {
		return replies.stream().map(MessageEmbed::getTitle).toList();
	}

	private String title(Message message, Interaction use) {
		return texts.resolve(message, use.getFluctlight());
	}
}
