package com.lugo.teams_fc.infrastructure.thymeleaf.pagos;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/pago") // Nota: sin /web/ porque es público
public class PagoResultadoController {

    @GetMapping("/resultado")
    public String resultadoPago(
            @RequestParam(required = false) String cod_respuesta,
            @RequestParam(required = false) String ref_payco,
            @RequestParam(required = false) String banco,
            @RequestParam(required = false) String mensaje,
            Model model) {

        // cod_respuesta: 1 = Aprobada, 2 = Rechazada, 3 = Pendiente, 4 = Fallida
        String estado;
        String mensajeUsuario;
        String alertaColor;

        switch (cod_respuesta) {
            case "1":
                estado = "exitoso";
                mensajeUsuario = "¡Pago exitoso! Tu plan ha sido activado. Ya puedes disfrutar de tus beneficios.";
                alertaColor = "success";
                break;
            case "2":
                estado = "rechazado";
                mensajeUsuario = "El pago fue rechazado. Por favor, intenta con otro método de pago.";
                alertaColor = "danger";
                break;
            case "3":
                estado = "pendiente";
                mensajeUsuario = "El pago está pendiente de confirmación. Te notificaremos cuando se complete.";
                alertaColor = "warning";
                break;
            default:
                estado = "error";
                mensajeUsuario = "Ocurrió un error inesperado. Por favor, contacta a soporte.";
                alertaColor = "secondary";
                break;
        }

        model.addAttribute("estado", estado);
        model.addAttribute("mensaje", mensajeUsuario);
        model.addAttribute("alertaColor", alertaColor);
        model.addAttribute("refPayco", ref_payco);
        return "pago/resultado"; // plantilla en /templates/pago/resultado.html
    }
}