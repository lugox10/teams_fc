/*package com.lugo.teams_fc.infrastructure.thymeleaf.advise;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.stream.Collectors;

@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE) // Menor prioridad
public class GlobalErrorHandler {

    private final Logger log = LoggerFactory.getLogger(GlobalErrorHandler.class);

    private boolean isAjax(HttpServletRequest request) {
        String accept = Optional.ofNullable(request.getHeader("Accept")).orElse("");
        String xrw = Optional.ofNullable(request.getHeader("X-Requested-With")).orElse("");
        return accept.contains(MediaType.APPLICATION_JSON_VALUE) || "XMLHttpRequest".equalsIgnoreCase(xrw);
    }

  //  @ExceptionHandler(ResponseStatusException.class)
  //  public Object handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
  //      // LOGS PARA DEPURACIÓN
  //      System.out.println("🔥🔥🔥 GlobalErrorHandler CAPTURÓ excepción: " + ex.getReason());
  //      System.out.println("   URI: " + request.getRequestURI());
  //      System.out.println("   Status: " + ex.getStatusCode());
//
  //      // 🔥 NO INTERCEPTAR las peticiones de participación de jugadores
  //      String requestURI = request.getRequestURI();
  //      if (requestURI != null && requestURI.contains("/web/player/participacion/")) {
  //          System.out.println("🔴 DEJANDO PASAR al controlador de participación");
  //          throw ex; // RELANZAR para que el controlador las maneje
  //      }
//
  //      log.warn("Business error [{}]: {}", ex.getStatusCode(), ex.getReason());
//
  //      if (isAjax(request)) {
  //          return ResponseEntity.status(ex.getStatusCode()).contentType(MediaType.APPLICATION_JSON)
  //                  .body(new ErrorPayload(ex.getStatusCode().value(), ex.getReason()));
  //      } else {
  //          String referer = Optional.ofNullable(request.getHeader("Referer")).orElse("/");
  //          FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
  //          if (flashMap != null) flashMap.put("error", ex.getReason() != null ? ex.getReason() : "Error de negocio");
  //          return new ModelAndView("redirect:" + referer);
  //      }
  //  }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String msg = ex.getBindingResult().getAllErrors().stream()
                .map(e -> Optional.ofNullable(e.getDefaultMessage()).orElse(e.getObjectName()))
                .collect(Collectors.joining("; "));
        log.warn("Validation failed: {}", msg);

        if (isAjax(request)) {
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
                    .body(new ErrorPayload(HttpStatus.BAD_REQUEST.value(), msg));
        } else {
            String referer = Optional.ofNullable(request.getHeader("Referer")).orElse("/");
            FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
            if (flashMap != null) flashMap.put("error", msg);
            return new ModelAndView("redirect:" + referer);
        }
    }

    @ExceptionHandler(Exception.class)
    public Object handleAny(Exception ex, HttpServletRequest request) {
        Throwable root = NestedExceptionUtils.getMostSpecificCause(ex);
        log.error("Unexpected error: {}", root == null ? ex.getMessage() : root.getMessage(), ex);

        String safeMsg = "Ha ocurrido un error inesperado. Contactá al administrador si persiste.";

        if (isAjax(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ErrorPayload(HttpStatus.INTERNAL_SERVER_ERROR.value(), safeMsg));
        } else {
            String referer = Optional.ofNullable(request.getHeader("Referer")).orElse("/");
            FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
            if (flashMap != null) flashMap.put("error", safeMsg);
            return new ModelAndView("redirect:" + referer);
        }
    }

    public static record ErrorPayload(int status, String message) {}
}*/