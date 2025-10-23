package com.meeting.organiser.smartmeeting.repository;

import com.meeting.organiser.smartmeeting.model.Meeting;
import com.meeting.organiser.smartmeeting.model.Teacher;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    List<Meeting> findByDate(LocalDate date);
    List<Meeting>findByScheduledBy(String scheduledBy);
    List<Meeting> findByDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
            LocalDate date, LocalTime end, LocalTime start);
            // New method to find meetings where the teacher is part of the facultyList
    List<Meeting> findByFacultyListContaining(Teacher teacher);
}  