package com.app.evaljava.service;

import com.app.evaljava.model.AuditLog;
import com.app.evaljava.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String username, String role, String action, String ip, String status)
    {
        log(username, role, action, ip, status, null, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String username,
                    String role,
                    String action,
                    String ip,
                    String status,
                    String payload,
                    String resultDetails) {
        AuditLog log = new AuditLog();
        log.setUsername(username);
        log.setRole(role);
        log.setAction(action);
        log.setIp(ip);
        log.setTimestamp(LocalDateTime.now());
        log.setStatus(status);
        log.setPayload(truncate(payload));
        log.setResultDetails(truncate(resultDetails));
        auditLogRepository.save(log);
    }


    public void safeLog(String username, String role, String action, String ip, String status) {
        safeLog(username, role, action, ip, status, null, null);
    }

    public void safeLog(String username,
                        String role,
                        String action,
                        String ip,
                        String status,
                        String payload,
                        String resultDetails) {
        try {
            log(username, role, action, ip, status, payload, resultDetails);
        } catch (Exception ignored) {

        }
    }
    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        int maxLength = 4000;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
