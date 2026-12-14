package Amruaz.journalApp.Service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    private static final int LIMIT = 3;

    public boolean isAllowed(String username) {

        String key = "rate_limit:" + username;

        Long count = redisTemplate.opsForValue().increment(key);
        if (count == null) {
            return true;
        }

        if (count == 1) {
            redisTemplate.expire(key, Duration.ofMinutes(1));
        }

        return count <= LIMIT;
    }
}