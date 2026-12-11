package Amruaz.journalApp.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event published to Kafka whenever a journal entry changes.
 * {@code eventId} lets consumers de-duplicate (Kafka delivery is at-least-once).
 */
public record JournalEntryEvent(
		String eventId,
		JournalEventType type,
		String username,
		String entryId,
		Instant occurredAt) {

	public static JournalEntryEvent of(JournalEventType type, String username, String entryId) {
		return new JournalEntryEvent(UUID.randomUUID().toString(), type, username, entryId, Instant.now());
	}
}
