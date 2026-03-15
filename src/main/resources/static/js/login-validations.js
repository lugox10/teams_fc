// login-validations.js - Validaciones para formulario de login
// Versión modificada para permitir email o username.

document.addEventListener('DOMContentLoaded', function() {
    console.log('login-validations.js cargado');

    // 1. Toggle para mostrar/ocultar contraseña
    setupPasswordToggle('togglePassword', 'password');

    // 2. Validación del formulario de login
    const loginForm = document.getElementById('loginForm');

    if (loginForm) {
        console.log('Formulario de login encontrado');

        // Validación en tiempo real
        const inputs = loginForm.querySelectorAll('input[required]');
        inputs.forEach(input => {
            input.addEventListener('input', function() {
                validateLoginField(this);
            });

            input.addEventListener('blur', function() {
                validateLoginField(this);
            });
        });

        // Validación al enviar
        loginForm.addEventListener('submit', function(event) {
            console.log('Formulario enviándose...');

            // Limpiar validaciones previas
            this.classList.remove('was-validated');

            let isValid = true;
            inputs.forEach(input => {
                if (!validateLoginField(input)) {
                    isValid = false;
                }
            });

            // Si no es válido, prevenir envío
            if (!isValid) {
                console.log('Formulario inválido, previniendo envío');
                event.preventDefault();
                event.stopPropagation();
                this.classList.add('was-validated');

                // Mostrar primer campo inválido
                const firstInvalid = this.querySelector('.is-invalid');
                if (firstInvalid) {
                    firstInvalid.focus();
                }
            } else {
                console.log('Formulario válido, permitiendo envío');
                // Mostrar loading en el botón
                const submitBtn = this.querySelector('button[type="submit"]');
                if (submitBtn) {
                    submitBtn.disabled = true;
                    submitBtn.innerHTML = '<i class="bi bi-hourglass-split me-2"></i> Iniciando...';
                }
            }
        });
    }

    // 3. Validación para formulario de recuperación (modal)
    const recoverForm = document.getElementById('recoverForm');
    const recoverEmail = document.getElementById('recoverEmail');

    if (recoverForm && recoverEmail) {
        // Validación en tiempo real del email
        recoverEmail.addEventListener('input', function() {
            validateEmailField(this);
        });

        recoverEmail.addEventListener('blur', function() {
            validateEmailField(this);
        });

        // Validación al enviar
        recoverForm.addEventListener('submit', function(e) {
            if (!recoverEmail.checkValidity()) {
                e.preventDefault();
                e.stopPropagation();
                recoverEmail.classList.add('is-invalid');
            } else {
                // Mostrar loading en el botón
                const submitBtn = this.querySelector('button[type="submit"]');
                if (submitBtn) {
                    submitBtn.disabled = true;
                    submitBtn.innerHTML = '<i class="bi bi-hourglass-split me-1"></i> Enviando...';
                }
            }
        });

        // Limpiar validación cuando se abre el modal
        const recoverModal = document.getElementById('recoverModal');
        if (recoverModal) {
            recoverModal.addEventListener('show.bs.modal', function() {
                recoverForm.classList.remove('was-validated');
                recoverEmail.classList.remove('is-invalid', 'is-valid');
                recoverEmail.value = '';

                // Restaurar botón si está deshabilitado
                const submitBtn = recoverForm.querySelector('button[type="submit"]');
                if (submitBtn) {
                    submitBtn.disabled = false;
                    submitBtn.innerHTML = '<i class="bi bi-send me-1"></i> Enviar Enlace';
                }
            });
        }
    }
});

// Función para configurar toggle de contraseña (sin cambios)
function setupPasswordToggle(toggleId, passwordId) {
    const toggleBtn = document.getElementById(toggleId);
    const passwordInput = document.getElementById(passwordId);

    if (toggleBtn && passwordInput) {
        updateToggleIcon(toggleBtn, passwordInput.type === 'password');

        toggleBtn.addEventListener('click', function() {
            const currentType = passwordInput.type;
            const newType = currentType === 'password' ? 'text' : 'password';
            passwordInput.type = newType;
            updateToggleIcon(this, newType === 'password');
        });
    }
}

function updateToggleIcon(toggleBtn, isHidden) {
    const icon = toggleBtn.querySelector('i');
    if (icon) {
        if (isHidden) {
            icon.classList.remove('bi-eye');
            icon.classList.add('bi-eye-slash');
            toggleBtn.setAttribute('title', 'Mostrar contraseña');
        } else {
            icon.classList.remove('bi-eye-slash');
            icon.classList.add('bi-eye');
            toggleBtn.setAttribute('title', 'Ocultar contraseña');
        }
    }
}

// Función para validar campos de LOGIN (usuario y contraseña) - MODIFICADA
function validateLoginField(field) {
    let isValid = true;
    let errorMessage = '';

    // Limpiar clases anteriores
    field.classList.remove('is-valid', 'is-invalid');

    // Campo vacío
    if (field.value.trim() === '') {
        isValid = false;
        errorMessage = 'Este campo es requerido';
    }
    // Validación de contraseña (sin cambios)
    else if (field.type === 'password') {
        if (field.value.length < 4) {
            isValid = false;
            errorMessage = 'La contraseña debe tener al menos 4 caracteres';
        } else if (field.value.length > 20) {
            isValid = false;
            errorMessage = 'La contraseña no puede tener más de 20 caracteres';
        }
    }
    // Validación de usuario/email (AHORA SOLO LONGITUD)
    else if (field.name === 'username' || field.placeholder?.toLowerCase().includes('usuario')) {
        const value = field.value.trim();
        if (value.length < 3) {
            isValid = false;
            errorMessage = 'Debe tener al menos 3 caracteres';
        } else if (value.length > 50) {
            isValid = false;
            errorMessage = 'No puede tener más de 50 caracteres';
        }
        // No validamos caracteres específicos; el backend se encarga de la unicidad.
    }

    // Si hay un pattern en el HTML, validarlo también (por si acaso)
    if (isValid && field.pattern) {
        const regex = new RegExp(field.pattern);
        if (!regex.test(field.value)) {
            isValid = false;
            errorMessage = field.title || 'Formato inválido';
        }
    }

    // Aplicar clases y mensajes
    if (isValid) {
        field.classList.add('is-valid');
        hideErrorMessage(field);
    } else {
        field.classList.add('is-invalid');
        showCustomErrorMessage(field, errorMessage);
    }

    return isValid;
}

// Funciones de email (sin cambios)
function validateEmailField(field) {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    const value = field.value.trim();

    field.classList.remove('is-valid', 'is-invalid');

    if (value === '') {
        field.classList.add('is-invalid');
        showCustomErrorMessage(field, 'El email es requerido');
        return false;
    } else if (!emailRegex.test(value)) {
        field.classList.add('is-invalid');
        showCustomErrorMessage(field, 'Por favor ingresa un email válido');
        return false;
    } else {
        field.classList.add('is-valid');
        hideErrorMessage(field);
        return true;
    }
}

// Funciones de mensajes de error (sin cambios)
function showCustomErrorMessage(field, message) {
    const errorId = field.id + 'Error';
    const errorElement = document.getElementById(errorId);

    if (errorElement) {
        errorElement.textContent = message;
        errorElement.style.display = 'block';
    }
}

function hideErrorMessage(field) {
    const errorId = field.id + 'Error';
    const errorElement = document.getElementById(errorId);

    if (errorElement) {
        errorElement.style.display = 'none';
    }
}