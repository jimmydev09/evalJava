package com.app.evaljava.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "exam_attempts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"exam_id","student_id"}))
public class ExamAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) private Exam exam;
    @ManyToOne(optional = false) private User student;

    @Column(nullable = false, updatable = false)
    private Instant startedAt;

    private Instant submittedAt;

    @PrePersist
    void onCreate() {
        if (startedAt == null) startedAt = Instant.now();
    }

    private Integer focusLostCount = 0;
    private Boolean locked = false;
    private String  lockReason;
    private Instant lockedAt;

}
