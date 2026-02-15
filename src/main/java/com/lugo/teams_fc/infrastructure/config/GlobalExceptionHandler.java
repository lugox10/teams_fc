/*package com.lugo.teams_fc.infrastructure.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Ocurrió un error interno en el servidor";
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", message));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public Object handleResponseStatusException(ResponseStatusException ex, HttpServletRequest req) {
        // ⚠️ NO interceptar las peticiones de participación de jugadores
        String requestURI = req.getRequestURI();
        if (requestURI != null && requestURI.contains("/web/player/participacion/")) {
            // Relanzamos para que el controlador específico (PlayerParticipationController) la maneje
            throw ex;
        }

        String accept = req.getHeader("Accept");
        // Si la petición espera JSON (API), devolvemos JSON con código y mensaje
        if (accept != null && accept.contains("application/json")) {
            return ResponseEntity.status(ex.getStatusCode()).body(Map.of(
                    "status", ex.getStatusCode().value(),
                    "message", ex.getReason()
            ));
        }

        // Petición HTML (form). Guardamos mensaje en sesión y redirigimos al referer o home player
        HttpSession session = req.getSession();
        session.setAttribute("flash_error", ex.getReason() != null ? ex.getReason() : "Ocurrió un error");
        String referer = req.getHeader("Referer");
        String target = (referer != null && !referer.isBlank()) ? referer : "/web/player/home";
        return "redirect:" + target;
    }

    @ExceptionHandler(Exception.class)
    public Object handleAnyException(Exception ex, HttpServletRequest req) {
        // fallback: loguear y devolver JSON o redirect con mensaje genérico
        ex.printStackTrace();
        String accept = req.getHeader("Accept");
        if (accept != null && accept.contains("application/json")) {
            return ResponseEntity.status(500).body(Map.of("status", 500, "message", "Error interno"));
        }
        req.getSession().setAttribute("flash_error", "Error interno, contactá con admin.");
        String referer = req.getHeader("Referer");
        String target = (referer != null && !referer.isBlank()) ? referer : "/web/player/home";
        return "redirect:" + target;
    }
}*/