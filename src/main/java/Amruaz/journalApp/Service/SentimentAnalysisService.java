package Amruaz.journalApp.Service;

import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

/**
 * Lightweight lexicon-based sentiment scorer (no external API needed).
 * It sits behind this one method, so it can be swapped for an ML model or a
 * third-party service without touching the scheduler or the Kafka consumers.
 */
@Service
public class SentimentAnalysisService {

	private static final Set<String> POSITIVE = Set.of(
			"happy", "good", "great", "love", "excited", "grateful", "proud", "calm", "peaceful", "joy",
			"wonderful", "amazing", "relaxed", "hopeful", "success", "fun", "motivated", "confident");

	private static final Set<String> NEGATIVE = Set.of(
			"sad", "bad", "angry", "tired", "stressed", "anxious", "worried", "upset", "lonely", "hate",
			"terrible", "awful", "depressed", "afraid", "frustrated", "fail", "failed", "exhausted");

	public String getSentimentAnalysis(String singleText) {
		if (singleText == null || singleText.isBlank()) {
			return "No journal entries to analyse this week.";
		}

		int positive = 0;
		int negative = 0;
		for (String word : singleText.toLowerCase(Locale.ROOT).split("[^a-z']+")) {
			if (POSITIVE.contains(word)) {
				positive++;
			} else if (NEGATIVE.contains(word)) {
				negative++;
			}
		}

		String mood;
		if (positive > negative) {
			mood = "POSITIVE";
		} else if (negative > positive) {
			mood = "NEGATIVE";
		} else {
			mood = "NEUTRAL";
		}
		return "Your last 7 days look " + mood + " (positive words: " + positive + ", negative words: " + negative + ").";
	}
}
