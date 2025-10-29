package com.meeting.organiser.smartmeeting.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/")
public class HomeController {

    // Root URL redirects to login page
    @GetMapping("")
    public String home() {
        return "redirect:/login";
    }

    // Show the main menu page (after login) with user info
    @GetMapping("/menu")
    public String showMenu(Model model, Authentication authentication) {
        String username = authentication.getName();
        String role = authentication.getAuthorities().stream()
            .findFirst()
            .map(a -> a.getAuthority().replace("ROLE_", ""))
            .orElse("UNKNOWN");

        model.addAttribute("username", username);
        model.addAttribute("role", role);

        return "menu"; // maps to menu.html
    }

    // Optional: Handle logout redirect
    @GetMapping("/logout-success")
    public String logoutPage() {
        return "redirect:/login?logout=true";
    }
}
