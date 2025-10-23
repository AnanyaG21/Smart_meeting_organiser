package com.meeting.organiser.smartmeeting.repository;

import com.meeting.organiser.smartmeeting.model.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeacherRepository extends JpaRepository<Teacher, Long>
{
    
}
