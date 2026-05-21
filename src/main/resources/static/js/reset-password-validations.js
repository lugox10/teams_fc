// reset-password-validations.js
document.addEventListener('DOMContentLoaded', function() {
    const resetForm = document.getElementById('resetPasswordForm');
    if (!resetForm) {
        console.log("reset-password-validations.js: formulario no encontrado en esta página.");
        return;
    }
    // Aquí va el resto de tu código original
    // (validaciones de contraseña, etc.)
    console.log("reset-password-validations.js cargado correctamente");
});
document.addEventListener('DOMContentLoaded', function() {
    console.log('reset-password-validations.js cargado');

    // Toggle para nueva contraseña
    setupPasswordToggle('toggleNewPassword', 'newPassword');

    // Toggle para confirmar contraseña
    setupPasswordToggle('toggleConfirmPassword', 'confirmPassword');

    // Validación del formulario
    const resetForm = document.getElementById('resetPasswordForm');

    if (resetForm) {
        console.log('Formulario de reset encontrado');

        // Validación en tiempo real
        const inputs = resetForm.querySelectorAll('input[required]');
        inputs.forEach(input => {
            input.addEventListener('input', function() {
                validateResetField(this);
            });

            input.addEventListener('blur', function() {
                validateResetField(this);
            });
        });

        // Validación especial para confirmar contraseña
        const confirmPassword = document.getElementById('confirmPassword');
        const newPassword = document.getElementById('newPassword');

        if (confirmPassword && newPassword) {
            confirmPassword.addEventListener('input', function() {
                validatePasswordMatch(newPassword, confirmPassword);
            });

            newPassword.addEventListener('input', function() {
                validatePasswordMatch(newPassword, confirmPassword);
            });
        }

        // Validación al enviar
        resetForm.addEventListener('submit', function(event) {
            console.log('Formulario de reset enviándose...');

            // Limpiar validaciones previas
            this.classList.remove('was-validated');

            let isValid = true;

            // Validar todos los campos
            inputs.forEach(input => {
                if (!validateResetField(input)) {
                    isValid = false;
                }
            });

            // Validar que las contraseñas coincidan
            if (newPassword && confirmPassword) {
                if (!validatePasswordMatch(newPassword, confirmPassword)) {
                    isValid = false;
                }
            }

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
                    submitBtn.innerHTML = '<i class="bi bi-hourglass-split me-2"></i> Cambiando...';
                }
            }
        });
    }
});

// Función para configurar toggle de contraseña
function setupPasswordToggle(toggleId, passwordId) {
    const toggleBtn = document.getElementById(toggleId);
    const passwordInput = document.getElementById(passwordId);

    if (toggleBtn && passwordInput) {
        // Configurar icono inicial
        updateToggleIcon(toggleBtn, passwordInput.type === 'password');

        toggleBtn.addEventListener('click', function() {
            const currentType = passwordInput.type;
            const newType = currentType === 'password' ? 'text' : 'password';
            passwordInput.type = newType;

            // Actualizar icono
            updateToggleIcon(this, newType === 'password');
        });
    }
}

// Actualizar icono del toggle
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

// Validar campo de reset
function validateResetField(field) {
    let isValid = true;
    let errorMessage = '';

    field.classList.remove('is-valid', 'is-invalid');

    if (field.value.trim() === '') {
        isValid = false;
        errorMessage = 'Este campo es requerido';
    } else if (field.type === 'password') {
        if (field.value.length < 4) {
            isValid = false;
            errorMessage = 'La contraseña debe tener al menos 4 caracteres';
        } else if (field.value.length > 20) {
            isValid = false;
            errorMessage = 'La contraseña no puede tener más de 20 caracteres';
        }
    }

    if (isValid) {
        field.classList.add('is-valid');
    } else {
        field.classList.add('is-invalid');
        showFieldError(field, errorMessage);
    }

    return isValid;
}

// Validar que las contraseñas coincidan
function validatePasswordMatch(passwordField, confirmField) {
    const password = passwordField.value;
    const confirm = confirmField.value;

    confirmField.classList.remove('is-valid', 'is-invalid');

    if (password === '' || confirm === '') {
        return true; // Otra validación se encargará del error
    }

    if (password !== confirm) {
        confirmField.classList.add('is-invalid');
        showFieldError(confirmField, 'Las contraseñas no coinciden');
        return false;
    } else {
        confirmField.classList.add('is-valid');
        hideFieldError(confirmField);
        return true;
    }
}

// Mostrar error debajo del campo
function showFieldError(field, message) {
    const errorElement = field.nextElementSibling;
    if (errorElement && errorElement.classList.contains('invalid-feedback')) {
        errorElement.textContent = message;
        errorElement.style.display = 'block';
    }
}

// Ocultar error
function hideFieldError(field) {
    const errorElement = field.nextElementSibling;
    if (errorElement && errorElement.classList.contains('invalid-feedback')) {
        errorElement.style.display = 'none';
    }
}