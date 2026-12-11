package Amruaz.journalApp.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;

import Amruaz.journalApp.Entity.JournalEntry;

class RedisCacheConfigTest {

	@Test
	void journalEntrySurvivesARoundTripThroughTheRedisJsonSerializer() {
		GenericJackson2JsonRedisSerializer serializer = RedisCacheConfig.valueSerializer();
		JournalEntry entry = new JournalEntry();
		entry.setId("abc123");
		entry.setTitle("Day one");
		entry.setContent("Feeling great today");
		entry.setDate(LocalDateTime.of(2026, 12, 8, 1, 30));

		byte[] bytes = serializer.serialize(entry);

		String json = new String(bytes, StandardCharsets.UTF_8);
		assertThat(json).contains("\"title\":\"Day one\"").contains("2026-12-08T01:30:00");

		Object restored = serializer.deserialize(bytes);
		assertThat(restored).isInstanceOf(JournalEntry.class);
		JournalEntry back = (JournalEntry) restored;
		assertThat(back.getId()).isEqualTo("abc123");
		assertThat(back.getTitle()).isEqualTo("Day one");
		assertThat(back.getContent()).isEqualTo("Feeling great today");
		assertThat(back.getDate()).isEqualTo(LocalDateTime.of(2026, 12, 8, 1, 30));
	}
}
