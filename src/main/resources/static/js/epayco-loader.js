/**
 * pago-dinamico.js
 * Maneja los botones de pago dinámicos para generar links de ePayco.
 */
$(document).ready(function() {
    $('.btn-pago-dinamico').click(function(e) {
        e.preventDefault();
        var button = $(this);
        var leagueId = button.data('league-id');
        var plan = button.data('plan');

        // Mostrar estado de carga
        button.text('Generando link...').prop('disabled', true);

        $.ajax({
            url: '/teams-fc/web/league/generar-link-pago',
            method: 'POST',
            data: { leagueId: leagueId, plan: plan },
            success: function(url) {
                // Redirigir al link de pago
                window.location.href = url;
            },
            error: function(xhr, status, error) {
                alert('Error al generar el link. Intenta de nuevo.');
                button.text('Pagar con ePayco').prop('disabled', false);
            }
        });
    });
});