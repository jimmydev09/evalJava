package com.app.evaljava.service.interfaces;

import com.app.evaljava.dto.ClassroomDTO;
import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.User;

import java.util.List;

public interface ClassroomService {
    Classroom createClassroom(ClassroomDTO dto, User teacher);
    List<Classroom> findByTeacher(User teacher);
    List<User> getStudentsInClass(Long classroomId);
    Classroom findById(Long id);

    Classroom updateName(Long id, String name, Long teacherId);
    void deleteClassroom(Long id, Long teacherId);
}
