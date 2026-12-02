package com.fleetops.cache;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Thin, explicit caching layer over Redis for fleet-level aggregates that are
 * read often (dashboard summaries) and change relatively rarely. Deliberately
 * not using the annotation-based @CacheResult so invalidation on writes stays
 * explicit and easy to reason about.
 */
@ApplicationScoped
public class CacheService {

    private static final Duration SUMMARY_TTL = Duration.ofMinutes(5);

    @Inject
    RedisDataSource redis;

    public Optional<String> getFleetSummary(Long organizationId) {
        ValueCommands<String, String> commands = redis.value(String.class);
        return Optional.ofNullable(commands.get(summaryKey(organizationId)));
    }

    public void putFleetSummary(Long organizationId, String json) {
        ValueCommands<String, String> commands = redis.value(String.class);
        commands.setex(summaryKey(organizationId), SUMMARY_TTL.toSeconds(), json);
    }

    public void invalidateFleetSummary(Long organizationId) {
        redis.key().del(summaryKey(organizationId));
    }

    public String cacheOrCompute(String key, Duration ttl, Supplier<String> compute) {
        ValueCommands<String, String> commands = redis.value(String.class);
        String cached = commands.get(key);
        if (cached != null) {
            return cached;
        }
        String computed = compute.get();
        commands.setex(key, ttl.toSeconds(), computed);
        return computed;
    }

    private String summaryKey(Long organizationId) {
        return "fleet:summary:" + organizationId;
    }
}
