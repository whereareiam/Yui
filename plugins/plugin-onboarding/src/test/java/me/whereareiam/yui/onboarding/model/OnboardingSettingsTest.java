package me.whereareiam.yui.onboarding.model;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads {@code settings.yml} the way Yui reads it for the plugin.
 */
class OnboardingSettingsTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void theAgreedShape_IsRead() throws IOException {
		Files.writeString(folder.resolve("settings.yml"), """
				triggers:
				  member-join: false
				  member-cleared: false
				earlier-members: leave
				steps:
				  - group: profile
				    earlier-members: ask-once
				    steps: [languages, interests]
				follow-up:
				  reminders: [2d, 1d]
				  deadline:
				    enabled: true
				    after: 3d
				    action: nothing
				""");

		OnboardingSettings settings = reader.read(ConfigPath.of(folder).resolve("settings"), OnboardingSettings.builder().build());

		assertFalse(settings.getTriggers().isMemberJoin());
		assertFalse(settings.getTriggers().isMemberCleared());
		assertEquals(EarlierMembers.LEAVE, settings.getEarlierMembers());
		assertEquals(List.of("profile"), settings.getSteps().all().stream().map(StepGroup::getGroup).toList());
		assertEquals(EarlierMembers.ASK_ONCE, settings.getSteps().all().getFirst().getEarlierMembers());
		assertEquals(List.of("languages", "interests"), steps(settings));
		assertEquals(List.of(1L, 2L), settings.getFollowUp().getReminders().stream().map(Duration::toDays).toList());
		assertEquals(Duration.ofDays(3), settings.getFollowUp().getDeadline().getAfter());
		assertEquals(DeadlineAction.NOTHING, settings.getFollowUp().getDeadline().getAction());
	}

	@Test
	void askOnce_IsWrittenWithAHyphen() throws IOException {
		Files.writeString(folder.resolve("settings.yml"), "earlier-members: ask-once\n");

		OnboardingSettings settings = reader.read(ConfigPath.of(folder).resolve("settings"), OnboardingSettings.builder().build());

		assertEquals(EarlierMembers.ASK_ONCE, settings.getEarlierMembers());
	}

	@Test
	void withoutAFile_EarlierMembersAreAskedOnceRemindedAfterHalfADayAndKickedAfterADay() {
		OnboardingSettings settings = reader.read(ConfigPath.of(folder).resolve("settings"), OnboardingSettings.builder().build());

		assertTrue(settings.getTriggers().isMemberJoin());
		assertEquals(EarlierMembers.ASK_ONCE, settings.getEarlierMembers());
		assertEquals(List.of("languages"), steps(settings));
		assertEquals(List.of(Duration.ofHours(12)), settings.getFollowUp().getReminders());
		assertEquals(Duration.ofDays(1), settings.getFollowUp().getDeadline().getAfter());
		assertEquals(DeadlineAction.KICK, settings.getFollowUp().getDeadline().getAction());
	}

	private static List<String> steps(OnboardingSettings settings) {
		return settings.getSteps().all().stream().flatMap(group -> group.getSteps().stream()).map(ListedStep::getId).toList();
	}
}
