// notificaciones-visibilidad.js
console.log("Script de visibilidad cargado");

document.addEventListener('DOMContentLoaded', function() {
    console.log("DOM listo, buscando elementos...");
    const radioTodos = document.getElementById('notificarTodos');
    const radioSeleccion = document.getElementById('notificarSeleccion');
    const selectorDiv = document.getElementById('selectorJugadores');

    console.log("radioTodos:", radioTodos);
    console.log("radioSeleccion:", radioSeleccion);
    console.log("selectorDiv:", selectorDiv);

    if (!radioTodos || !radioSeleccion || !selectorDiv) {
        console.error("Faltan elementos. Revisa los IDs.");
        return;
    }

    function actualizarVisibilidad() {
        console.log("Actualizando visibilidad. radioSeleccion.checked =", radioSeleccion.checked);
        if (radioSeleccion.checked) {
            selectorDiv.style.display = 'block';
        } else {
            selectorDiv.style.display = 'none';
        }
    }

    radioTodos.addEventListener('change', actualizarVisibilidad);
    radioSeleccion.addEventListener('change', actualizarVisibilidad);

    // Estado inicial
    actualizarVisibilidad();
});