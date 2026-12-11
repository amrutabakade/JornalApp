package Amruaz.journalApp.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import Amruaz.journalApp.model.JournalEntryEvent;
import Amruaz.journalApp.model.JournalStats;

/**
 * Redis-backed activity counters.
 *
 * <ul>
 *   <li>{@code journal:stats:{username}} - hash with created / updated / deleted / lastActivity</li>
 *   <li>{@code journal:processed-event:{eventId}} - idempotency marker (expires after one day)</li>
 * </ul>
 *
 * Kafka delivers at-least-once, so the same event can arrive twice. The "have I seen this
 * event" check and the counter update run in a single Lua script, which Redis executes
 * atomically - a redelivered event is therefore never counted twice.
 */
@Service
public class EntryStatsService {

	static final String STATS_KEY_PREFIX = "journal:stats:";
	static final String PROCESSED_KEY_PREFIX = "journal:processed-event:";
	static final Duration PROCESSED_TTL = Duration.ofDays(1);

	private static final String RECORD_ONCE_LUA = """
			if redis.call('SET', KEYS[1], '1', 'NX', 'EX', ARGV[1]) then
			  redis.call('HINCRBY', KEYS[2], ARGV[2], 1)
			  redis.call('HSET', KEYS[2], 'lastActivity', ARGV[3])
			  return 1
			end
			return 0
			""";

	private static final DefaultRedisScript<Long> RECORD_ONCE_SCRIPT =
			new DefaultRedisScript<>(RECORD_ONCE_LUA, Long.class);

	private final StringRedisTemplate redis;

	public EntryStatsService(StringRedisTemplate redis) {
		this.redis = redis;
	}

	/**
	 * @return true if the event was applied, false if it was a duplicate and got ignored
	 */
	public boolean record(JournalEntryEvent event) {
		Long applied = redis.execute(
				RECORD_ONCE_SCRIPT,
				List.of(PROCESSED_KEY_PREFIX + event.eventId(), STATS_KEY_PREFIX + event.username()),
				String.valueOf(PROCESSED_TTL.toSeconds()),
				event.type().name().toLowerCase(Locale.ROOT),
				event.occurredAt().toString());
		return applied != null && applied == 1L;
	}

	public JournalStats getStats(String username) {
		Map<Object, Object> hash = redis.opsForHash().entries(STATS_KEY_PREFIX + username);
		if (hash.isEmpty()) {
			return JournalStats.empty();
		}
		return new JournalStats(
				toLong(hash.get("created")),
				toLong(hash.get("updated")),
				toLong(hash.get("deleted")),
				(String) hash.get("lastActivity"));
	}

	private static long toLong(Object value) {
		return value == null ? 0L : Long.parseLong(value.toString());
	}
}
