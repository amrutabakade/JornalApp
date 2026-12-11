package Amruaz.journalApp.kafka;

public final class KafkaTopics {

	public static final String WEEKLY_SENTIMENT = "weekly-sentiment";
	public static final String JOURNAL_EVENTS = "journal-events";

	/** Dead-letter topics: messages that still fail after all retries land here. */
	public static final String WEEKLY_SENTIMENT_DLT = WEEKLY_SENTIMENT + ".DLT";
	public static final String JOURNAL_EVENTS_DLT = JOURNAL_EVENTS + ".DLT";

	private KafkaTopics() {
	}
}
