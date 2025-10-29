package com.meeting.organiser.smartmeeting.controller;

import com.meeting.organiser.smartmeeting.model.*;
import com.meeting.organiser.smartmeeting.repository.*;
import com.meeting.organiser.smartmeeting.service.EmailService;
import com.meeting.organiser.smartmeeting.service.SchedulerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/meetings")
public class MeetingController {

    @Autowired
    private SchedulerService schedulerService;
    
    @Autowired
    private EmailService emailService;

    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private ClassroomRepository classroomRepository;

    @Autowired
    private UserRepository userRepository; // To access the logged-in user

    // Step 1: Load meeting form (HOD/Faculty input)
    @GetMapping("/schedule")
public String showMeetingForm(Model model) {
    Meeting meeting = new Meeting();
    meeting.setClassroom(new Classroom()); // 👈 Add this line
    model.addAttribute("meeting", meeting);
    model.addAttribute("teachers", teacherRepository.findAll());
    model.addAttribute("classrooms", classroomRepository.findAll());
    return "schedule_meeting";
} 
// =======================
//  Teacher Availability Dashboard
// =======================
@GetMapping("/teacher-dashboard")
public String showTeacherDashboard(
        @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        Model model) {

    // Call the service method to get time-wise available teachers
     Map<String, List<Teacher>> dashboard = schedulerService.getDailyTeacherAvailability(date);

    // Pass to the view
    model.addAttribute("dashboard", dashboard);
    model.addAttribute("selectedDate", date);

    return "teacher_dashboard"; // Name of Thymeleaf/JSP page
}



    // Step 2: Check availability based on date and time
   @PostMapping("/checkAvailability")
public String checkAvailability(@ModelAttribute Meeting meeting, Model model) {
    if (meeting.getClassroom() == null) {
        meeting.setClassroom(new Classroom()); // 👈 Add this line
    }

    // Your existing logic...
    LocalDate date = meeting.getDate();
    LocalTime start = meeting.getStartTime();
    LocalTime end = meeting.getEndTime();

    if (!schedulerService.isValidMeetingTime(start, end)) {
        model.addAttribute("error", "Invalid time — meetings allowed only between 8:30 AM and 4:00 PM (excluding 10:30-11:00 & 1–2).");
        return "schedule_meeting";
    }

    List<Teacher> availableTeachers = schedulerService.findAvailableTeachers(date, start, end);
    List<Classroom> availableClassrooms = schedulerService.findAvailableClassrooms(date, start, end);

    model.addAttribute("meeting", meeting);
    model.addAttribute("availableTeachers", availableTeachers);
    model.addAttribute("availableClassrooms", availableClassrooms);

    if (availableTeachers.isEmpty() || availableClassrooms.isEmpty()) {
        model.addAttribute("error", "No available teachers or classrooms for the selected time!");
    }
    return "schedule_meeting";
}

