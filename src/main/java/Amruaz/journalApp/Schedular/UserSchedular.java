package Amruaz.journalApp.Schedular;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import Amruaz.journalApp.Entity.JournalEntry;
import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.UserRepositoryImpl;
import Amruaz.journalApp.Service.EmailService;
import Amruaz.journalApp.Service.SentimentAnalysisService;
import Amruaz.journalApp.kafka.KafkaEventPublisher;
import Amruaz.journalApp.model.SentimentData;

/**
 * Weekly job: analyses each opted-in user's last 7 days of entries and hands the result to Kafka.
 * The email itself is sent by {@code SentimentNotificationConsumer}. If the broker is
 * unreachable, the job falls back to sending the email directly so no report is lost.
 */
@Component
public class UserSchedular {

	private static final Logger log = LoggerFactory.getLogger(UserSchedular.class);

	private final UserRepositoryImpl userRepositoryImpl;
	private final EmailService emailService;
	private final SentimentAnalysisService sentimentAnalysisService;
	private final KafkaEventPublisher kafkaEventPublisher;

	public UserSchedular(UserRepositoryImpl userRepositoryImpl, EmailService emailService,
			SentimentAnalysisService sentimentAnalysisService, KafkaEventPublisher kafkaEventPublisher) {
		this.userRepositoryImpl = userRepositoryImpl;
		this.emailService = emailService;
		this.sentimentAnalysisService = sentimentAnalysisService;
		this.kafkaEventPublisher = kafkaEventPublisher;
	}

	@Scheduled(cron = "${app.scheduler.weekly-sentiment-cron:0 0 9 * * SUN}")
	public void fetchUsersAndSendMail() {
		// users who have opted in for sentiment analysis
		List<UserEntry> users = userRepositoryImpl.getUsersForSentimentAnalysis();
		LocalDateTime since = LocalDateTime.now().minusDays(7);

		for (UserEntry user : users) {
			try {
				List<String> last7days = user.getJournalEntries().stream()
						.filter(x -> x.getDate() != null && x.getDate().isAfter(since))
						.map(JournalEntry::getContent)
						.filter(content -> content != null && !content.isBlank())
						.toList();
				if (last7days.isEmpty()) {
					continue;
				}

				String sentiment = sentimentAnalysisService.getSentimentAnalysis(String.join(" ", last7days));

				if (!kafkaEventPublisher.publishSentiment(new SentimentData(user.getEmail(), sentiment))) {
					log.warn("Kafka unavailable, sending report to {} directly", user.getEmail());
					emailService.sendEmail(user.getEmail(), "Last 7 days report for sentiment analysis", sentiment);
				}
			} catch (Exception e) {
				// one bad user must not stop the report for everybody else
				log.error("Weekly report failed for user {}", user.getUsername(), e);
			}
		}
	}
}
