package com.student.travel_planner.controller;

import com.student.travel_planner.model.Role;
import com.student.travel_planner.model.User;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            @RequestParam String fullName,
            Model model
    ) {
        try {
            if (username == null || username.trim().length() < 3) {
                model.addAttribute("error", "Имя пользователя должно быть минимум 3 символа");
                return "register";
            }
            if (password == null || password.length() < 6) {
                model.addAttribute("error", "Пароль должен быть минимум 6 символов");
                return "register";
            }
            if (!password.equals(confirmPassword)) {
                model.addAttribute("error", "Пароли не совпадают");
                return "register";
            }

            // По умолчанию всегда Traveler
            User user = new User(username.trim(), email.trim(), password, fullName.trim());
            user.setRole(Role.ROLE_TRAVELER); // Явно устанавливаем роль
            userService.registerUser(user);

            model.addAttribute("success", "Регистрация успешна! Теперь вы можете войти.");
            return "login";

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
    }
}
