package com.meeting.organiser.smartmeeting.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Meeting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String topic;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String scheduledBy;
    
    @ManyToMany
     private List<Teacher> facultyList = new ArrayList<>();
     

    @ManyToOne
    private Classroom classroom;

    private String department;

    public Meeting() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id){this.id=id;}
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public List<Teacher> getFacultyList() {return facultyList;}
    public void setFacultyList(List<Teacher> facultyList){ this.facultyList = facultyList; }
    public Classroom getClassroom() { return classroom; }
    public void setClassroom(Classroom classroom) { this.classroom = classroom; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getScheduledBy() { return scheduledBy;}
    public void setScheduledBy(String scheduledBy) {this.scheduledBy = scheduledBy;}
    @Transient
        private List<Long> facultyListIds = new ArrayList<>();
    public List<Long> getFacultyListIds() { return facultyListIds;}
    public void setFacultyListIds(List<Long> facultyListIds) { this.facultyListIds = facultyListIds;}
    @Transient
private Long classroomId;

public Long getClassroomId() {
    return classroomId;
}

public void setClassroomId(Long classroomId) {
    this.classroomId = classroomId;
}

}
