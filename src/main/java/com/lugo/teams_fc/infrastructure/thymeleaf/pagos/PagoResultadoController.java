package com.lugo.teams_fc.infrastructure.thymeleaf.pagos;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/pago")
public class PagoResultadoController {

    @GetMapping("/resultado")
    public String resultadoPago(
            @RequestParam(required = false) String cod_respuesta,
            @RequestParam(required = false) String ref_payco,
            @RequestParam(required = false) String banco,
            @RequestParam(required = false) String mensaje,
            @RequestParam(required = false) String plan,      // nuevo: nombre del plan comprado
            @RequestParam(required = false) Long leagueId,    // nuevo: id de la liga
            Model model) {

        // Definir mensajes según el código de respuesta
        String estado;
        String mensajeUsuario;
        String alertaColor;
        String titulo;

        switch (cod_respuesta) {
            case "1":
                estado = "exitoso";
                titulo = "✅ ¡Pago exitoso!";
                mensajeUsuario = "Tu plan ha sido activado. Ya puedes disfrutar de todos los beneficios.";
                alertaColor = "success";
                break;
            case "2":
                estado = "rechazado";
                titulo = "❌ Pago rechazado";
                mensajeUsuario = "El pago fue rechazado. Por favor, intenta con otro método de pago.";
                alertaColor = "danger";
                break;
            case "3":
                estado = "pendiente";
                titulo = "⏳ Pago pendiente";
                mensajeUsuario = "El pago está pendiente de confirmación. Te notificaremos cuando se complete.";
                alertaColor = "warning";
                break;
            default:
                estado = "error";
                titulo = "⚠️ Error inesperado";
                mensajeUsuario = "Ocurrió un error inesperado. Por favor, contacta a soporte.";
                alertaColor = "secondary";
                break;
        }

        // Si se recibió el nombre del plan, lo mostramos
        if (plan != null && !plan.isEmpty()) {
            mensajeUsuario = mensajeUsuario.replace("Tu plan", "El plan " + plan);
        }

        model.addAttribute("titulo", titulo);
        model.addAttribute("mensaje", mensajeUsuario);
        model.addAttribute("alertaColor", alertaColor);
        model.addAttribute("refPayco", ref_payco);
        model.addAttribute("plan", plan);
        model.addAttribute("leagueId", leagueId);

        return "pago/resultado";
    }
}