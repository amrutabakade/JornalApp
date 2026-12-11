package Amruaz.journalApp.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Spring Cache backed by Redis. Values are stored as readable JSON (not Java serialization),
 * every cache entry expires after a configurable TTL, and nulls are never cached.
 */
@Configuration
@EnableCaching
public class RedisCacheConfig {

	/** Cache holding journal entries by id. */
	public static final String JOURNAL_ENTRIES = "journalEntries";

	@Bean
	public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory,
			@Value("${app.cache.journal-entry-ttl-minutes:10}") long ttlMinutes) {

		RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(Duration.ofMinutes(ttlMinutes))
				.disableCachingNullValues()
				.serializeKeysWith(SerializationPair.fromSerializer(new StringRedisSerializer()))
				.serializeValuesWith(SerializationPair.fromSerializer(valueSerializer()));

		return RedisCacheManager.builder(connectionFactory)
				.cacheDefaults(defaults)
				.build();
	}

	/** Package-visible so it can be unit tested without a Redis server. */
	static GenericJackson2JsonRedisSerializer valueSerializer() {
		ObjectMapper mapper = JsonMapper.builder()
				.addModule(new JavaTimeModule())
				.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
				.build();

		// Only our own classes and java.util collections may be deserialized from Redis.
		PolymorphicTypeValidator validator = BasicPolymorphicTypeValidator.builder()
				.allowIfSubType("Amruaz.journalApp.")
				.allowIfSubType("java.util.")
				.build();
		mapper.activateDefaultTyping(validator, ObjectMapper.DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY);

		return new GenericJackson2JsonRedisSerializer(mapper);
	}
}
