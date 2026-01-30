package com.app.evaljava.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "submissions")
public class Submission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User student;

    @ManyToOne
    private Exam exam;


    @Column(columnDefinition = "TEXT")
    private String respuesta;

    @Column(columnDefinition = "TEXT")
    private String resultado;

    private Double nota;

    @Column(name = "submitted_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant submittedAt;


    @Column(columnDefinition = "TEXT")
    private String comentarioDocente;

    @Column(columnDefinition = "TEXT")
    private String comentarioIA;

    private Double notaSugerida;


    private java.time.Instant gradedAt;



}
