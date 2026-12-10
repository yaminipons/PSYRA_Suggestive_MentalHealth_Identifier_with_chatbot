package com.psyra.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory sliding-window rate limiter for authentication and AI chat endpoints.
 */
@Service
public class RateLimitService {

    private final int authMaxRequests;
    private final int authWindowSeconds;
    private final int chatMaxRequests;
    private final int chatWindowSeconds;

    private final Map<String, Deque<Long>> requestWindows = new ConcurrentHashMap<>();

    public RateLimitService(
        @Value("${psyra.rate-limit.auth.max-requests:20}") int authMaxRequests,
        @Value("${psyra.rate-limit.auth.window-seconds:60}") int authWindowSeconds,
        @Value("${psyra.rate-limit.chat.max-requests:25}") int chatMaxRequests,
        @Value("${psyra.rate-limit.chat.window-seconds:60}") int chatWindowSeconds
    ) {
        this.authMaxRequests = authMaxRequests;
        this.authWindowSeconds = authWindowSeconds;
        this.chatMaxRequests = chatMaxRequests;
        this.chatWindowSeconds = chatWindowSeconds;
    }

    public boolean allowAuthRequest(String clientKey) {
        return allow("auth:" + clientKey, authMaxRequests, authWindowSeconds);
    }

    public boolean allowChatRequest(String clientKey) {
        return allow("chat:" + clientKey, chatMaxRequests, chatWindowSeconds);
    }

    private boolean allow(String bucketKey, int maxRequests, int windowSeconds) {
        long nowSeconds = Instant.now().getEpochSecond();
        long cutoff = nowSeconds - windowSeconds;
        Deque<Long> timestamps = requestWindows.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                return false;
            }
            timestamps.addLast(nowSeconds);
            return true;
        }
    }
}
