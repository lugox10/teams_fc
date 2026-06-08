function generarInvitacion(encuentroId, element) {
    console.log("🔍 Generando invitación para partido ID:", encuentroId);

    if (!element) return;

    element.disabled = true;
    const originalText = element.innerHTML;
    element.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span> Generando...';

    fetch('/convocatoria/admin/generar-invitacion-json/' + encuentroId, {
        headers: { 'X-Requested-With': 'XMLHttpRequest' }
    })
        .then(response => {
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
                return;
            }

            const mensajeInvitacion = `
⚽ *CONVOCATORIA TEAMS FC* ⚽

🎯 Has sido invitado a participar en un encuentro.

👇 *Confirma tu asistencia aquí:*

${data.enlace}

✅ Al ingresar podrás reservar tu cupo.

⏳ La invitación estará disponible mientras existan plazas para el encuentro.

💬 Si no puedes asistir, avísalo con anticipación.

🏆 ¡Nos vemos en la cancha!
            `.trim();

            const textarea = document.getElementById('mensajeInvitacion');
            if (textarea) {
                textarea.value = mensajeInvitacion;
            }

            const modalEl = document.getElementById('modalInvitacion');
            if (modalEl) {
                bootstrap.Modal.getOrCreateInstance(modalEl).show();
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

function copiarEnlaceInvitacion(event) {
    const textarea = document.getElementById('mensajeInvitacion');
    if (!textarea || !textarea.value) {
        mostrarAlerta('No hay mensaje para copiar.', 'warning');
        return;
    }

    const texto = textarea.value;

    if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(texto)
            .then(() => {
                mostrarAlerta('✅ Invitación copiada al portapapeles', 'success');

                if (event && event.currentTarget) {
                    const btn = event.currentTarget;
                    const original = btn.innerHTML;
                    btn.innerHTML = '<i class="bi bi-check-lg"></i> Copiado';
                    setTimeout(() => { btn.innerHTML = original; }, 1500);
                }
            })
            .catch(() => copiarFallback(textarea));
    } else {
        copiarFallback(textarea);
    }
}

function copiarFallback(textarea) {
    textarea.select();
    textarea.setSelectionRange(0, textarea.value.length);
    try {
        document.execCommand('copy');
        mostrarAlerta('✅ Invitación copiada al portapapeles', 'success');
    } catch {
        mostrarAlerta('⚠️ Copia manual: selecciona el texto y usa Ctrl+C', 'warning');
    }
}

function compartirPorWhatsApp() {
    const textarea = document.getElementById('mensajeInvitacion');
    if (!textarea || !textarea.value) {
        mostrarAlerta('No hay mensaje para compartir.', 'warning');
        return;
    }

    const url = `https://wa.me/?text=${encodeURIComponent(textarea.value)}`;
    window.open(url, '_blank');
}

function mostrarAlerta(mensaje, tipo) {
    const msgEl = document.getElementById('alertMessage');
    const typeEl = document.getElementById('alertType');
    const showEl = document.getElementById('showToast');

    if (msgEl && typeEl && showEl) {
        msgEl.value = mensaje;
        typeEl.value = tipo;
        showEl.value = 'true';

        if (typeof mostrarToast === 'function') {
            mostrarToast();
        } else {
            dispararToastManual();
        }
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

window.generarInvitacion = generarInvitacion;
window.copiarEnlaceInvitacion = copiarEnlaceInvitacion;
window.compartirPorWhatsApp = compartirPorWhatsApp;