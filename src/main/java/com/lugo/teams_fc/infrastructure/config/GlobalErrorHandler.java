package com.lugo.teams_fc.infrastructure.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@ControllerAdvice
public class GlobalErrorHandler {

    private static final String DEFAULT_ERROR_VIEW = "error";

    // Maneja explicitamente ResponseStatusException (respeta su status)
    @ExceptionHandler(ResponseStatusException.class)
    public Object handleResponseStatusException(ResponseStatusException ex,
                                                HttpServletRequest request,
                                                HttpServletResponse response,
                                                Model model) {
         HttpStatus status = (HttpStatus) ex.getStatusCode();

        String path = request.getRequestURI();
        String reason = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();

        String accept = request.getHeader("Accept");
        boolean wantsJson = accept != null && accept.contains("application/json");
        boolean esApi = path != null && path.startsWith("/api/");

        if (wantsJson || esApi) {
            return ResponseEntity.status(status)
                    .body(Map.of("error", reason, "status", status.value(), "path", path));
        } else {
            // Para vistas HTML: setear el status en la response y devolver la vista
            response.setStatus(status.value());
            model.addAttribute("status", status.value());
            model.addAttribute("message", reason);
            model.addAttribute("path", path);
            return DEFAULT_ERROR_VIEW; // templates/error.html
        }
    }

    // 404 para rutas sin handler y recursos estáticos inexistentes
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public Object manejar404(Exception ex,
                             HttpServletRequest request,
                             HttpServletResponse response,
                             Model model) {

        String path = request.getRequestURI();
        String accept = request.getHeader("Accept");

        boolean quiereJson = accept != null && accept.contains("application/json");
        boolean esApi = path != null && path.startsWith("/api/");

        String msg = "La página o recurso no existe: " + path;

        if (quiereJson || esApi) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", msg, "path", path));
        } else {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            model.addAttribute("status", HttpStatus.NOT_FOUND.value());
            model.addAttribute("message", msg);
            model.addAttribute("path", path);
            return DEFAULT_ERROR_VIEW;
        }
    }

    // 500 genérico — atrapa cualquier excepción no manejada
    @ExceptionHandler(Exception.class)
    public Object manejar500(Exception ex,
                             HttpServletRequest request,
                             HttpServletResponse response,
                             Model model) {
        String path = request.getRequestURI();
        String accept = request.getHeader("Accept");
        String msg = ex.getMessage() != null ? ex.getMessage() : "Ocurrió un error interno.";

        boolean quiereJson = accept != null && accept.contains("application/json");
        boolean esApi = path != null && path.startsWith("/api/");

        if (quiereJson || esApi) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", msg, "path", path));
        } else {
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            model.addAttribute("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            model.addAttribute("message", msg);
            model.addAttribute("path", path);
            return DEFAULT_ERROR_VIEW;
        }
    }
}
