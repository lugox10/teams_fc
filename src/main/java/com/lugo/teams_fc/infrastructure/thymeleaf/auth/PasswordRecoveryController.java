package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ForgotPasswordRequestDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ResetPasswordDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PasswordRecoveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/web/auth")
@RequiredArgsConstructor
public class PasswordRecoveryController {

    private final PasswordRecoveryService passwordRecoveryService;

    // 1. Mostrar formulario de reset (con token en URL)
    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        model.addAttribute("resetPasswordDTO", new ResetPasswordDTO());
        model.addAttribute("navbarType", "minimal");
        return "auth/reset-password";
    }

    // 2. Procesar nueva contraseña (POST único)
    @PostMapping("/reset-password")
    public String processResetPassword(
            @Valid @ModelAttribute("resetPasswordDTO") ResetPasswordDTO request,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {

        // IMPORTANTE: Agregar el token al modelo si hay error
        model.addAttribute("token", request.getToken());
        model.addAttribute("navbarType", "minimal");

        if (result.hasErrors()) {
            model.addAttribute("alertMessage", "❌ Por favor corrige los errores");
            model.addAttribute("alertType", "danger");
            return "auth/reset-password";
        }

        boolean success = passwordRecoveryService.resetPassword(request);

        if (success) {
            redirectAttributes.addFlashAttribute("alertMessage",
                    "✅ Contraseña actualizada exitosamente. Ahora puedes iniciar sesión.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/login";  // Cambiado de "/login" a "/web/login"
        } else {
            model.addAttribute("alertMessage",
                    "❌ Token inválido, expirado o las contraseñas no coinciden");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/reset-password";
        }
    }

    // 3. Procesar solicitud de recuperación (POST desde modal)
    @PostMapping("/forgot-password")
    public String processForgotPassword(
            @Valid ForgotPasswordRequestDTO request,
            BindingResult result,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Email inválido");
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/login?forgotPasswordError=true";
        }

        try {
            boolean emailSent = passwordRecoveryService.initiatePasswordRecovery(request);

            // SIEMPRE mostrar mensaje (por seguridad)
            redirectAttributes.addFlashAttribute("alertMessage",
                    "✅ Si el email está registrado, recibirás un enlace para restablecer tu contraseña.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);

            // Añadir parámetro para que JavaScript lo detecte
            return "redirect:/web/auth/forgot-password/confirm?notification=email_sent";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("alertMessage",
                    "❌ Error: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/login?forgotPasswordError=true";
        }
    }

    // Página de confirmación
    @GetMapping("/forgot-password/confirm")
    public String showConfirmationPage(Model model,
                                       @RequestParam(required = false) String notification) {
        model.addAttribute("navbarType", "minimal");

        // Forzar toast si viene de proceso exitoso
        if ("email_sent".equals(notification)) {
            model.addAttribute("alertMessage",
                    "✅ Si el email está registrado, recibirás un enlace para restablecer tu contraseña.");
            model.addAttribute("alertType", "success");
            model.addAttribute("showToast", true);
        }

        return "auth/forgot-password-confirm";
    }
}