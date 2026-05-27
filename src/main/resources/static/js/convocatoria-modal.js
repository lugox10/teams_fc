/**convocatoria modal js
 * Maneja el modal de convocatoria: copia los datos del jugador al formulario
 * Se ejecuta cuando el modal está a punto de mostrarse (evento 'show.bs.modal')
 */
document.addEventListener('DOMContentLoaded', function() {
    // Buscar el modal por su ID
    const modal = document.getElementById('convocarModal');
    if (!modal) {
        console.warn('No se encontró el modal #convocarModal');
        return;
    }

    // Agregar el evento que se dispara justo antes de mostrar el modal
    modal.addEventListener('show.bs.modal', function(event) {
        // El botón que activó el modal (el que tiene data-bs-toggle="modal")
        const button = event.relatedTarget;
        if (!button) {
            console.warn('No se pudo identificar el botón que abrió el modal');
            return;
        }

        // Leer los atributos data-* del botón
        const jugadorId = button.getAttribute('data-jugador-id');
        const jugadorNombre = button.getAttribute('data-jugador-nombre');
        const jugadorEmail = button.getAttribute('data-email');

        // Buscar los elementos dentro del modal
        const jugadorIdInput = document.getElementById('jugadorIdInput');
        const jugadorNombreSpan = document.getElementById('jugadorNombre');
        const jugadorEmailSpan = document.getElementById('jugadorEmail');

        // Asignar valores (si el elemento existe)
        if (jugadorIdInput) jugadorIdInput.value = jugadorId || '';
        if (jugadorNombreSpan) jugadorNombreSpan.textContent = jugadorNombre || 'Jugador no especificado';
        if (jugadorEmailSpan) jugadorEmailSpan.textContent = jugadorEmail || 'Email no disponible';

        // (Opcional) Para depuración, puedes descomentar la siguiente línea:
         console.log('Convocatoria preparada para jugador:', jugadorId, jugadorNombre, jugadorEmail);
    });
});