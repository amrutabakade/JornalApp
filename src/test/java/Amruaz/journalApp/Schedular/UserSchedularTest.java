package Amruaz.journalApp.Schedular;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import Amruaz.journalApp.Entity.JournalEntry;
import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.UserRepositoryImpl;
import Amruaz.journalApp.Service.EmailService;
import Amruaz.journalApp.Service.SentimentAnalysisService;
import Amruaz.journalApp.kafka.KafkaEventPublisher;
import Amruaz.journalApp.model.SentimentData;

@ExtendWith(MockitoExtension.class)
class UserSchedularTest {

	@Mock
	private UserRepositoryImpl userRepository;
	@Mock
	private EmailService emailService;
	@Mock
	private SentimentAnalysisService sentimentService;
	@Mock
	private KafkaEventPublisher publisher;

	@InjectMocks
	private UserSchedular schedular;

	private static JournalEntry entry(String content, LocalDateTime date) {
		JournalEntry e = new JournalEntry();
		e.setTitle("t");
		e.setContent(content);
		e.setDate(date);
		return e;
	}

	private static UserEntry user(String name, String email, JournalEntry... entries) {
		UserEntry u = new UserEntry();
		u.setUsername(name);
		u.setEmail(email);
		u.setSentimentAnalysis(true);
		u.setJournalEntries(List.of(entries));
		return u;
	}

	@Test
	void reportIsPublishedToKafkaAndNotEmailedDirectly() {
		UserEntry amruta = user("amruta", "a@example.com", entry("happy day", LocalDateTime.now().minusDays(1)));
		when(userRepository.getUsersForSentimentAnalysis()).thenReturn(List.of(amruta));
		when(sentimentService.getSentimentAnalysis("happy day")).thenReturn("POSITIVE");
		when(publisher.publishSentiment(any())).thenReturn(true);

		schedular.fetchUsersAndSendMail();

		verify(publisher).publishSentiment(new SentimentData("a@example.com", "POSITIVE"));
		verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
	}

	@Test
	void fallsBackToDirectEmailWhenKafkaIsUnavailable() {
		UserEntry amruta = user("amruta", "a@example.com", entry("sad day", LocalDateTime.now().minusDays(2)));
		when(userRepository.getUsersForSentimentAnalysis()).thenReturn(List.of(amruta));
		when(sentimentService.getSentimentAnalysis("sad day")).thenReturn("NEGATIVE");
		when(publisher.publishSentiment(any())).thenReturn(false);

		schedular.fetchUsersAndSendMail();

		verify(emailService).sendEmail(eq("a@example.com"), anyString(), eq("NEGATIVE"));
	}

	@Test
	void usersWithoutRecentEntriesAreSkipped() {
		UserEntry quiet = user("quiet", "q@example.com",
				entry("old news", LocalDateTime.now().minusDays(30)),
				entry("no date", null));
		when(userRepository.getUsersForSentimentAnalysis()).thenReturn(List.of(quiet));

		schedular.fetchUsersAndSendMail();

		verify(publisher, never()).publishSentiment(any());
		verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
	}

	@Test
	void oneFailingUserDoesNotStopTheOthers() {
		UserEntry broken = user("broken", "b@example.com", entry("boom", LocalDateTime.now().minusDays(1)));
		UserEntry fine = user("fine", "f@example.com", entry("great", LocalDateTime.now().minusDays(1)));
		when(userRepository.getUsersForSentimentAnalysis()).thenReturn(List.of(broken, fine));
		when(sentimentService.getSentimentAnalysis("boom")).thenThrow(new IllegalStateException("analysis failed"));
		when(sentimentService.getSentimentAnalysis("great")).thenReturn("POSITIVE");
		when(publisher.publishSentiment(any())).thenReturn(true);

		schedular.fetchUsersAndSendMail();

		verify(publisher).publishSentiment(new SentimentData("f@example.com", "POSITIVE"));
	}
}
