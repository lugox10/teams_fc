// participacion-modal.js - VERSIÓN CORREGIDA
document.addEventListener('DOMContentLoaded', function () {
    const modalEl = document.getElementById('confirmarModal');
    const posicionSelect = document.getElementById('posicionSelect');
    const form = document.getElementById('confirmarForm');
    const posicionError = document.getElementById('posicionError');
    const formMessage = document.getElementById('formMessage');

    // ============================================
    // 1. FUNCIÓN para cargar posiciones via AJAX
    // ============================================
    async function cargarPosicionesDisponibles() {
        try {
            // Mostrar loading
            if (posicionSelect) {
                posicionSelect.innerHTML = '<option value="" disabled selected>Cargando posiciones...</option>';
                posicionSelect.disabled = true;
            }

            // Hacer petición
            const response = await fetch('/api/user/participacion/posicionesDisponibles');

            if (!response.ok) {
                throw new Error('Error al cargar posiciones');
            }

            const posiciones = await response.json();

            // Limpiar y actualizar select
            if (posicionSelect) {
                posicionSelect.innerHTML = '<option value="" disabled selected>-- Elegí tu posición --</option>';

                posiciones.forEach(pos => {
                    const option = document.createElement('option');
                    option.value = pos.posicion;

                    // Mostrar disponibilidad
                    let texto = pos.posicion;
                    if (pos.disponibles !== undefined) {
                        texto += ` (${pos.disponibles} disponibles)`;
                    }

                    // Si no hay disponibles, deshabilitar
                    if (pos.disponibles <= 0) {
                        option.disabled = true;
                        texto += ' — AGOTADO';
                    }

                    option.textContent = texto;
                    posicionSelect.appendChild(option);
                });

                posicionSelect.disabled = false;
            }

        } catch (error) {
            console.error('Error cargando posiciones:', error);

            // Restaurar opciones por defecto de Thymeleaf
            if (posicionSelect && window.posicionesThymeleaf) {
                posicionSelect.innerHTML = '<option value="" disabled selected>-- Elegí tu posición --</option>';

                window.posicionesThymeleaf.forEach(pos => {
                    const option = document.createElement('option');
                    option.value = pos.posicion;
                    option.textContent = pos.posicion;
                    posicionSelect.appendChild(option);
                });
            }

            // Mostrar mensaje de error (no crítico)
            if (formMessage) {
                formMessage.innerHTML = `
                    <div class="alert alert-warning alert-dismissible fade show" role="alert">
                        <i class="bi bi-exclamation-triangle me-2"></i>
                        Usando posiciones pre-cargadas
                        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                    </div>
                `;
            }
        }
    }

    // ============================================
    // 2. VALIDACIÓN del formulario (sin prevenir envío)
    // ============================================
    function validarFormulario() {
        const posicionValida = posicionSelect && posicionSelect.value !== "";

        // Remover clases de error previas
        if (posicionSelect) {
            posicionSelect.classList.remove('is-invalid');
        }
        if (posicionError) {
            posicionError.style.display = 'none';
        }

        if (!posicionValida) {
            if (posicionSelect) {
                posicionSelect.classList.add('is-invalid');
                posicionSelect.focus();
            }
            if (posicionError) {
                posicionError.style.display = 'block';
            }
            return false;
        }

        return true;
    }

    // ============================================
    // 3. MANEJADORES de EVENTOS
    // ============================================

    // Cuando se ABRE el modal, cargar posiciones actualizadas
    if (modalEl) {
        modalEl.addEventListener('show.bs.modal', function () {
            cargarPosicionesDisponibles();

            // Limpiar mensajes anteriores
            if (formMessage) {
                formMessage.innerHTML = '';
            }
        });

        // Cuando se CIERRA el modal, resetear
        modalEl.addEventListener('hidden.bs.modal', function () {
            if (form) {
                form.reset();
            }
            if (posicionSelect) {
                posicionSelect.classList.remove('is-invalid');
            }
            if (posicionError) {
                posicionError.style.display = 'none';
            }
            if (formMessage) {
                formMessage.innerHTML = '';
            }
        });
    }

    // Validar cuando cambia la selección (feedback visual)
    if (posicionSelect) {
        posicionSelect.addEventListener('change', function() {
            this.classList.remove('is-invalid');
            if (posicionError) {
                posicionError.style.display = 'none';
            }
        });
    }

    // Validar al enviar el formulario (SIN preventDefault)
    if (form) {
        form.addEventListener('submit', function (event) {
            // Solo prevenir si la validación falla
            if (!validarFormulario()) {
                event.preventDefault();
                event.stopPropagation();
                return false;
            }
            // Si la validación es exitosa, NO hacemos nada
            // El formulario se envía normalmente y el controlador maneja la redirección
        });
    }

    // ============================================
    // 4. GUARDAR posiciones de Thymeleaf para fallback
    // ============================================
    if (posicionSelect && posicionSelect.options.length > 1) {
        window.posicionesThymeleaf = [];
        for (let i = 1; i < posicionSelect.options.length; i++) {
            const option = posicionSelect.options[i];
            window.posicionesThymeleaf.push({
                posicion: option.value,
                text: option.textContent
            });
        }
    }
});