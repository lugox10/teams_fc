/**
 * player-market.js
 * Controla la interactividad del formulario de postulación al mercado
 * SIN interferir con el estado checked original
 */

document.addEventListener('DOMContentLoaded', function() {
    // Obtener referencias
    const acceptsInvitations = document.getElementById('invitationsSwitch');
    const weekendsCheck = document.getElementById('weekends');
    const weekdaysCheck = document.getElementById('weekdays');
    const activeCheck = document.getElementById('activeSwitch');
    const visibleCheck = document.getElementById('visibleSwitch');

    // Guardar el estado original de los checkboxes (lo que Thymeleaf puso)
    // No necesitamos hacer nada porque el atributo checked ya está en el HTML.

    // ========== 1. Mostrar/ocultar horarios según días ==========
    const weekendHoursDiv = document.getElementById('weekendHours');
    const weekdaysHoursDiv = document.getElementById('weekdaysHours');

    function toggleWeekendHours() {
        if (weekendHoursDiv) {
            weekendHoursDiv.style.display = weekendsCheck.checked ? 'block' : 'none';
        }
    }

    function toggleWeekdaysHours() {
        if (weekdaysHoursDiv) {
            weekdaysHoursDiv.style.display = weekdaysCheck.checked ? 'block' : 'none';
        }
    }

    if (weekendsCheck) {
        weekendsCheck.addEventListener('change', toggleWeekendHours);
        toggleWeekendHours(); // aplicar estado inicial
    }

    if (weekdaysCheck) {
        weekdaysCheck.addEventListener('change', toggleWeekdaysHours);
        toggleWeekdaysHours();
    }

    // ========== 2. Mostrar/ocultar ayuda de invitaciones ==========
    const invitationsHelp = document.getElementById('invitationsHelp');
    function toggleInvitationsHelp() {
        if (invitationsHelp) {
            invitationsHelp.style.display = acceptsInvitations.checked ? 'block' : 'none';
        }
    }
    if (acceptsInvitations) {
        acceptsInvitations.addEventListener('change', toggleInvitationsHelp);
        toggleInvitationsHelp();
    }

    // ========== 3. Validación al enviar ==========
    const form = document.querySelector('form[action*="/player-market/profile"]');
    if (form && acceptsInvitations) {
        form.addEventListener('submit', function(e) {
            if (!acceptsInvitations.checked) {
                e.preventDefault();
                alert('Debes aceptar recibir invitaciones para poder postularte al mercado.');
                const errorDiv = document.getElementById('invitationsError');
                if (errorDiv) errorDiv.style.display = 'block';
            }
        });
    }

    // ========== 4. Relación "Activo" con "Visible" ==========
    if (activeCheck && visibleCheck) {
        function updateVisibleDisabled() {
            if (!activeCheck.checked) {
                visibleCheck.checked = false;
                visibleCheck.disabled = true;
            } else {
                visibleCheck.disabled = false;
                // NO cambiamos el checked de visible aquí, respetamos el original
            }
        }
        activeCheck.addEventListener('change', updateVisibleDisabled);
        updateVisibleDisabled();
    }

    // ========== 5. Inicializar tooltips solo si Bootstrap está disponible ==========
    if (typeof bootstrap !== 'undefined' && bootstrap.Tooltip) {
        const tooltipTriggerList = [].slice.call(document.querySelectorAll('[data-bs-toggle="tooltip"]'));
        tooltipTriggerList.forEach(el => new bootstrap.Tooltip(el));
    } else {
        console.warn('Bootstrap no cargado, tooltips no inicializados');
    }
});

// ========== 6. Contador de caracteres para la descripción ==========
const descTextarea = document.querySelector('textarea[name="description"]');
const charCountSpan = document.getElementById('descCharCount');
if (descTextarea && charCountSpan) {
    const updateCount = () => {
        const length = descTextarea.value.length;
        charCountSpan.innerText = length;
        // Opcional: cambiar color si se acerca al límite
        if (length >= 140) {
            charCountSpan.style.color = '#ffc107';
        } else if (length >= 150) {
            charCountSpan.style.color = '#dc3545';
        } else {
            charCountSpan.style.color = '';
        }
    };
    descTextarea.addEventListener('input', updateCount);
    updateCount();
}