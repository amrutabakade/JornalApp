package Amruaz.journalApp.model;

/**
 * Kafka payload for the weekly sentiment report. Produced by the scheduler,
 * consumed by the notification listener which sends the email.
 */
public record SentimentData(String email, String sentiment) {
}
