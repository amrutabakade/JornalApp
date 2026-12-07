package Amruaz.journalApp.Schedular;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;

import Amruaz.journalApp.Entity.JournalEntry;
import Amruaz.journalApp.Entity.UserEntry;
import Amruaz.journalApp.Repository.UserRepositoryImpl;
import Amruaz.journalApp.Service.EmailService;
import Amruaz.journalApp.Service.SentimentAnalysisService;

public class UserSchedular {

	@Autowired
	private UserRepositoryImpl userRepositoryImpl;
	
	@Autowired
	private EmailService emailService;
	
	@Autowired
	private SentimentAnalysisService sentimentAnalysisService;
	
	public void fetchUsersAndSendMail(String text)
	{
		//list users who have opted in for sentiment analysis
		List<UserEntry> users = userRepositoryImpl.getUsersForSentimentAnalysis();
		
		for(UserEntry user : users)
		{
			//get last 7 journal entries to  analysis
			List<JournalEntry> journal = user.getJournalEntries();
			List<String> last7days = journal.stream()
			        .filter(x -> x.getDate().isAfter(LocalDateTime.now().minusDays(7)))
			        .map(JournalEntry::getContent)
			        .toList();
			String singleText = String.join(" ", last7days);
			
			String sentiment = sentimentAnalysisService.getSentimentAnalysis(singleText);
			
			emailService.sendEmail(user.getEmail(), "Last 7 days report for sentiment analysis" , sentiment);
		}
	}
}
