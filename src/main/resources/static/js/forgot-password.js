// forgot-password.js - Manejo optimizado del modal de recuperación

document.addEventListener('DOMContentLoaded', function() {
    console.log('forgot-password.js cargado - versión optimizada');

    // Elementos del modal
    const recoverForm = document.getElementById('recoverForm');
    const recoverEmailInput = document.getElementById('recoverEmail');
    const sendRecoveryBtn = document.getElementById('sendRecoveryBtn');
    const recoverModal = document.getElementById('recoverModal');
    const recoverMessage = document.getElementById('recoverMessage');

    // Verificar que todos los elementos existen
    if (!recoverForm || !recoverEmailInput || !sendRecoveryBtn || !recoverModal) {
        console.warn('Algunos elementos del modal no se encontraron');
        return;
    }

    console.log('✅ Todos los elementos del modal encontrados');

    // ===== 1. VALIDACIÓN EN TIEMPO REAL DEL EMAIL =====
    recoverEmailInput.addEventListener('input', function() {
        validateRecoverEmail(this);
    });

    recoverEmailInput.addEventListener('blur', function() {
        validateRecoverEmail(this);
    });

    // ===== 2. MANEJAR ENVÍO DEL FORMULARIO =====
    recoverForm.addEventListener('submit', function(event) {
        console.log('Formulario de recuperación enviándose...');

        // Validar email antes de enviar
        const isValid = validateRecoverEmail(recoverEmailInput);

        if (!isValid) {
            event.preventDefault();
            event.stopPropagation();
            recoverForm.classList.add('was-validated');
            showMessage('❌ Por favor corrige los errores antes de enviar', 'danger');
            return;
        }

        // Deshabilitar botón y mostrar estado de carga
        sendRecoveryBtn.disabled = true;
        sendRecoveryBtn.innerHTML = '<i class="bi bi-hourglass-split me-1"></i> Enviando...';

        // Mostrar mensaje de procesamiento
        showMessage('⏳ Procesando tu solicitud...', 'info');

        // El formulario se enviará de forma tradicional
        console.log('✅ Formulario válido, enviando...');
    });

    // ===== 3. PERMITIR ENTER EN EL CAMPO DE EMAIL =====
    recoverEmailInput.addEventListener('keypress', function(e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            sendRecoveryBtn.click();
        }
    });

    // ===== 4. LIMPIAR VALIDACIÓN AL ABRIR MODAL =====
    recoverModal.addEventListener('show.bs.modal', function() {
        console.log('Modal de recuperación abierto');

        // Limpiar validaciones previas
        recoverForm.classList.remove('was-validated');
        recoverEmailInput.classList.remove('is-invalid', 'is-valid');
        recoverEmailInput.value = '';

        // Ocultar mensajes
        hideMessage();

        // Restaurar botón
        sendRecoveryBtn.disabled = false;
        sendRecoveryBtn.innerHTML = '<i class="bi bi-send me-1"></i> Enviar Enlace';
    });

    // ===== 5. RESTAURAR BOTÓN SI SE CANCELA EL ENVÍO =====
    recoverModal.addEventListener('hide.bs.modal', function() {
        // Si el botón está deshabilitado (enviando), restaurarlo
        if (sendRecoveryBtn.disabled) {
            setTimeout(() => {
                sendRecoveryBtn.disabled = false;
                sendRecoveryBtn.innerHTML = '<i class="bi bi-send me-1"></i> Enviar Enlace';
            }, 1000);
        }
    });

    // ===== FUNCIÓN PARA VALIDAR EMAIL =====
    function validateRecoverEmail(field) {
        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
        const value = field.value.trim();
        const errorElement = document.getElementById('recoverEmailError');

        // Limpiar clases
        field.classList.remove('is-valid', 'is-invalid');

        if (errorElement) {
            errorElement.style.display = 'none';
        }

        // Validaciones
        if (value === '') {
            field.classList.add('is-invalid');
            if (errorElement) {
                errorElement.textContent = 'El email es requerido';
                errorElement.style.display = 'block';
            }
            return false;
        } else if (!emailRegex.test(value)) {
            field.classList.add('is-invalid');
            if (errorElement) {
                errorElement.textContent = 'Por favor ingresa un email válido';
                errorElement.style.display = 'block';
            }
            return false;
        } else {
            field.classList.add('is-valid');
            return true;
        }
    }

    // ===== FUNCIÓN PARA MOSTRAR MENSAJES =====
    function showMessage(text, type) {
        if (!recoverMessage) return;

        recoverMessage.className = `alert alert-${type} alert-dismissible fade show`;
        recoverMessage.innerHTML = `
            ${text}
            <button type="button" class="btn-close" onclick="hideMessage()"></button>
        `;
        recoverMessage.classList.remove('d-none');
    }

    // ===== FUNCIÓN PARA OCULTAR MENSAJES =====
    window.hideMessage = function() {
        if (recoverMessage) {
            recoverMessage.classList.add('d-none');
            recoverMessage.innerHTML = '';
        }
    };
});

// Función global para validar email (usada desde otros archivos)
function validateEmailField(field) {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    const value = field.value.trim();

    field.classList.remove('is-valid', 'is-invalid');

    if (value === '') {
        field.classList.add('is-invalid');
        return false;
    } else if (!emailRegex.test(value)) {
        field.classList.add('is-invalid');
        return false;
    } else {
        field.classList.add('is-valid');
        return true;
    }
}
