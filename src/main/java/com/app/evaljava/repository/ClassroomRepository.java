package com.app.evaljava.repository;

import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    Optional<Classroom> findByCode(String code);

    List<Classroom> findByTeacher(User teacher);
}
