<script>
document.addEventListener('DOMContentLoaded', function() {
    // Configurar ePayco con tu public_key (la misma que usas en los botones)
    var handler = ePayco.checkout.configure({
        key: '2267baa87e1944e5fcfb1e18e1438b2e',
        test: true
    });

    // Asignar evento a todos los botones
    document.querySelectorAll('.btn-pago-programatico').forEach(function(btn) {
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
                extra1: leagueId, // ← ¡Esto es clave para tu webhook!
                // Datos del comprador (opcional, mejora la experiencia)
                name_billing: "",
                address_billing: "",
                mobilephone_billing: ""
            };

            handler.open(data);
        });
    });
});
</script>