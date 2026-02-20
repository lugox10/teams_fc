console.log("✅ Script de visibilidad cargado");

document.addEventListener('DOMContentLoaded', function() {
    console.log("🔍 DOM listo, buscando elementos...");

    const radioTodos = document.getElementById('notificarTodos');
    const radioSeleccion = document.getElementById('notificarSeleccion');
    const selectorDiv = document.getElementById('selectorJugadores');

    console.log("radioTodos:", radioTodos);
    console.log("radioSeleccion:", radioSeleccion);
    console.log("selectorDiv:", selectorDiv);

    if (!radioTodos || !radioSeleccion || !selectorDiv) {
        console.error("❌ No se encontraron los elementos. Revisa IDs.");
        return;
    }

    const checkboxes = selectorDiv.querySelectorAll('input[type="checkbox"]');

    function actualizarVisibilidad() {
        console.log("actualizarVisibilidad, radioSeleccion.checked =", radioSeleccion.checked);
        if (radioSeleccion.checked) {
            selectorDiv.style.display = 'block';
        } else {
            selectorDiv.style.display = 'none';
            checkboxes.forEach(cb => cb.checked = false);
        }
    }

    function actualizarEstadoCheckboxes() {
        if (radioTodos.checked) {
            checkboxes.forEach(cb => {
                cb.disabled = true;
                cb.checked = false;
            });
        } else {
            checkboxes.forEach(cb => cb.disabled = false);
        }
    }

    function actualizarTodo() {
        actualizarVisibilidad();
        actualizarEstadoCheckboxes();
    }

    radioTodos.addEventListener('change', actualizarTodo);
    radioSeleccion.addEventListener('change', actualizarTodo);

    actualizarTodo();
});