package me.whereareiam.yui.tickets.repository;

import me.whereareiam.yui.tickets.entity.TicketEntity;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/**
 * The rows of {@code tickets_tickets}, with their openers: every ticket, found by its thread.
 */
public interface TicketRepository extends Repository<TicketEntity, Long> {
	Optional<TicketEntity> findByChannelId(long channelId);

	List<TicketEntity> findAll();

	TicketEntity save(TicketEntity ticket);
}
