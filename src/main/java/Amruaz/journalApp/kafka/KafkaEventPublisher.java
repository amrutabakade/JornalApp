package Amruaz.journalApp.kafka;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.model.JournalEntryEvent;
import Amruaz.journalApp.model.SentimentData;

/**
 * Single entry point for producing Kafka messages. Failures are logged and reported to the
 * caller instead of being thrown, so a broker outage degrades features gracefully
 * rather than breaking the REST API.
 */
@Component
public class KafkaEventPublisher {

	private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);
	private static final long SYNC_SEND_TIMEOUT_SECONDS = 5;

	private final KafkaTemplate<String, Object> kafkaTemplate;

	public KafkaEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
		this.kafkaTemplate = kafkaTemplate;
	}

	/**
	 * Fire-and-forget. The username is the message key, so all events of one user land on the
	 * same partition and are consumed in order.
	 */
	public void publishJournalEvent(JournalEntryEvent event) {
		try {
			kafkaTemplate.send(KafkaTopics.JOURNAL_EVENTS, event.username(), event)
					.whenComplete((result, ex) -> {
						if (ex != null) {
							log.warn("Failed to publish {} event for user {}: {}", event.type(), event.username(),
									ex.toString());
						}
					});
		} catch (Exception e) {
			log.warn("Could not publish {} event for user {}: {}", event.type(), event.username(), e.toString());
		}
	}

	/**
	 * Waits for the broker acknowledgement so the caller (the weekly batch job) knows whether
	 * it must fall back to sending the email directly.
	 *
	 * @return true if the broker acknowledged the message
	 */
	public boolean publishSentiment(SentimentData data) {
		try {
			kafkaTemplate.send(KafkaTopics.WEEKLY_SENTIMENT, data.email(), data)
					.get(SYNC_SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
			return true;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			log.warn("Interrupted while publishing sentiment for {}", data.email());
			return false;
		} catch (Exception e) {
			log.warn("Could not publish sentiment for {}: {}", data.email(), e.toString());
			return false;
		}
	}
}
