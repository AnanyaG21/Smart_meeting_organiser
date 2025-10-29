package com.meeting.organiser.smartmeeting.service;

import com.meeting.organiser.smartmeeting.model.*;
import com.meeting.organiser.smartmeeting.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SchedulerService {

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private TeacherTimetableRepository teacherTimetableRepository;

    @Autowired
    private ClassroomTimetableRepository classroomTimetableRepository;

    @Autowired
    private MeetingRepository meetingRepository;

    /**
     * ✅ Validate meeting time — between 8:30 AM and 4:00 PM
     * and not during breaks (10:31–11:00 and 1:01–1:59)
     */
    public boolean isValidMeetingTime(LocalTime start, LocalTime end) {
        LocalTime startLimit = LocalTime.of(8, 30);
        LocalTime endLimit = LocalTime.of(16, 0);
        LocalTime shortBreakStart = LocalTime.of(10, 31);
        LocalTime shortBreakEnd = LocalTime.of(10, 59);
        LocalTime lunchStart = LocalTime.of(13, 01);
        LocalTime lunchEnd = LocalTime.of(13, 59);

        if (start.isBefore(startLimit) || end.isAfter(endLimit) || !start.isBefore(end)) {
            return false;
        }

        boolean duringShortBreak = (start.isBefore(shortBreakEnd) && end.isAfter(shortBreakStart));
        boolean duringLunchBreak = (start.isBefore(lunchEnd) && end.isAfter(lunchStart));

        return !(duringShortBreak || duringLunchBreak);
    }

    /**
     * ✅ Find available teachers based on their timetable.
     */
   public List<Teacher> findAvailableTeachers(LocalDate date, LocalTime start, LocalTime end) {
    String day = date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
    List<Teacher> allTeachers = teacherRepository.findAll();
    List<Long> busyTeacherIds = teacherTimetableRepository.findBusyTeachers(day, start, end);

    return allTeachers.stream()
            .filter(t -> !busyTeacherIds.contains(t.getId()))
            .collect(Collectors.toList());
}

public List<Classroom> findAvailableClassrooms(LocalDate date, LocalTime start, LocalTime end) {
    String day = date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
    List<Classroom> allRooms = classroomRepository.findAll();
    List<String> busyRooms = classroomTimetableRepository.findBusyRooms(day, start, end);

    List<Meeting> overlappingMeetings = meetingRepository
            .findByDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(date, end, start);
    List<String> meetingRooms = overlappingMeetings.stream()
            .map(m -> m.getClassroom().getRoomNumber())
            .toList();

    busyRooms.addAll(meetingRooms);

    System.out.println("Day: " + day);
    System.out.println("All classrooms: " + allRooms.stream().map(Classroom::getRoomNumber).toList());
    System.out.println("Busy rooms from timetable: " + busyRooms);
    System.out.println("Busy rooms from meetings: " + meetingRooms);

    Set<String> busyRoomsNormalized = busyRooms.stream()
            .map(String::trim)
            .map(String::toUpperCase)
            .map(room -> room.startsWith("C") ? room : "C" + room)
            .collect(Collectors.toSet());

    List<Classroom> available = allRooms.stream()
            .filter(room -> !busyRoomsNormalized.contains(room.getRoomNumber().trim().toUpperCase()))
            .collect(Collectors.toList());

    System.out.println("Available classrooms after filtering: " + available.stream().map(Classroom::getRoomNumber).toList());

    return available;
}


// NEW METHOD: Daily Teacher Availability Dashboard
public Map<String, List<Teacher>> getDailyTeacherAvailability(LocalDate date) {
    String day = date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);

    LocalTime start = LocalTime.of(8, 30);
    LocalTime end = LocalTime.of(16, 30);

    List<Teacher> allTeachers = teacherRepository.findAll();
    Map<String, List<Teacher>> dashboard = new LinkedHashMap<>();

    for (LocalTime time = start; time.isBefore(end); time = time.plusHours(1)) {
        LocalTime next = time.plusHours(1);
        List<Long> busyTeacherIds = teacherTimetableRepository.findBusyTeachers(day, time, next);
        List<Teacher> available = allTeachers.stream()
                .filter(t -> !busyTeacherIds.contains(t.getId()))
                .collect(Collectors.toList());
        String slotLabel = time + " - " + next;
        dashboard.put(slotLabel, available);
    }

    return dashboard;
}

   public String scheduleMeeting(Meeting meeting) {
    // Validate timing
    if (!isValidMeetingTime(meeting.getStartTime(), meeting.getEndTime())) {
        return "Invalid time — meetings are allowed only between 8:30 AM and 4:00 PM (excluding breaks: 10–10:30 AM and 1–2 PM).";
    }

    // Load managed classroom entity
    if (meeting.getClassroom() != null && meeting.getClassroom().getId() != null) {
        Classroom classroomFromDb = classroomRepository.findById(meeting.getClassroom().getId())
            .orElseThrow(() -> new RuntimeException("Classroom not found with id: " + meeting.getClassroom().getId()));
        meeting.setClassroom(classroomFromDb);
    } else {
        return "Classroom must be selected.";
    }

    // Load managed teachers entities
    if (meeting.getFacultyList() != null && !meeting.getFacultyList().isEmpty()) {
        List<Teacher> managedTeachers = meeting.getFacultyList().stream()
            .map(faculty -> teacherRepository.findById(faculty.getId())
                .orElseThrow(() -> new RuntimeException("Teacher not found with id: " + faculty.getId())))
            .collect(Collectors.toList());
        meeting.setFacultyList(managedTeachers);
    } else {
        return "At least one teacher must be selected.";
    }

    // Check if the same classroom or teacher is already booked
    List<Meeting> overlapping = meetingRepository
            .findByDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
                    meeting.getDate(),
                    meeting.getEndTime(),
                    meeting.getStartTime()
            );
            // Debug logs: check what meetings are found overlapping
    System.out.println("Checking overlapping meetings for date: " + meeting.getDate());
    overlapping.forEach(m -> 
        System.out.println("Overlapping meeting ID: " + m.getId() + " Date: " + m.getDate() + " Start: " + m.getStartTime() + " End: " + m.getEndTime())
    );

    boolean conflict = overlapping.stream().anyMatch(m ->
        (m.getClassroom() != null && meeting.getClassroom() != null &&
            m.getClassroom().getId().equals(meeting.getClassroom().getId())) ||

        (m.getFacultyList() != null && meeting.getFacultyList() != null &&
            m.getFacultyList().stream().anyMatch(selected ->
                meeting.getFacultyList().stream()
                        .anyMatch(current -> current.getId().equals(selected.getId()))
            ))
    );

    if (conflict) {
        return "Conflict detected — selected classroom or teacher is already booked during this time.";
    }

    // Save the meeting
    meetingRepository.save(meeting);
    return "Meeting scheduled successfully!";
}
public void deleteMeeting(Long meetingId) {
    if (!meetingRepository.existsById(meetingId)) {
        throw new RuntimeException("Meeting not found with id: " + meetingId);
    }
     
    meetingRepository.deleteById(meetingId);

}

}