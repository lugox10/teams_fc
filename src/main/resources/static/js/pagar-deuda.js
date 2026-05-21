document.addEventListener('DOMContentLoaded', function() {
    const modal = document.getElementById('pagarDeudaModal');
    if (modal) {
        modal.addEventListener('show.bs.modal', function(event) {
            const button = event.relatedTarget;
            if (!button) return;
            const matchId = button.getAttribute('data-match-id');
            const jornada = button.getAttribute('data-jornada');
            const fecha = button.getAttribute('data-fecha');

            document.getElementById('modalMatchId').value = matchId;
            document.getElementById('modalJornada').innerText = jornada;
            document.getElementById('modalFecha').innerText = fecha;
        });
    }
});