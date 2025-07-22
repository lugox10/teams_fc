package com.lugo.teams_fc.infrastructure.thymeleaf.advise;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalErrorHandler {

    @ExceptionHandler (Exception.class)
    public String manejarErrores(Exception ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error";
    }
}
