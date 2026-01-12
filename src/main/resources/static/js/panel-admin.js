// panel-admin.js - VERSIÓN CORREGIDA
document.addEventListener('DOMContentLoaded', function() {
    console.log("🚀 panel-admin.js cargado");

    // Obtener el contexto de la aplicación (context path)
    function getContextPath() {
        const path = window.location.pathname;
        const contextEnd = path.indexOf('/', 1);
        if (contextEnd > 0) {
            return path.substring(0, contextEnd);
        }
        return '';
    }
    const contextPath = getContextPath();

    /* ==================================================
       VARIABLES GLOBALES DEL MODAL
    ================================================== */
    let paymentModal = null;
    let modalImage = null;
    let modalUsername = null;
    let modalDate = null;
    let confirmForm = null;

    /* ==================================================
       1) Payment Modal: para ver comprobantes de pago
    ================================================== */
    (function setupPaymentModal() {
        console.log("🔍 Buscando modal...");
        paymentModal = document.getElementById("modalPaymentProof");

        if (!paymentModal) {
            console.error("❌ No se encontró el modal con id 'modalPaymentProof'");
            return;
        }

        console.log("✅ Modal encontrado");

        // Elementos del modal
        modalImage = document.getElementById("pp-image");
        modalUsername = document.getElementById("pp-username");
        modalDate = document.getElementById("pp-date");
        confirmForm = document.getElementById("confirmPaymentForm");

        // Verificar que todos los elementos existen
        if (!modalImage || !modalUsername || !modalDate || !confirmForm) {
            console.error("❌ Faltan elementos en el modal");
            return;
        }

        console.log("🔍 Buscando botones...");
        const botones = document.querySelectorAll(".btn-ver-comprobante");
        console.log(`✅ Encontrados ${botones.length} botones con clase 'btn-ver-comprobante'`);

        // Agregar event listeners a todos los botones de ver comprobante
        botones.forEach((btn, index) => {
            console.log(`🔗 Conectando botón ${index + 1}:`, btn);

            btn.addEventListener("click", function(e) {
                // Prevenir comportamiento por defecto
                e.preventDefault();
                e.stopPropagation();

                console.log("🟡 Botón clickeado:", this);

                // Obtener datos de los atributos
                const username = this.getAttribute("data-username");
                const imgPath = this.getAttribute("data-img");
                const date = this.getAttribute("data-date");
                const matchId = this.getAttribute("data-match-id");

                console.log("📊 Datos obtenidos del botón:", {
                    username,
                    imgPath,
                    date,
                    matchId
                });

                // Actualizar contenido del modal
                modalUsername.textContent = username || "--";
                modalDate.textContent = date || "--";

                // Actualizar imagen
                if (imgPath) {
                    // Construir la ruta completa
                    let fullImagePath = imgPath;

                    // Si la ruta no empieza con /, añadir /uploads/
                    if (!fullImagePath.startsWith('/') && !fullImagePath.startsWith('http')) {
                        fullImagePath = '/uploads/' + fullImagePath;
                    }

                    // Si tenemos contexto, añadirlo
                    if (contextPath && !fullImagePath.startsWith(contextPath)) {
                        fullImagePath = contextPath + fullImagePath;
                    }

                    console.log("🖼️ Cargando imagen desde:", fullImagePath);

                    // Mostrar imagen cargada
                    document.getElementById('image-loading')?.classList.add('d-none');
                    document.getElementById('image-loaded')?.classList.remove('d-none');
                    document.getElementById('no-image')?.classList.add('d-none');

                    // Configurar eventos de carga
                    modalImage.onload = function() {
                        console.log("✅ Imagen cargada exitosamente");
                    };

                    modalImage.onerror = function() {
                        console.error("❌ Error al cargar la imagen:", fullImagePath);
                        document.getElementById('image-loaded')?.classList.add('d-none');
                        document.getElementById('no-image')?.classList.remove('d-none');
                    };

                    modalImage.src = fullImagePath;
                    modalImage.alt = "Comprobante de pago de " + username;
                } else {
                    // No hay imagen
                    document.getElementById('image-loading')?.classList.add('d-none');
                    document.getElementById('image-loaded')?.classList.add('d-none');
                    document.getElementById('no-image')?.classList.remove('d-none');
                }

                // Actualizar formulario de confirmación
                const usernameInput = confirmForm.querySelector("input[name='username']");
                if (usernameInput) {
                    usernameInput.value = username || "";
                }

                // Actualizar acción del formulario con el matchId correcto
                confirmForm.action = `${contextPath}/web/payments/admin/${matchId}/player/confirmar`;

                // Mostrar el modal
                try {
                    const bsModal = new bootstrap.Modal(paymentModal, {
                        backdrop: true,
                        keyboard: true,
                        focus: true
                    });
                    bsModal.show();
                    console.log("✅ Modal abierto exitosamente");
                } catch (error) {
                    console.error("❌ Error al abrir modal:", error);
                }
            });
        });

        // Configurar el modal para limpiar la imagen al cerrar
        paymentModal.addEventListener('hidden.bs.modal', function() {
            console.log("🟡 Modal cerrado");

            // Limpiar imagen
            if (modalImage) {
                modalImage.src = "";
                modalImage.onload = null;
                modalImage.onerror = null;
            }

            // Limpiar formulario
            if (confirmForm) {
                const usernameInput = confirmForm.querySelector("input[name='username']");
                if (usernameInput) {
                    usernameInput.value = "";
                }
            }

            // Resetear estados
            document.getElementById('image-loading')?.classList.add('d-none');
            document.getElementById('image-loaded')?.classList.add('d-none');
            document.getElementById('no-image')?.classList.add('d-none');

            // Asegurar que el backdrop se elimine
            const backdrop = document.querySelector('.modal-backdrop');
            if (backdrop) {
                backdrop.remove();
            }

            // Restaurar el scroll del body
            document.body.classList.remove('modal-open');
            document.body.style.paddingRight = '';
        });

        // Manejar clic en botón de cerrar personalizado
        document.querySelectorAll('[data-bs-dismiss="modal"]').forEach(btn => {
            btn.addEventListener('click', function() {
                const modalInstance = bootstrap.Modal.getInstance(paymentModal);
                if (modalInstance) {
                    modalInstance.hide();
                }
            });
        });

        console.log("✅ Modal configurado correctamente");
    })();

    /* ==================================================
       2) Manejar envío del formulario de confirmación
    ================================================== */
    (function setupConfirmPaymentForm() {
        if (!confirmForm) {
            console.error("❌ No se encontró formulario con id 'confirmPaymentForm'");
            return;
        }

        console.log("✅ Formulario de confirmación encontrado");

        confirmForm.addEventListener("submit", function(e) {
            e.preventDefault();
            console.log("🟡 Formulario enviado");

            const formData = new FormData(this);
            const username = formData.get("username");
            const actionUrl = this.action;

            console.log("📤 Enviando confirmación a:", actionUrl);
            console.log("📤 con username:", username);

            if (!username) {
                console.error("❌ Error: No se pudo obtener el username");
                showToast("❌ Error: No se pudo obtener el username del jugador", 3000);
                return;
            }

            // Mostrar indicador de carga
            const confirmBtn = this.querySelector('button[type="submit"]');
            const originalText = confirmBtn.innerHTML;
            confirmBtn.disabled = true;
            confirmBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Confirmando...';

            // Enviar la confirmación
            fetch(actionUrl, {
                method: "POST",
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                },
                body: new URLSearchParams(formData)
            })
            .then(response => {
                console.log("📥 Respuesta del servidor:", response.status, response.statusText);

                // Restaurar botón siempre
                confirmBtn.disabled = false;
                confirmBtn.innerHTML = originalText;

                if (response.ok) {
                    console.log("✅ Pago confirmado exitosamente");

                    // Cerrar modal de forma segura
                    closeModalSafely();

                    // Mostrar mensaje de éxito
                    showToast("✅ Pago confirmado correctamente", 3000);

                    // Recargar la página después de 1.5 segundos
                    setTimeout(() => {
                        window.location.reload();
                    }, 1500);
                } else {
                    return response.text().then(text => {
                        console.error("❌ Error en la respuesta:", text);
                        throw new Error(`Error ${response.status}: ${response.statusText}`);
                    });
                }
            })
            .catch(error => {
                console.error('❌ Error en la solicitud:', error);

                // Restaurar botón
                confirmBtn.disabled = false;
                confirmBtn.innerHTML = originalText;

                showToast("❌ Error al confirmar el pago: " + error.message, 5000);
            });
        });
    })();

    /* ==================================================
       3) Función para cerrar el modal de forma segura
    ================================================== */
    function closeModalSafely() {
        if (!paymentModal) return;

        // Obtener instancia de Bootstrap
        const modalInstance = bootstrap.Modal.getInstance(paymentModal);

        if (modalInstance) {
            modalInstance.hide();
        } else {
            // Fallback: cerrar manualmente
            paymentModal.classList.remove('show');
            paymentModal.style.display = 'none';

            // Eliminar backdrop
            const backdrop = document.querySelector('.modal-backdrop');
            if (backdrop) backdrop.remove();

            // Restaurar scroll del body
            document.body.classList.remove('modal-open');
            document.body.style.overflow = '';
            document.body.style.paddingRight = '';
        }

        console.log("🔒 Modal cerrado de forma segura");
    }

    /* ==================================================
       4) Toggle QR
    ================================================== */
    (function setupQrToggle() {
        const qrToggleBtn = document.getElementById("toggleQrBtn");
        const qrContainer = document.getElementById("qrContainer");

        if (!qrToggleBtn || !qrContainer) return;

        qrToggleBtn.addEventListener("click", () => {
            const isHidden = qrContainer.classList.contains("d-none");
            qrContainer.classList.toggle("d-none", !isHidden);
            qrToggleBtn.textContent = isHidden ? "Ocultar QR" : "Mostrar QR";
        });
    })();

    /* ==================================================
       5) Helper: Mostrar toast notifications
    ================================================== */
    function showToast(message, duration = 3000) {
        // Crear contenedor si no existe
        let toastContainer = document.getElementById('toast-container-panel');
        if (!toastContainer) {
            toastContainer = document.createElement('div');
            toastContainer.id = 'toast-container-panel';
            toastContainer.style.position = 'fixed';
            toastContainer.style.top = '20px';
            toastContainer.style.right = '20px';
            toastContainer.style.zIndex = '9999';
            document.body.appendChild(toastContainer);
        }

        // Crear toast
        const toast = document.createElement('div');
        toast.className = 'toast show';
        const isError = message.includes('❌');
        toast.style.cssText = `
            background-color: ${isError ? '#dc3545' : '#28a745'};
            color: white;
            padding: 12px 20px;
            border-radius: 4px;
            margin-bottom: 10px;
            box-shadow: 0 4px 12px rgba(0,0,0,0.15);
            min-width: 250px;
            max-width: 350px;
            animation: fadeIn 0.3s;
        `;

        toast.innerHTML = `
            <div style="display: flex; align-items: center; justify-content: space-between;">
                <span>${message}</span>
                <button type="button" class="btn-close btn-close-white" style="filter: invert(1); margin-left: 10px;"></button>
            </div>
        `;

        toastContainer.appendChild(toast);

        // Agregar funcionalidad para cerrar
        const closeBtn = toast.querySelector('.btn-close');
        closeBtn.addEventListener('click', () => {
            toast.remove();
        });

        // Auto-remover después de la duración
        setTimeout(() => {
            if (toast.parentNode) {
                toast.remove();
            }
        }, duration);
    }

    /* ==================================================
       6) Añadir estilos CSS para las notificaciones
    ================================================== */
    const style = document.createElement('style');
    style.textContent = `
        @keyframes fadeIn {
            from { opacity: 0; transform: translateY(-10px); }
            to { opacity: 1; transform: translateY(0); }
        }

        #toast-container-panel .toast {
            opacity: 0;
            transition: opacity 0.3s;
        }

        #toast-container-panel .toast.show {
            opacity: 1;
        }
    `;
    document.head.appendChild(style);

    console.log("✅ panel-admin.js cargado correctamente");
});

