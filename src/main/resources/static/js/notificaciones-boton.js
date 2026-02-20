// notificaciones-boton.js
document.addEventListener('DOMContentLoaded', function() {
    const btnMostrar = document.getElementById('btnMostrarJugadores');
    const selectorDiv = document.getElementById('selectorJugadores');
    const checkboxes = document.querySelectorAll('#selectorJugadores input[type="checkbox"]:not(#seleccionarTodos)');
    const selectAllCheckbox = document.getElementById('seleccionarTodos');

    if (!btnMostrar || !selectorDiv) {
        console.error('No se encontraron los elementos necesarios');
        return;
    }

    // Mostrar/ocultar la lista al hacer clic en el botón
    btnMostrar.addEventListener('click', function() {
        if (selectorDiv.style.display === 'none') {
            selectorDiv.style.display = 'block';
            btnMostrar.textContent = 'Ocultar jugadores';
        } else {
            selectorDiv.style.display = 'none';
            btnMostrar.textContent = 'Seleccionar jugadores';
        }
    });

    // Seleccionar/deseleccionar todos
    if (selectAllCheckbox) {
        selectAllCheckbox.addEventListener('change', function() {
            checkboxes.forEach(cb => {
                cb.checked = selectAllCheckbox.checked;
            });
        });

        // Si se desmarca algún checkbox individual, desmarcar "Seleccionar todos"
        checkboxes.forEach(cb => {
            cb.addEventListener('change', function() {
                if (!this.checked) {
                    selectAllCheckbox.checked = false;
                } else {
                    // Verificar si todos están marcados
                    const allChecked = Array.from(checkboxes).every(c => c.checked);
                    selectAllCheckbox.checked = allChecked;
                }
            });
        });
    }
});