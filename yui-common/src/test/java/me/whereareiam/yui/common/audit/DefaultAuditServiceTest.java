package me.whereareiam.yui.common.audit;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.audit.model.config.AuditRoute;
import me.whereareiam.yui.api.audit.model.config.AuditTrail;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.persistence.core.AuditPersistence;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.api.type.DiscordKind;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultAuditServiceTest {
	private static final Instant NOW = Instant.parse("2026-11-13T12:00:00Z");

	private AuditTrail trail;
	private KeptAuditEntries persistence;
	private DefaultAuditService service;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		trail = new AuditTrail();
		trail.getCategories().put(AuditCategory.MEMBERS, category("100"));
		trail.getCategories().put(AuditCategory.SYSTEM, category("300"));

		ObjectProvider<AuditTrail> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(trail);

		persistence = new KeptAuditEntries();
		ObjectProvider<AuditPersistence> stores = mock(ObjectProvider.class);
		when(stores.getIfAvailable()).thenReturn(persistence);
		Settings settings = new Settings();
		settings.setLocale(DiscordLocale.GERMAN);
		ObjectProvider<Settings> settingsProvider = mock(ObjectProvider.class);
		when(settingsProvider.getObject()).thenReturn(settings);

		service = new DefaultAuditService(provider, stores, settingsProvider, new FixedHomeGuild(null), Clock.fixed(NOW, ZoneOffset.UTC),
				MappedAtlas.empty().with("audit", DiscordKind.CHANNEL));
	}

	@Test
	void channel_IsTheCategorysOwn() {
		assertEquals(Optional.of("100"), service.channel(AuditCategory.MEMBERS, "member.join"));
	}

	@Test
	void channel_OfACategoryWithoutOne_IsEmpty() {
		assertFalse(service.isPosted(AuditCategory.MODERATION, "member.kick"));
	}

	@Test
	void channel_OfAnEntrySentElsewhere_IsThatCategorys() {
		trail.getEntries().put("member.join", new AuditRoute.To(AuditCategory.SYSTEM));

		assertEquals(Optional.of("300"), service.channel(AuditCategory.MEMBERS, "member.join"));
	}

	@Test
	void channel_OfAnEntrySwitchedOff_IsEmpty() {
		trail.getEntries().put("member.leave", new AuditRoute.Off());

		assertFalse(service.isPosted(AuditCategory.MEMBERS, "member.leave"));
		assertEquals(Optional.of("100"), service.channel(AuditCategory.MEMBERS, "member.join"));
	}

	@Test
	void anEntryWhoseChannelIsNotMadeYet_IsKeptAndNotPosted() {
		trail.getStore().setEnabled(true);
		trail.getCategories().put(AuditCategory.SYSTEM, category("audit"));

		service.text(AuditCategory.SYSTEM, "authority.channel-created", locale -> "Made");

		assertFalse(service.isPosted(AuditCategory.SYSTEM, "authority.channel-created"));
		AuditPersistence.Record kept = new AuditPersistence.Record(AuditCategory.SYSTEM, "authority.channel-created", NOW, "Made");
		assertEquals(List.of(kept), persistence.records());
	}

	@Test
	void aTextEntry_IsBuiltInTheDefaultLocale() {
		trail.getStore().setEnabled(true);

		service.text(AuditCategory.MODERATION, "member.kick", locale -> "Kicked, " + locale.getLocale());

		AuditPersistence.Record kept = new AuditPersistence.Record(AuditCategory.MODERATION, "member.kick", NOW, "Kicked, de");
		assertEquals(List.of(kept), persistence.records());
	}

	@Test
	void anEntryThatGoesNowhere_IsNotBuilt() {
		AtomicBoolean built = new AtomicBoolean();

		service.text(AuditCategory.MODERATION, "member.kick", locale -> {
			built.set(true);
			return "Kicked";
		});

		assertFalse(built.get());
	}

	@Test
	void withTheStoreOn_AnEntryWithoutAChannelIsKept() {
		trail.getStore().setEnabled(true);

		service.audit(AuditCategory.MODERATION, "member.kick", MessageCreateData.fromContent("Kicked"));

		AuditPersistence.Record kept = new AuditPersistence.Record(AuditCategory.MODERATION, "member.kick", NOW, "Kicked");
		assertEquals(List.of(kept), persistence.records());
		assertTrue(service.isRecorded(AuditCategory.MODERATION, "member.kick"));
	}

	@Test
	void anEntrySwitchedOff_IsNotKeptEither() {
		trail.getStore().setEnabled(true);
		trail.getEntries().put("member.leave", new AuditRoute.Off());

		service.audit(AuditCategory.MEMBERS, "member.leave", MessageCreateData.fromContent("Left"));

		assertEquals(List.of(), persistence.records());
		assertFalse(service.isRecorded(AuditCategory.MEMBERS, "member.leave"));
	}

	private static AuditTrail.Category category(String channel) {
		AuditTrail.Category category = new AuditTrail.Category();
		category.setChannel(ChannelRef.of(channel));

		return category;
	}
}
