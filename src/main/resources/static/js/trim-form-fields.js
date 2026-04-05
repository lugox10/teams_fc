/**
 * Limpia espacios al inicio y final de todos los campos de texto
 * antes de enviar cualquier formulario.
 */
(function() {
    function trimFormFields(form) {
        const inputs = form.querySelectorAll('input[type="text"], input[type="email"], input[type="tel"], input[type="password"], textarea');
        inputs.forEach(input => {
            if (input.value && typeof input.value === 'string') {
                input.value = input.value.trim();
            }
        });
    }

    // Aplica a todos los formularios existentes y futuros (si hay formularios dinámicos)
    function initTrimOnForms() {
        const forms = document.querySelectorAll('form');
        forms.forEach(form => {
            // Evita duplicar el event listener
            if (!form.hasAttribute('data-trim-listener')) {
                form.addEventListener('submit', function() {
                    trimFormFields(this);
                });
                form.setAttribute('data-trim-listener', 'true');
            }
        });
    }

    // Escucha cambios en el DOM para nuevos formularios (por si se cargan dinámicamente)
    const observer = new MutationObserver(function(mutations) {
        mutations.forEach(function(mutation) {
            if (mutation.addedNodes.length) {
                initTrimOnForms();
            }
        });
    });

    observer.observe(document.body, { childList: true, subtree: true });

    // Inicializa al cargar la página
    document.addEventListener('DOMContentLoaded', initTrimOnForms);
})();