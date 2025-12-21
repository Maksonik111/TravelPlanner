package com.student.travel_planner.controller;

import com.student.travel_planner.model.Role;
import com.student.travel_planner.service.UserService;
import org.springframework.security.core.Authentication;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam String role,
                             RedirectAttributes ra,
                             Authentication authentication) {
        try {
            Role newRole = Role.fromString(role);
            userService.changeUserRoleSafely(id, newRole, authentication.getName());
            ra.addFlashAttribute("success", "Роль пользователя обновлена: " + newRole.getDisplayName());
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/block")
    public String toggleBlock(@PathVariable Long id, RedirectAttributes ra, Authentication authentication) {
        try {
            userService.toggleUserBlockSafely(id, authentication.getName());
            ra.addFlashAttribute("success", "Статус блокировки пользователя обновлен.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra, Authentication authentication) {
        try {
            userService.deleteUserSafely(id, authentication.getName());
            ra.addFlashAttribute("success", "Пользователь удалён");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }
}
