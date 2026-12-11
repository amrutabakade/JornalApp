package Amruaz.journalApp.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.Service.EntryStatsService;
import Amruaz.journalApp.model.JournalEntryEvent;

/**
 * Consumes journal domain events and maintains per-user activity counters in Redis.
 */
@Component
public class JournalEventConsumer {

	private static final Logger log = LoggerFactory.getLogger(JournalEventConsumer.class);

	private final EntryStatsService statsService;

	public JournalEventConsumer(EntryStatsService statsService) {
		this.statsService = statsService;
	}

	@KafkaListener(topics = KafkaTopics.JOURNAL_EVENTS, groupId = "${spring.kafka.consumer.group-id}-stats")
	public void onJournalEvent(JournalEntryEvent event) {
		boolean applied = statsService.record(event);
		if (applied) {
			log.debug("Applied {} event {} for user {}", event.type(), event.eventId(), event.username());
		} else {
			log.info("Ignored duplicate event {}", event.eventId());
		}
	}
}
