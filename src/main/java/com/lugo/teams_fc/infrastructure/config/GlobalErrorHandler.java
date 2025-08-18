package com.lugo.teams_fc.infrastructure.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

@ControllerAdvice
public class GlobalErrorHandler {

    // 404 para rutas sin handler y recursos estáticos inexistentes
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public Object manejar404(Exception ex, HttpServletRequest request, Model model) {
        String accept = request.getHeader("Accept");
        String path = request.getRequestURI();

        boolean quiereJson = accept != null && accept.contains("application/json");
        boolean esApi = path != null && path.startsWith("/api/");

        if (quiereJson || esApi) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Recurso no encontrado", "path", path));
        } else {
            model.addAttribute("message", "La página o recurso no existe: " + path);
            return "error"; // templates/error.html
        }
    }

    // 500 genérico
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public Object manejar500(Exception ex, HttpServletRequest request, Model model) {
        String accept = request.getHeader("Accept");
        String path = request.getRequestURI();
        String msg = ex.getMessage() != null ? ex.getMessage() : "Ocurrió un error interno.";

        boolean quiereJson = accept != null && accept.contains("application/json");
        boolean esApi = path != null && path.startsWith("/api/");

        if (quiereJson || esApi) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", msg, "path", path));
        } else {
            model.addAttribute("message", msg);
            return "error";
        }
    }
}
