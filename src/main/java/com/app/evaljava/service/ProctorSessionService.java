package com.app.evaljava.service;

import com.app.evaljava.controller.ExamWebSocketController;
import com.app.evaljava.dto.ExamStatusEvent;
import com.app.evaljava.model.*;
import com.app.evaljava.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProctorSessionService {

    private final ExamAttemptRepository attemptRepo;
    private final ProctorSessionRepository sessionRepo;
    private final ProctorMetricsRepository metricsRepo;
    private final ExamWebSocketController wsController;
    private static final Duration TTL = Duration.ofSeconds(20);

    @Transactional
    public void start(ExamAttempt attempt, String deviceFp, String userAgent, String ip) {
        var actives = sessionRepo.findActiveForUpdate(attempt.getId());
        if (!actives.isEmpty()) {
            var s = actives.get(0);

            if (s.getLastHeartbeat() != null &&
                    s.getLastHeartbeat().isBefore(Instant.now().minus(TTL))) {
                s.setStatus(ProctorSession.Status.ENDED);
                s.setEndedAt(Instant.now());
                sessionRepo.save(s);
            } else {
                if (deviceFp != null && deviceFp.equals(s.getDeviceFp())) {
                    s.setLastHeartbeat(Instant.now());
                    sessionRepo.save(s);
                    return;
                }
                throw new ResponseStatusException(HttpStatus.LOCKED, "ACTIVE_ON_OTHER_DEVICE");
            }
        }

        var s = new ProctorSession();
        s.setAttempt(attempt);
        s.setConsent(true);
        s.setUserAgent(userAgent);
        s.setIpAddr(ip);
        s.setDeviceFp(deviceFp);
        s.setStatus(ProctorSession.Status.ACTIVE);
        s.setStartedAt(Instant.now());
        s.setLastHeartbeat(Instant.now());
        sessionRepo.save(s);
    }


    @Transactional
    public Map<String, Object> heartbeat(ExamAttempt attempt, long gazeAwayMs, long noFaceMs, int facesMax) {
        List<ProctorSession> actives = sessionRepo.findActiveForUpdate(attempt.getId());
        ProctorSession s;
        if (actives.isEmpty()) {
            s = new ProctorSession();
            s.setAttempt(attempt);
            s.setConsent(true);
            s.setStatus(ProctorSession.Status.ACTIVE);
            s.setLastHeartbeat(Instant.now());
            s = sessionRepo.save(s);
        } else {
            s = actives.get(0);
            s.setLastHeartbeat(Instant.now());
            sessionRepo.save(s);
        }

        ProctorMetrics m = metricsRepo.findById(attempt.getId()).orElseGet(() -> {
            ProctorMetrics x = new ProctorMetrics();
            x.setAttempt(attempt);
            x.setTotalGazeAwayMs(0L);
            x.setTotalNoFaceMs(0L);
            x.setMaxConsecGazeAwayMs(0L);
            x.setSuspicionScore(0);
            return x;
        });

        long totalGaze = m.getTotalGazeAwayMs() + gazeAwayMs;
        long totalNoFace = m.getTotalNoFaceMs() + noFaceMs;
        long maxConsec = Math.max(m.getMaxConsecGazeAwayMs(), gazeAwayMs);
        int currentScore = m.getSuspicionScore();

        int scoreInc = 0;
        if (gazeAwayMs > 2000) scoreInc += 1;
        if (noFaceMs > 1000) scoreInc += 2;
        if (facesMax > 1) scoreInc += 3;

        m.setTotalGazeAwayMs(totalGaze);
        m.setTotalNoFaceMs(totalNoFace);
        m.setMaxConsecGazeAwayMs(maxConsec);
        m.setSuspicionScore(currentScore + scoreInc);
        metricsRepo.save(m);

        boolean locked = false;
        String reason = null;
        if (m.getSuspicionScore() >= 5) {
            if (!Boolean.TRUE.equals(attempt.getLocked())) {
                attempt.setLocked(true);
                attempt.setLockedAt(Instant.now());
                attempt.setLockReason("Proctoring: score=" + m.getSuspicionScore());
                attemptRepo.save(attempt);
            }
            s.setStatus(ProctorSession.Status.BLOCKED);
            s.setEndedAt(Instant.now());
            sessionRepo.save(s);
            locked = true;
            reason = attempt.getLockReason();


            ExamStatusEvent evt = new ExamStatusEvent();
            evt.setExamId(String.valueOf(attempt.getExam().getId()));
            evt.setStudentId(String.valueOf(attempt.getStudent().getId()));
            evt.setStatus("LOCKED");
            evt.setReason(reason);
            evt.setTimestamp(System.currentTimeMillis());

            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    wsController.sendExamStatus(evt);
                }
            });
        }

        Map<String, Object> res = new HashMap<>();
        res.put("locked", locked);
        res.put("lockReason", reason);
        res.put("score", m.getSuspicionScore());
        return res;
    }

    @Transactional
    public void stop(ExamAttempt attempt) {
        var actives = sessionRepo.findActiveForUpdate(attempt.getId());
        if (actives.isEmpty()) return;
        var s = actives.get(0);
        s.setStatus(ProctorSession.Status.ENDED);
        s.setEndedAt(Instant.now());
        sessionRepo.save(s);
    }
}