/**
 * checkout-handler.js
 * Configura el handler de ePayco y asigna eventos a los botones de pago.
 */
document.addEventListener('DOMContentLoaded', function() {
    // Verificar que ePayco esté cargado
    if (typeof ePayco === 'undefined') {
        console.error('ePayco no está cargado. Revisa la conexión a checkout.js');
        return;
    }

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
            var planName = this.dataset.planName;
            var planAmount = this.dataset.planAmount;
            var planDescription = this.dataset.planDescription;
            var leagueId = this.dataset.leagueId;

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
                response: window.location.origin + "/teams-fc/pago/resultado",
                extra1: leagueId,
                name_billing: "",
                address_billing: "",
                mobilephone_billing: ""
            };

            handler.open(data);
        });
    });
});