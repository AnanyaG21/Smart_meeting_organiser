package com.meeting.organiser.smartmeeting.repository;

import com.meeting.organiser.smartmeeting.model.ClassroomTimetable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalTime;
import java.util.List;

public interface ClassroomTimetableRepository extends JpaRepository<ClassroomTimetable, Long> {

   @Query("""
    SELECT c.roomNumber
    FROM ClassroomTimetable c
    WHERE LOWER(c.day) = LOWER(:day)
      AND (c.startTime < :end AND c.endTime > :start)
      AND c.status = 'Busy'
""")
List<String> findBusyRooms(@Param("day") String day,
                           @Param("start") LocalTime start,
                           @Param("end") LocalTime end);

}


