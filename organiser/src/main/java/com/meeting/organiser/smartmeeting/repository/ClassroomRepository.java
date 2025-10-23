package com.meeting.organiser.smartmeeting.repository;

import com.meeting.organiser.smartmeeting.model.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
}