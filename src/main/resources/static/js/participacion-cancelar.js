nombre: participacion-cancelar.js
document.addEventListener('DOMContentLoaded', function() {
    const btn = document.getElementById('btnCancelarParticipacion');
    const form = document.getElementById('formCancelarParticipacion');

    if (btn && form) {
        btn.addEventListener('click', function() {
            if (confirm('¿Seguro que querés cancelar tu participación?')) {
                if (confirm('¡Atención! Esta acción no se puede deshacer. ¿Querés continuar?')) {
                    form.submit();
                }
            }
        });
    }
});
