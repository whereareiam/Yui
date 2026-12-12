package me.whereareiam.yui.common.fact;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.event.fluctlight.FluctlightClearedEvent;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.common.role.FactRoleWriter;
import me.whereareiam.yui.common.role.RoleChangeEntry;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Roles follow facts: a changed fact asks its source for the member's roles, a joining member's roles come from every
 * source, and a cleared profile has every source forget the member and announces each fact.
 */
class FactRoleKeeperTest {
	private static final long MEMBER = 42L;

	private final List<String> asked = new ArrayList<>();
	private final RecordingFacts facts = new RecordingFacts();
	private final Source languages = new Source("language", false, asked);
	private final Source topics = new Source("interests:topics", false, asked);
	private FactRoleKeeper keeper;

	@BeforeEach
	void setUp() {
		keeper = new FactRoleKeeper(new FactSources(List.of(languages, topics)), writer(), facts);
	}

	@Test
	void aChangedFact_AsksItsSourceAlone() {
		keeper.onFactChanged(new FactChangedEvent(MEMBER, "interests:topics"));

		assertEquals(List.of("roles interests:topics"), asked);
	}

	@Test
	void aJoiningMember_GetsTheRolesOfEverySource() {
		keeper.restore(MEMBER).join();

		assertEquals(List.of("roles language", "roles interests:topics"), asked);
	}

	@Test
	void aClearedProfile_IsForgottenByEverySourceAndEachFactAnnounced() {
		keeper.onCleared(cleared());

		assertEquals(List.of("forget language", "forget interests:topics"), asked);
		assertEquals(List.of(new Changed(MEMBER, "language"), new Changed(MEMBER, "interests:topics")), facts.changes());
	}

	@Test
	void aSourceThatCannotForget_IsNotAnnounced() {
		Source broken = new Source("onboarding:verified", true, asked);
		keeper = new FactRoleKeeper(new FactSources(List.of(broken, languages)), writer(), facts);

		keeper.onCleared(cleared());

		assertEquals(List.of(new Changed(MEMBER, "language")), facts.changes());
	}

	// A writer without Yui's guild, which changes no role.
	private static FactRoleWriter writer() {
		RoleChangeEntry entry = new RoleChangeEntry(new KeyTextService(), new RecordingAuditService(), new PlainEmbeds());

		return new FactRoleWriter(new FixedHomeGuild(null), MappedAtlas.empty(), entry);
	}

	private static FluctlightClearedEvent cleared() {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new FluctlightClearedEvent(fluctlight, fluctlight);
	}

	/** A source that notes what it is asked, or fails to forget. */
	private record Source(String fact, boolean failing, List<String> asked) implements FactSource {
		@Override
		public @NotNull List<FactRole> roles(long member) {
			asked.add("roles " + fact);
			return List.of();
		}

		@Override
		public void forget(long member) {
			if (failing) throw new IllegalStateException("broken");
			asked.add("forget " + fact);
		}
	}
}
