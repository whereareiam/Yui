package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.configura.Configura;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.issue.Issue;
import me.whereareiam.yui.adapter.command.parsing.definition.UsageArgument;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.command.config.CommandsTemplate;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.message.MessageConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The texts of Yui's own commands, read as Yui reads them, against the commands {@code commands.yml} declares by
 * default: each has the messages {@link CommandTexts} looks up by its id and its usage's arguments.
 */
class CommandMessagesTest {
	@TempDir
	Path folder;

	private Semantica semantica;

	@BeforeEach
	void setUp() {
		List<DeclaredTexts> declared = List.of(new DeclaredTexts(TextService.class), new DeclaredTexts(CommandMessages.class));
		semantica = new MessageConfiguration().semantica(declared, new MessageConfiguration().syntax(), ConfigPath.of(folder));
	}

	@AfterEach
	void tearDown() {
		semantica.close();
	}

	@Test
	void everyDefaultText_IsAValidMessage() {
		List<Issue> issues = semantica.getCatalog().getIssues();

		assertTrue(issues.isEmpty(), () -> "Issues: " + issues);
	}

	@Test
	void everyCoreCommand_HasItsDescriptionExampleAndArguments() {
		Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		Map<String, CommandDefinition> commands = new CommandsTemplate(configura).commands();
		assertFalse(commands.isEmpty());

		List<String> missing = new ArrayList<>();
		for (Map.Entry<String, CommandDefinition> command : commands.entrySet()) {
			CommandTexts texts = CommandTexts.of(CommandTexts.CORE, command.getKey());
			List<Message> expected = new ArrayList<>(List.of(texts.description(), texts.example()));
			for (UsageArgument argument : UsageArgument.parse(command.getValue().getUsage()))
				expected.add(texts.variable(argument.getName()));

			expected.stream().map(Message::getKey).filter(key -> !semantica.has(key)).forEach(missing::add);
		}

		assertTrue(missing.isEmpty(), () -> "No default for " + missing);
	}

	@Test
	void auditLine_NamesTheCategoryAsAuditYmlDoes() {
		CommandMessages.Audit audit = new GeneratedCommandMessages().audit();

		for (AuditCategory category : AuditCategory.values()) {
			String line = semantica.resolve(audit.line("now", category, "member.leave"), Locale.ENGLISH).plain();

			assertEquals("**now** · " + category.name().toLowerCase(Locale.ROOT) + " · `member.leave`", line);
		}
	}
}
