package com.app.evaljava.service.interfaces;

import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.User;

import java.util.List;

public interface EnrollmentService {
    void enrollStudentToClass(String classroomCode, User student);
    List<Classroom> getClassroomsForStudent(User student);
}
