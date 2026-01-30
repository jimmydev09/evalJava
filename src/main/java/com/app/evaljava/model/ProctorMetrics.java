package com.app.evaljava.model;

import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;

@Entity @Table(
        name="proctor_metrics",
        uniqueConstraints = @UniqueConstraint(name="uq_pm_attempt", columnNames="attempt_id")
)
@Getter @Setter
public class ProctorMetrics {
    @Id @Column(name="attempt_id") private Long attemptId;

    @OneToOne(fetch=FetchType.LAZY) @MapsId
    @JoinColumn(name="attempt_id")
    private ExamAttempt attempt;

    @Column(nullable=false) private long totalGazeAwayMs = 0;
    @Column(nullable=false) private long totalNoFaceMs  = 0;
    @Column(nullable=false) private int  totalFullscreenExits = 0;
    @Column(nullable=false) private int  totalPaste = 0;
    @Column(nullable=false) private int  totalDevtools = 0;
    @Column(nullable=false) private long maxConsecGazeAwayMs = 0;
    @Column(nullable=false) private int  suspicionScore = 0;

    @UpdateTimestamp @Column(nullable=false) private Instant updatedAt;
}