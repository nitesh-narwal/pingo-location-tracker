package me.niteshh.locationtracker.geofence.infrastructure;

import java.time.Duration;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * {@code SETNX dedup:{reminderId}:{armedAt}} with a cooldown TTL -- layer 2
 * of the duplicate-alert defense in Section 9. Stops one reminder alerting
 * again if the user leaves and returns within the cooldown.
 */
@Component
public class RedisDedupLockAdapter {

    private final StringRedisTemplate redis;
    private final PingoProperties properties;

    public RedisDedupLockAdapter(StringRedisTemplate redis, PingoProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    public boolean tryAcquire(String dedupKey) {
        Duration ttl = Duration.ofMinutes(properties.getGeofence().getDedupCooldownMinutes());
        Boolean acquired = redis.opsForValue().setIfAbsent("dedup:" + dedupKey, "1", ttl);
        return Boolean.TRUE.equals(acquired);
    }
}
