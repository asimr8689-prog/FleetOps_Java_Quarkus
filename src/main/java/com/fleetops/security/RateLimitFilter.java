package com.fleetops.security;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;

/**
 * Simple fixed-window rate limiter backed by Redis (INCR + EXPIRE), keyed by
 * client IP + current minute. Applied to every request ahead of authorization.
 */
@Provider
@Priority(Priorities.AUTHENTICATION - 100)
public class RateLimitFilter implements ContainerRequestFilter {

    @Inject
    RedisDataSource redis;

    @ConfigProperty(name = "fleetops.ratelimit.requests-per-minute", defaultValue = "120")
    int requestsPerMinute;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String clientKey = requestContext.getHeaderString("X-Forwarded-For");
        if (clientKey == null) {
            clientKey = "unknown";
        }
        long windowMinute = System.currentTimeMillis() / 60_000;
        String redisKey = "ratelimit:" + clientKey + ":" + windowMinute;

        ValueCommands<String, Long> commands = redis.value(Long.class);
        long count = commands.incrby(redisKey, 1);
        if (count == 1) {
            redis.key().expire(redisKey, Duration.ofMinutes(2));
        }
        if (count > requestsPerMinute) {
            requestContext.abortWith(Response.status(429)
                    .header("Retry-After", "60")
                    .entity("Rate limit exceeded, try again later")
                    .build());
        }
    }
}
