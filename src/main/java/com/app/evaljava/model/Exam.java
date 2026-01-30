package com.app.evaljava.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "exams")
public class Exam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;


    @Column(columnDefinition = "text")
    private String description;


    private Integer timeLimit;


    @Column(name = "start_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant startAt;

    @Column(name = "end_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant endAt;

    /** Aula a la que pertenece */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = true)
    private User teacher;

    @OneToMany(mappedBy = "exam")
    @JsonIgnore
    private List<Submission> submissions;
}
