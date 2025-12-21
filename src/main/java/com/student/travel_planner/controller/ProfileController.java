package com.student.travel_planner.controller;

import com.student.travel_planner.model.User;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/profile")
@PreAuthorize("isAuthenticated()")
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public String profileDetails(Model model, Authentication authentication) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        model.addAttribute("user", user);
        model.addAttribute("changePasswordForm", new ChangePasswordForm());
        return "profile/details";
    }

    @PostMapping("/update")
    public String updateProfile(@RequestParam String email, @RequestParam String fullName, Authentication authentication, RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        user.setEmail(email);
        user.setFullName(fullName);
        userService.updateUser(user);

        ra.addFlashAttribute("success", "Профиль успешно обновлен.");
        return "redirect:/profile";
    }

    @PostMapping("/change-password")
    public String changePassword(@ModelAttribute ChangePasswordForm form, Authentication authentication, RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        try {
            userService.changePassword(user.getId(), form.getOldPassword(), form.getNewPassword());
            ra.addFlashAttribute("success", "Пароль успешно изменен.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/profile";
    }

    // Для смены пароля
    public static class ChangePasswordForm {
        private String oldPassword;
        private String newPassword;

        public String getOldPassword() {
            return oldPassword;
        }

        public void setOldPassword(String oldPassword) {
            this.oldPassword = oldPassword;
        }

        public String getNewPassword() {
            return newPassword;
        }

        public void setNewPassword(String newPassword) {
            this.newPassword = newPassword;
        }
    }
}
