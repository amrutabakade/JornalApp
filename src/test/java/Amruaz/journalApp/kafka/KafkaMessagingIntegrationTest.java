package Amruaz.journalApp.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import Amruaz.journalApp.Service.EmailService;
import Amruaz.journalApp.Service.EntryStatsService;
import Amruaz.journalApp.config.KafkaConfig;
import Amruaz.journalApp.model.JournalEntryEvent;
import Amruaz.journalApp.model.JournalEventType;
import Amruaz.journalApp.model.SentimentData;

/**
 * Runs the real Kafka wiring (serializers, listeners, retry + dead-letter handling) against an
 * in-JVM embedded broker. No Docker, MongoDB or Redis needed.
 */
@SpringBootTest(classes = KafkaMessagingIntegrationTest.TestApp.class)
@EmbeddedKafka(partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class KafkaMessagingIntegrationTest {

	@Configuration
	@ImportAutoConfiguration(KafkaAutoConfiguration.class)
	@Import({ KafkaConfig.class, KafkaEventPublisher.class, JournalEventConsumer.class,
			SentimentNotificationConsumer.class })
	static class TestApp {
	}

	@Autowired
	private KafkaEventPublisher publisher;

	@Autowired
	private EmbeddedKafkaBroker broker;

	@MockitoBean
	private EmailService emailService;

	@MockitoBean
	private EntryStatsService statsService;

	@Test
	void weeklySentimentIsPublishedAndEmailed() {
		SentimentData data = new SentimentData("amruta@example.com", "Your last 7 days look POSITIVE");

		assertThat(publisher.publishSentiment(data)).isTrue();

		verify(emailService, timeout(15_000)).sendEmail(eq("amruta@example.com"),
				any(String.class), eq("Your last 7 days look POSITIVE"));
	}

	@Test
	void journalEventsReachTheStatsConsumer() {
		JournalEntryEvent event = JournalEntryEvent.of(JournalEventType.CREATED, "amruta", "entry-1");
		when(statsService.record(any())).thenReturn(true);

		publisher.publishJournalEvent(event);

		verify(statsService, timeout(15_000)).record(event);
	}

	@Test
	void failingMessageIsRetriedThenSentToDeadLetterTopic() {
		String email = "broken-" + UUID.randomUUID() + "@example.com";
		doThrow(new IllegalStateException("SMTP down"))
				.when(emailService).sendEmail(eq(email), any(String.class), any(String.class));

		assertThat(publisher.publishSentiment(new SentimentData(email, "NEGATIVE"))).isTrue();

		Map<String, Object> props = KafkaTestUtils.consumerProps(broker.getBrokersAsString(),
				"dlt-test-" + UUID.randomUUID(), "true");
		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(props,
				new StringDeserializer(), new StringDeserializer()).createConsumer()) {
			consumer.subscribe(java.util.List.of(KafkaTopics.WEEKLY_SENTIMENT_DLT));
			ConsumerRecord<String, String> dead = KafkaTestUtils.getSingleRecord(consumer,
					KafkaTopics.WEEKLY_SENTIMENT_DLT, Duration.ofSeconds(30));

			assertThat(dead.key()).isEqualTo(email);
			assertThat(dead.value()).contains(email);
		}
	}
}
