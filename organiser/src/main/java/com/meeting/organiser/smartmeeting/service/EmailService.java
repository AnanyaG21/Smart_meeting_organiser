package com.meeting.organiser.smartmeeting.service;

import com.meeting.organiser.smartmeeting.model.Meeting; // <-- import your Meeting entity
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    // Reusable method for sending a simple email
    public void sendSimpleMessage(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        message.setFrom("anu438260@gmail.com"); // your sender email
        mailSender.send(message);
    }

    // ✅ Send notifications when a meeting is created or deleted
    public void sendMeetingNotification(Meeting meeting, String action) {
        String subject;
        String messageText;

        if (action.equalsIgnoreCase("created")) {
            subject = "New Meeting Scheduled: " + meeting.getTopic();
            messageText = String.format(
                "Dear Participant,\n\nA new meeting '%s' has been scheduled for %s.\n\nRegards,\nSmart Meeting Organizer",
                meeting.getTopic(), meeting.getStartTime()
            );
        } else if (action.equalsIgnoreCase("deleted")) {
            subject = "Meeting Cancelled: " + meeting.getTopic();
            messageText = String.format(
                "Dear Participant,\n\nThe meeting '%s' scheduled on %s has been cancelled by the admin.\n\nRegards,\nSmart Meeting Organizer",
                meeting.getTopic(), meeting.getStartTime()
            );
        } else {
            // Just in case someone calls it with an unsupported action
            subject = "Meeting Notification";
            messageText = "You have a meeting update.";
        }

        // Send the notification to all participants
        meeting.getFacultyList().forEach(p ->
            sendSimpleMessage(p.getEmail(), subject, messageText)
        );
    }
}


