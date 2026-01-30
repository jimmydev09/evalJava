package com.app.evaljava.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ExamSessionLimiter {

    private static final Duration TTL = Duration.ofMinutes(5);

    private static final class Slot {
        final String sessionId;
        volatile Instant lastSeen;
        Slot(String sessionId, Instant lastSeen) {
            this.sessionId = sessionId;
            this.lastSeen = lastSeen;
        }
    }

    private final ConcurrentHashMap<String, Slot> slots = new ConcurrentHashMap<>();

    private String key(Long examId, Long userId) {
        return userId + ":" + examId;
    }


    public boolean acquire(Long examId, Long userId, String clientSid) {
        if (clientSid == null || clientSid.isBlank()) return true;
        final String k = key(examId, userId);
        final Instant now = Instant.now();

        for (;;) {
            Slot s = slots.get(k);

            if (s == null || s.lastSeen.isBefore(now.minus(TTL))) {
                Slot ns = new Slot(clientSid, now);
                if (s == null ? slots.putIfAbsent(k, ns) == null : slots.replace(k, s, ns))
                    return true;

                continue;
            }

            if (s.sessionId.equals(clientSid)) {
                s.lastSeen = now;
                return true;
            }

            return false;
        }
    }


    public void release(Long examId, Long userId, String clientSid) {
        final String k = key(examId, userId);
        Slot s = slots.get(k);
        if (s == null) return;
        if (clientSid == null || s.sessionId.equals(clientSid)) {
            slots.remove(k, s);
        }
    }
}
