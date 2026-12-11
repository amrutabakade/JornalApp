package Amruaz.journalApp.Service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SentimentAnalysisServiceTest {

	private final SentimentAnalysisService service = new SentimentAnalysisService();

	@Test
	void positiveWordsGivePositiveMood() {
		assertThat(service.getSentimentAnalysis("I was happy and grateful, what a great week"))
				.contains("POSITIVE");
	}

	@Test
	void negativeWordsGiveNegativeMood() {
		assertThat(service.getSentimentAnalysis("Tired, stressed and anxious. Everything felt terrible."))
				.contains("NEGATIVE");
	}

	@Test
	void balancedTextIsNeutral() {
		assertThat(service.getSentimentAnalysis("good day but a sad evening")).contains("NEUTRAL");
	}

	@Test
	void emptyTextIsHandled() {
		assertThat(service.getSentimentAnalysis("  ")).contains("No journal entries");
		assertThat(service.getSentimentAnalysis(null)).contains("No journal entries");
	}
}
