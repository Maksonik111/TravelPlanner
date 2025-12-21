package com.student.travel_planner.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RoleHomeController {

    @GetMapping("/admin")
    public String adminHome() {
        return "admin/home";
    }

    @GetMapping("/planner")
    public String plannerHome() {
        return "planner/home";
    }

    @GetMapping("/traveler")
    public String travelerHome() {
        return "traveler/home";
    }
}
