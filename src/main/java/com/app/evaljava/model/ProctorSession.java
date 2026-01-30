package com.app.evaljava.model;

import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity @Table(
        name = "proctor_session",
        indexes = {
                @Index(name="idx_ps_attempt", columnList="attempt_id"),
                @Index(name="idx_ps_status",  columnList="status")
        }
)
@Getter @Setter
public class ProctorSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false, fetch=FetchType.LAZY)
    @JoinColumn(name="attempt_id")
    private ExamAttempt attempt;

    @CreationTimestamp @Column(name="started_at", updatable=false)
    private Instant startedAt;

    @Column(name="ended_at") private Instant endedAt;

    @Column(name="device_fp", length=128) private String deviceFp;
    @Column(name="user_agent")            private String userAgent;
    @Column(name="ip_addr", length=64)    private String ipAddr;

    @Column(nullable=false) private boolean consent = false;
    @Column(name="last_heartbeat") private Instant lastHeartbeat;

    public enum Status { ACTIVE, ENDED, BLOCKED }
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16)
    private Status status = Status.ACTIVE;
}