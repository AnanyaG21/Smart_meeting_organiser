package com.meeting.organiser.smartmeeting.repository;

import com.meeting.organiser.smartmeeting.model.TeacherTimetable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;

public interface TeacherTimetableRepository extends JpaRepository<TeacherTimetable, Long> {

    @Query("""
    SELECT t.teacher.id
    FROM TeacherTimetable t
    WHERE t.day = :day
      AND (t.startTime < :end AND t.endTime > :start)
      AND t.status = 'Busy'
""")
List<Long> findBusyTeachers(@Param("day") String day,
                            @Param("start") LocalTime start,
                            @Param("end") LocalTime end);

}


