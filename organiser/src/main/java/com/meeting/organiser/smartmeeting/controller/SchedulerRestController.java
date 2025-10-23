package com.meeting.organiser.smartmeeting.controller;

import com.meeting.organiser.smartmeeting.model.Classroom;
import com.meeting.organiser.smartmeeting.service.SchedulerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/scheduler")
public class SchedulerRestController {

    @Autowired
    private SchedulerService schedulerService;

    @GetMapping("/available_classrooms")
    public List<Classroom> getAvailableClassrooms(
            @RequestParam("date") String date,
            @RequestParam("start") String start,
            @RequestParam("end") String end) {

        LocalDate localDate = LocalDate.parse(date);
        LocalTime startTime = LocalTime.parse(start);
        LocalTime endTime = LocalTime.parse(end);

        return schedulerService.findAvailableClassrooms(localDate, startTime, endTime);
    }
}
