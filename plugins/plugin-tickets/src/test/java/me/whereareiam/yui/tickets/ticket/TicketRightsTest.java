package me.whereareiam.yui.tickets.ticket;

import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Who may do what in a ticket: moderators everything, helpers until someone claims it, the claimer after, openers close,
 * readers join.
 */
class TicketRightsTest {
	private static final long THREAD = 42L;
	private static final long MARA = 1L;
	private static final long INNA = 2L;
	private static final long PJOTR = 3L;
	private static final long LEAD = 4L;
	private static final long READER = 5L;

	private final RecordingChannelAccess access = new RecordingChannelAccess();
	private final TicketRights rights = new TicketRights(access);
	private final TicketEntity ticket = new TicketEntity(THREAD, "socialismus", "help", Set.of(MARA), Instant.EPOCH);

	@BeforeEach
	void setUp() {
		access.keep(THREAD, "tickets:tickets.topics.socialismus.access", List.of());
		access.grant(THREAD, INNA, AccessLevel.WRITE);
		access.grant(THREAD, PJOTR, AccessLevel.WRITE);
		access.grant(THREAD, LEAD, AccessLevel.MODERATE);
		access.grant(THREAD, READER, AccessLevel.READ);
	}

	@Test
	void helpersAct_UntilSomeoneClaimsIt() {
		assertTrue(of(INNA).acts());
		assertTrue(of(PJOTR).claims());

		ticket.setClaimerId(INNA);

		assertTrue(of(INNA).acts());
		assertFalse(of(PJOTR).acts());
		assertFalse(of(PJOTR).claims());
		assertTrue(of(PJOTR).helps());
	}

	@Test
	void moderatorsActAlways() {
		ticket.setClaimerId(INNA);

		assertTrue(of(LEAD).acts());
		assertTrue(of(LEAD).moderates());
		assertFalse(of(INNA).moderates());
	}

	@Test
	void openersClose_ButDoNotAct() {
		assertTrue(of(MARA).closes());
		assertFalse(of(MARA).acts());
		assertFalse(of(MARA).claims());
	}

	@Test
	void readersJoin_AndNothingElse() {
		assertTrue(of(READER).joins());
		assertFalse(of(READER).helps());
		assertFalse(of(READER).closes());
		assertFalse(of(INNA).joins());
	}

	private TicketRights.Standing of(long member) {
		return rights.of(ticket, member).join();
	}
}
