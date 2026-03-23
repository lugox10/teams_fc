/**
 * checkout-handler.js
 * Configura el handler de ePayco y asigna eventos a los botones de pago.
 * Incluye parámetros en la URL de respuesta para mostrar el plan y la liga en la página de resultado.
 */
document.addEventListener('DOMContentLoaded', function() {
    // Verificar que ePayco esté cargado
    if (typeof ePayco === 'undefined') {
        console.error('ePayco no está cargado. Revisa la conexión a checkout.js');
        return;
    }

    // Configurar el handler de ePayco
    var handler = ePayco.checkout.configure({
        key: '2267baa87e1944e5fcfb1e18e1438b2e',
        test: true
    });

    var botones = document.querySelectorAll('.btn-pago-programatico');
    if (botones.length === 0) {
        console.warn('No se encontraron botones con la clase btn-pago-programatico');
        return;
    }

    botones.forEach(function(btn) {
        btn.addEventListener('click', function() {
            // Obtener datos del botón
            var planName = this.dataset.planName;
            var planAmount = this.dataset.planAmount;
            var planDescription = this.dataset.planDescription;
            var leagueId = this.dataset.leagueId;

            // Construir la URL de respuesta con los parámetros
            var responseUrl = window.location.origin + "/teams-fc/pago/resultado" +
                              "?plan=" + encodeURIComponent(planName) +
                              "&leagueId=" + encodeURIComponent(leagueId);

            // Datos para ePayco
            var data = {
                name: planName,
                description: planDescription,
                invoice: Date.now() + leagueId, // Factura única
                currency: "cop",
                amount: planAmount,
                tax_base: "0",
                tax: "0",
                country: "co",
                lang: "es",
                external: "false",
                confirmation: window.location.origin + "/teams-fc/webhook/epayco",
                response: responseUrl, // ← URL con parámetros plan y leagueId
                extra1: leagueId, // ← Para el webhook
                name_billing: "",
                address_billing: "",
                mobilephone_billing: ""
            };

            // Abrir el checkout de ePayco
            handler.open(data);
        });
    });
});