// src/main/resources/static/js/admin/admin-panel.js

class AdminPanel {
    constructor() {
        this.qrManager = null;
        this.init();
    }

    init() {
        // Inicializar componentes cuando el DOM esté listo
        document.addEventListener('DOMContentLoaded', () => {
            this.initQRManager();
            this.initEventListeners();
            this.initComponents();
        });
    }

    initQRManager() {
        // Buscar el matchId en la página (puedes pasarlo de diferentes formas)
        const matchId = this.getMatchId();
        if (matchId) {
            this.qrManager = window.initQRManager(matchId);
        }
    }

    getMatchId() {
        // Opción 1: Buscar en el formulario
        const form = document.getElementById('qrUploadForm');
        if (form && form.action) {
            const matchId = form.action.split('/').pop();
            return matchId ? parseInt(matchId) : null;
        }

        // Opción 2: Data attribute en el contenedor
        const qrBlock = document.querySelector('.admin-qr-block');
        if (qrBlock && qrBlock.dataset.matchId) {
            return parseInt(qrBlock.dataset.matchId);
        }

        return null;
    }

    initEventListeners() {
        // Limpiar archivo seleccionado
        document.querySelectorAll('.btn-outline-secondary').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const form = e.target.closest('form');
                const fileInput = form?.querySelector('input[type="file"]');
                if (fileInput) {
                    fileInput.value = '';
                    const previewContainer = form.querySelector('#qrPreviewContainer');
                    if (previewContainer) {
                        previewContainer.classList.add('d-none');
                    }
                }
            });
        });

        // Validación del buscador
        const searchForm = document.querySelector('form[action*="/web/stats/buscar"]');
        if (searchForm) {
            searchForm.addEventListener('submit', (e) => {
                const input = e.target.querySelector('input[name="userName"]');
                if (!input.value.trim()) {
                    e.preventDefault();
                    this.showToast('Ingresa un nombre o username para buscar', 'warning');
                }
            });
        }
    }

    initComponents() {
        // Inicializar tooltips de Bootstrap si están disponibles
        if (typeof bootstrap !== 'undefined') {
            const tooltipTriggerList = [].slice.call(document.querySelectorAll('[data-bs-toggle="tooltip"]'));
            tooltipTriggerList.map(function (tooltipTriggerEl) {
                return new bootstrap.Tooltip(tooltipTriggerEl);
            });
        }
    }

    showToast(message, type = 'info') {
        // Crear toast de Bootstrap
        const toastId = 'toast-' + Date.now();
        const toastHtml = `
            <div id="${toastId}" class="toast align-items-center text-bg-${type} border-0" role="alert">
                <div class="d-flex">
                    <div class="toast-body">
                        ${message}
                    </div>
                    <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
                </div>
            </div>
        `;

        const container = document.querySelector('.toast-container') || this.createToastContainer();
        container.insertAdjacentHTML('beforeend', toastHtml);

        const toastElement = document.getElementById(toastId);
        const toast = new bootstrap.Toast(toastElement, { delay: 3000 });
        toast.show();
    }

    createToastContainer() {
        const container = document.createElement('div');
        container.className = 'toast-container position-fixed bottom-0 end-0 p-3';
        document.body.appendChild(container);
        return container;
    }
}

// Inicializar cuando se carga la página
document.addEventListener('DOMContentLoaded', () => {
    window.adminPanel = new AdminPanel();
});