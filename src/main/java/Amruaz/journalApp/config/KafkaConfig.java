package Amruaz.journalApp.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import Amruaz.journalApp.kafka.KafkaTopics;

/**
 * Kafka topology: topics are declared as beans (created on startup by KafkaAdmin) and
 * every listener gets "retry 3 times, then park the message on a dead-letter topic".
 */
@Configuration
public class KafkaConfig {

	private static final int PARTITIONS = 2;

	@Bean
	public NewTopic weeklySentimentTopic() {
		return TopicBuilder.name(KafkaTopics.WEEKLY_SENTIMENT).partitions(PARTITIONS).replicas(1).build();
	}

	@Bean
	public NewTopic journalEventsTopic() {
		return TopicBuilder.name(KafkaTopics.JOURNAL_EVENTS).partitions(PARTITIONS).replicas(1).build();
	}

	@Bean
	public NewTopic weeklySentimentDeadLetterTopic() {
		return TopicBuilder.name(KafkaTopics.WEEKLY_SENTIMENT_DLT).partitions(1).replicas(1).build();
	}

	@Bean
	public NewTopic journalEventsDeadLetterTopic() {
		return TopicBuilder.name(KafkaTopics.JOURNAL_EVENTS_DLT).partitions(1).replicas(1).build();
	}

	/**
	 * Picked up automatically by Spring Boot's listener container factory.
	 * Failed records are retried (1s apart, 3 retries) and then published to "<topic>.DLT".
	 */
	@Bean
	public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> template) {
		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
				(record, ex) -> new TopicPartition(record.topic() + ".DLT", 0));
		return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
	}
}
