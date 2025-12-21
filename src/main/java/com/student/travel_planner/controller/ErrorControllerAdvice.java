package com.student.travel_planner.controller;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class ErrorControllerAdvice {

    @ExceptionHandler(AccessDeniedException.class)
    public String accessDenied(AccessDeniedException ex, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "Недостаточно прав для выполнения операции");
        return "redirect:/access-denied";
    }

    @ExceptionHandler(RuntimeException.class)
    public String runtime(RuntimeException ex, RedirectAttributes ra) {
        ra.addFlashAttribute("error", ex.getMessage() != null ? ex.getMessage() : "Произошла ошибка");
        return "redirect:/error";
    }
}
