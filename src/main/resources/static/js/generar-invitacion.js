function generarInvitacion(encuentroId, element) {
    if (!element) return;

    element.disabled = true;
    const originalText = element.innerHTML;
    element.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span> Generando...';

    fetch('/convocatoria/admin/generar-invitacion-json/' + encuentroId, {
        headers: { 'X-Requested-With': 'XMLHttpRequest' }
    })
    .then(response => {
        // Captura 403 explícitamente
        if (response.status === 403) {
            throw new Error('No tienes permisos para esta acción');
        }
        if (!response.ok) {
            throw new Error('Error del servidor: ' + response.status);
        }
        return response.json();
    })
    .then(data => {
        if (data.error) {
            mostrarAlerta(data.error, 'danger');
        } else {
            mostrarEnlaceInvitacion(data.enlace);
        }
    })
    .catch(error => {
        console.error('Error:', error);
        mostrarAlerta('Error: ' + error.message, 'danger');
    })
    .finally(() => {
        element.disabled = false;
        element.innerHTML = originalText;
    });
}

function mostrarEnlaceInvitacion(enlace) {
    const input = document.getElementById('enlaceInvitacionInput');
    if (input) input.value = enlace;

    const modalEl = document.getElementById('modalInvitacion');
    if (modalEl) {
        bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }
}

// CORREGIDO: nombre unificado + Clipboard API moderna con fallback
function copiarEnlaceInvitacion() {
    const input = document.getElementById('enlaceInvitacionInput');
    if (!input || !input.value) return;

    // Clipboard API moderna (soportada en todos los navegadores actuales)
    if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(input.value)
            .then(() => mostrarAlerta('✅ Enlace copiado al portapapeles', 'success'))
            .catch(() => copiarFallback(input));
    } else {
        copiarFallback(input);
    }
}

// Fallback para HTTP o navegadores antiguos
function copiarFallback(input) {
    input.select();
    input.setSelectionRange(0, 99999);
    try {
        document.execCommand('copy');
        mostrarAlerta('✅ Enlace copiado', 'success');
    } catch {
        mostrarAlerta('⚠️ Copia manual: ' + input.value, 'warning');
    }
}

function mostrarAlerta(mensaje, tipo) {
    // Intenta usar el sistema de toasts del proyecto
    const msgEl   = document.getElementById('alertMessage');
    const typeEl  = document.getElementById('alertType');
    const showEl  = document.getElementById('showToast');

    if (msgEl && typeEl && showEl) {
        msgEl.value  = mensaje;
        typeEl.value = tipo;
        showEl.value = 'true';
        // Dispara el toast si el archivo toasts.js está cargado
        if (typeof mostrarToast === 'function') mostrarToast();
        else dispararToastManual();
    } else {
        alert(mensaje);
    }
}

function dispararToastManual() {
    const toast = document.querySelector('.toast');
    if (toast) {
        bootstrap.Toast.getOrCreateInstance(toast).show();
    }
}

window.generarInvitacion      = generarInvitacion;
window.copiarEnlaceInvitacion = copiarEnlaceInvitacion;