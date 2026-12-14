package Amruaz.journalApp.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.model.JournalEntryEvent;

/**
 * Consumes journal domain events for audit logging.
 */
@Component
public class JournalEventConsumer {

	private static final Logger log = LoggerFactory.getLogger(JournalEventConsumer.class);

	@KafkaListener(topics = KafkaTopics.JOURNAL_EVENTS, groupId = "${spring.kafka.consumer.group-id}-events")
	public void onJournalEvent(JournalEntryEvent event) {
		log.info("Journal event {} ({}) for user {} entry {}",
				event.type(), event.eventId(), event.username(), event.entryId());
	}
}