    // Step 3: Confirm and save meeting
    @PostMapping("/save")
public String saveMeeting(@ModelAttribute Meeting meeting, Model model) {
    System.out.println("Submitted Classroom ID: " + meeting.getClassroomId());
    System.out.println("Selected teacher IDs: " + meeting.getFacultyListIds());

    // ✅ 1. Set classroom
    if (meeting.getClassroomId() != null) {
        Classroom selectedClassroom = classroomRepository.findById(meeting.getClassroomId()).orElse(null);
        meeting.setClassroom(selectedClassroom);
    } else {
        model.addAttribute("error", "Classroom must be selected.");
        return "schedule_meeting";
    }

    // ✅ 2. Set faculty list
    List<Long> selectedTeacherIds = meeting.getFacultyListIds();
    if (selectedTeacherIds != null && !selectedTeacherIds.isEmpty()) {
        List<Teacher> selectedTeachers = teacherRepository.findAllById(selectedTeacherIds);
        meeting.setFacultyList(selectedTeachers);
    } else {
        model.addAttribute("error", "At least one teacher must be selected.");
        return "schedule_meeting";
    }

    // ✅ 3. Attach scheduledBy and save
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    String username = auth.getName();
    User currentUser = userRepository.findByUsername(username).orElse(null);

    if (currentUser != null) {
        if ("FACULTY".equals(currentUser.getRole()) && currentUser.getTeacher() != null) {
            meeting.setScheduledBy(currentUser.getTeacher().getName());
        } else {
            meeting.setScheduledBy("HOD - " + currentUser.getUsername());
        }
    }

    String result = schedulerService.scheduleMeeting(meeting);

    if (result.contains("successfully")) {
        model.addAttribute("success", result);
        // Send notification emails to the faculty members scheduled for this meeting
        try {
            sendNotificationEmails(meeting);
        } catch (Exception e) {
            // Log and continue — email failures shouldn't break the scheduling flow
            System.err.println("Failed to send notification emails: " + e.getMessage());
        }
    } else {
        model.addAttribute("error", result);
    }

    model.addAttribute("meeting", new Meeting());
    model.addAttribute("teachers", teacherRepository.findAll());
    model.addAttribute("classrooms", classroomRepository.findAll());

    return "schedule_meeting";
}
private void sendNotificationEmails(Meeting meeting) {
    String subject = "New Meeting Scheduled: " + meeting.getTopic();
    StringBuilder messageBuilder = new StringBuilder();
    messageBuilder.append("Dear Faculty,\n\n")
        .append("You have been scheduled for a meeting.\n\n")
        .append("Details:\n")
        .append("Date: ").append(meeting.getDate()).append("\n")
        .append("Time: ").append(meeting.getStartTime()).append(" - ").append(meeting.getEndTime()).append("\n")
        .append("Classroom: ").append(meeting.getClassroom() != null ? meeting.getClassroom().getRoomNumber() : "N/A").append("\n")
        .append("Topic: ").append(meeting.getTopic()).append("\n\n")
        .append("Please be available.\n\n")
        .append("Regards,\nMeeting Scheduler");

    String message = messageBuilder.toString();

    for (Teacher teacher : meeting.getFacultyList()) {
        if (teacher.getEmail() != null && !teacher.getEmail().isEmpty()) {
            emailService.sendSimpleMessage(teacher.getEmail(), subject, message);
        }
    }
}
    // Step 4: View all scheduled meetings
    @GetMapping("/all")
    public String viewAllMeetings(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        User currentUser = userRepository.findByUsername(username).orElse(null);

        // HOD sees all meetings, Faculty sees only their own
        if (currentUser != null && "FACULTY".equals(currentUser.getRole()) && currentUser.getTeacher() != null) {
            // Use new repository method to find meetings where teacher is part of facultyList
            List<Meeting> facultyMeetings = meetingRepository.findByFacultyListContaining(currentUser.getTeacher());
            model.addAttribute("meetings", facultyMeetings);
        } else {
            model.addAttribute("meetings", meetingRepository.findAll());
        }

        return "meeting_list";
    }
   @DeleteMapping("/{id}")
public ResponseEntity<String> deleteMeeting(@PathVariable Long id) {
    try {
        Meeting meeting = meetingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Meeting not found"));
        // ✅ Force-load faculty list before deleting (prevents lazy-load issue)
        meeting.getFacultyList().size(); 

        // ✅ 1. Delete the meeting first
        schedulerService.deleteMeeting(id);

        // ✅ 2. Send email notification safely (no rollback or retry)
        try {
            emailService.sendMeetingNotification(meeting, "deleted");
        } catch (Exception e) {
            System.err.println("Email sending failed for meeting ID " + id + ": " + e.getMessage());
        }

        return ResponseEntity.ok("Meeting deleted successfully.");
    } catch (RuntimeException e) {
        return ResponseEntity.status(404).body(e.getMessage());
    } catch (Exception e) {
        // Generic fallback
        return ResponseEntity.status(500).body("Error deleting meeting: " + e.getMessage());
    }
}


}