package Amruaz.journalApp.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import Amruaz.journalApp.model.JournalEntryEvent;
import Amruaz.journalApp.model.JournalEventType;
import Amruaz.journalApp.model.JournalStats;

@ExtendWith(MockitoExtension.class)
class EntryStatsServiceTest {

	@Mock
	private StringRedisTemplate redis;

	@Mock
	private HashOperations<String, Object, Object> hashOps;

	@InjectMocks
	private EntryStatsService service;

	@Captor
	private ArgumentCaptor<List<String>> keysCaptor;

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Test
	void newEventIsAppliedUsingUserAndEventKeys() {
		JournalEntryEvent event = JournalEntryEvent.of(JournalEventType.CREATED, "amruta", "entry-1");
		when(redis.execute(any(RedisScript.class), anyList(), any(), any(), any())).thenReturn(1L);

		assertThat(service.record(event)).isTrue();

		verify(redis).execute(any(RedisScript.class), keysCaptor.capture(),
				eq("86400"), eq("created"), eq(event.occurredAt().toString()));
		assertThat(keysCaptor.getValue()).containsExactly(
				"journal:processed-event:" + event.eventId(),
				"journal:stats:amruta");
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Test
	void duplicateEventIsIgnored() {
		JournalEntryEvent event = JournalEntryEvent.of(JournalEventType.DELETED, "amruta", "entry-1");
		when(redis.execute(any(RedisScript.class), anyList(), any(), any(), any())).thenReturn(0L);

		assertThat(service.record(event)).isFalse();
	}

	@Test
	void statsAreReadFromTheRedisHash() {
		Map<Object, Object> hash = new HashMap<>();
		hash.put("created", "5");
		hash.put("updated", "2");
		hash.put("lastActivity", "2026-12-08T00:00:00Z");
		when(redis.<Object, Object>opsForHash()).thenReturn(hashOps);
		when(hashOps.entries("journal:stats:amruta")).thenReturn(hash);

		JournalStats stats = service.getStats("amruta");

		assertThat(stats).isEqualTo(new JournalStats(5, 2, 0, "2026-12-08T00:00:00Z"));
	}

	@Test
	void unknownUserHasEmptyStats() {
		when(redis.<Object, Object>opsForHash()).thenReturn(hashOps);
		when(hashOps.entries("journal:stats:nobody")).thenReturn(Map.of());

		assertThat(service.getStats("nobody")).isEqualTo(JournalStats.empty());
	}
}
