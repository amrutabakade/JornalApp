package Amruaz.journalApp.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.Service.EmailService;
import Amruaz.journalApp.model.SentimentData;

/**
 * Sends the weekly sentiment email. Mail delivery is decoupled from the scheduler: if the SMTP
 * server is slow or down, the listener retries and finally dead-letters the message
 * ({@code weekly-sentiment.DLT}) instead of blocking the batch job.
 */
@Component
public class SentimentNotificationConsumer {

	private static final Logger log = LoggerFactory.getLogger(SentimentNotificationConsumer.class);

	private final EmailService emailService;

	public SentimentNotificationConsumer(EmailService emailService) {
		this.emailService = emailService;
	}

	@KafkaListener(topics = KafkaTopics.WEEKLY_SENTIMENT, groupId = "${spring.kafka.consumer.group-id}-notifications")
	public void onWeeklySentiment(SentimentData data) {
		log.info("Received weekly sentiment for {}", data.email());
		emailService.sendEmail(data.email(), "Last 7 days report for sentiment analysis", data.sentiment());
	}
}
