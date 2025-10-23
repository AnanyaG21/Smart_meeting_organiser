package com.meeting.organiser.smartmeeting.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/")
public class HomeController {

    // ✅ Root URL redirects to login page
    @GetMapping("")
    public String home() {
        return "redirect:/login";
    }

    // ✅ Show the main menu page (after login)
    @GetMapping("/menu")
    public String showMenu() {
        return "menu"; // maps to menu.html
    }

    // ✅ Optional: Handle logout redirect (if using Spring Security)
    @GetMapping("/logout-success")
    public String logoutPage() {
        return "redirect:/login?logout=true";
    }
}