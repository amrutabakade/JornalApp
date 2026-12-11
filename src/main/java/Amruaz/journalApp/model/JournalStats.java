package Amruaz.journalApp.model;

/**
 * Per-user activity counters kept in Redis (fed by the Kafka journal-events consumer).
 */
public record JournalStats(long created, long updated, long deleted, String lastActivity) {

	public static JournalStats empty() {
		return new JournalStats(0, 0, 0, null);
	}
}
