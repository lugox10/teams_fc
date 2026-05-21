console.log("✅ Script de visibilidad cargado");

document.addEventListener('DOMContentLoaded', function() {
    console.log("🔍 DOM listo, buscando elementos...");

    const radioTodos = document.getElementById('notificarTodos');
    const radioSeleccion = document.getElementById('notificarSeleccion');
    const selectorDiv = document.getElementById('selectorJugadores');

    console.log("radioTodos:", radioTodos);
    console.log("radioSeleccion:", radioSeleccion);
    console.log("selectorDiv:", selectorDiv);

    // Si alguno de los elementos principales no existe, salimos sin errores
    if (!radioTodos || !radioSeleccion || !selectorDiv) {
        console.warn("⚠️ Elementos de notificación no encontrados en esta página. Script omitido.");
        return;
    }

    // Obtener checkboxes dentro del selectorDiv (si hay)
    let checkboxes = [];
    const updateCheckboxes = () => {
        checkboxes = Array.from(selectorDiv.querySelectorAll('input[type="checkbox"]'));
    };
    updateCheckboxes(); // inicial

    function actualizarVisibilidad() {
        if (radioSeleccion.checked) {
            selectorDiv.style.display = 'block';
        } else {
            selectorDiv.style.display = 'none';
            // Desmarcar checkboxes solo si existen
            if (checkboxes.length) {
                checkboxes.forEach(cb => cb.checked = false);
            }
        }
    }

    function actualizarEstadoCheckboxes() {
        if (radioTodos.checked) {
            if (checkboxes.length) {
                checkboxes.forEach(cb => {
                    cb.disabled = true;
                    cb.checked = false;
                });
            }
        } else {
            if (checkboxes.length) {
                checkboxes.forEach(cb => cb.disabled = false);
            }
        }
    }

    function actualizarTodo() {
        actualizarVisibilidad();
        actualizarEstadoCheckboxes();
    }

    radioTodos.addEventListener('change', actualizarTodo);
    radioSeleccion.addEventListener('change', actualizarTodo);

    // Si el selectorDiv puede cambiar dinámicamente (por AJAX), podríamos observar cambios, pero no es el caso
    actualizarTodo();
});