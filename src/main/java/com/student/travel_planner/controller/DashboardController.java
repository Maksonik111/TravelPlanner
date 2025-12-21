package com.student.travel_planner.controller;

import com.student.travel_planner.model.Role;
import com.student.travel_planner.model.User;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final UserService userService;

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        String username = authentication.getName();
        User user = userService.findByUsername(username)
                .orElse(null);

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.isAccountNonLocked()) {
            return "redirect:/login?error=locked";
        }

        if (user.getRole() == Role.ROLE_ADMIN) {
            return "redirect:/admin";
        }
        if (user.getRole() == Role.ROLE_PLANNER) {
            return "redirect:/planner";
        }
        return "redirect:/traveler";
    }
}
