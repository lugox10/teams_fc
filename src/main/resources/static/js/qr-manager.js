// src/main/resources/static/js/admin/qr-manager.js - VERSIÓN ACTUALIZADA

class QRManager {
    constructor(matchId) {
        this.matchId = matchId;
        this.form = document.getElementById('qrUploadForm');
        this.fileInput = document.getElementById('qrFileInput');
        this.qrPreview = document.getElementById('qrPreview');
        this.qrPreviewContainer = document.getElementById('qrPreviewContainer');
        this.qrImage = document.getElementById('current-qr-image');
        this.qrUpdatedText = document.getElementById('qr-updated-text');
        this.uploadBtn = document.getElementById('qrUploadBtn');

        this.baseQrPath = '/uploads/qr/'; // Ruta base donde se almacenan los QR
        this.defaultQrPath = '/images/qr.jpeg'; // Ruta del QR por defecto

        this.init();
    }

    init() {
        if (this.form) {
            this.form.addEventListener('submit', (e) => this.handleSubmit(e));
        }

        // Inicializar tooltips de Bootstrap para el QR
        this.initTooltips();

        // Agregar evento de clic para ver QR en pantalla completa
        if (this.qrImage) {
            this.qrImage.addEventListener('click', () => this.showQrFullscreen());
        }
    }

    initTooltips() {
        if (typeof bootstrap !== 'undefined' && this.qrImage) {
            const tooltip = new bootstrap.Tooltip(this.qrImage, {
                trigger: 'hover',
                placement: 'top',
                customClass: 'qr-tooltip'
            });
        }
    }

    previewQrImage(input) {
        if (input.files && input.files[0]) {
            const file = input.files[0];

            // Validaciones
            if (!file.type.startsWith('image/')) {
                this.showAlert('Por favor, selecciona una imagen válida', 'danger');
                this.clearFile();
                return;
            }

            if (file.size > 5 * 1024 * 1024) {
                this.showAlert('La imagen no debe superar los 5MB', 'warning');
                this.clearFile();
                return;
            }

            const reader = new FileReader();
            reader.onload = (e) => {
                this.qrPreview.src = e.target.result;
                this.qrPreviewContainer.classList.remove('d-none');
            };
            reader.readAsDataURL(file);
        }
    }

    clearFile() {
        this.fileInput.value = '';
        this.qrPreviewContainer.classList.add('d-none');
        this.qrPreview.src = '';
    }

    async handleSubmit(event) {
        event.preventDefault();

        const file = this.fileInput.files[0];
        if (!file) {
            this.showAlert('Por favor, selecciona una imagen de QR', 'warning');
            return;
        }

        const formData = new FormData();
        formData.append('file', file);

        // Mostrar estado de carga
        this.setLoadingState(true);

        try {
            const response = await fetch(`/web/admin/qr/upload/${this.matchId}`, {
                method: 'POST',
                body: formData
            });

            const result = await response.json();

            if (result.success) {
                // Actualizar la imagen del QR
                await this.updateQrImage(result.qrPath, result.lastUpdated);
                this.showAlert('QR actualizado correctamente', 'success');
                this.resetForm();
            } else {
                this.showAlert(result.message || 'Error al subir el QR', 'danger');
            }
        } catch (error) {
            console.error('Error:', error);
            this.showAlert('Error de conexión. Intenta nuevamente.', 'danger');
        } finally {
            this.setLoadingState(false);
        }
    }

    async updateQrImage(qrPath, lastUpdated) {
        if (!this.qrImage) return;

        // Agregar timestamp para evitar caché
        const timestamp = new Date().getTime();
        const newSrc = `${qrPath}?t=${timestamp}`;

        // Añadir efecto de transición
        this.qrImage.classList.add('qr-loading');

        // Actualizar imagen
        this.qrImage.src = newSrc;
        this.qrImage.alt = "QR de pago actualizado";

        // Actualizar tooltip
        if (typeof bootstrap !== 'undefined') {
            const tooltip = bootstrap.Tooltip.getInstance(this.qrImage);
            if (tooltip) {
                tooltip.dispose();
                this.qrImage.setAttribute('title', 'Escanea este QR para realizar tu pago');
                new bootstrap.Tooltip(this.qrImage);
            }
        }

        // Actualizar fecha
        if (this.qrUpdatedText) {
            this.qrUpdatedText.textContent = lastUpdated || new Date().toLocaleDateString('es-ES', {
                day: '2-digit',
                month: '2-digit',
                year: 'numeric',
                hour: '2-digit',
                minute: '2-digit'
            });
        }

        // Remover efecto de carga después de 1 segundo
        setTimeout(() => {
            this.qrImage.classList.remove('qr-loading');
        }, 1000);
    }

    async deleteQr() {
        if (!confirm('¿Estás seguro de que quieres borrar el QR personalizado? Se restaurará la imagen por defecto.')) {
            return;
        }

        try {
            const response = await fetch(`/web/admin/qr/delete/${this.matchId}`, {
                method: 'DELETE'
            });

            const result = await response.json();

            if (result.success) {
                // Restaurar QR por defecto
                await this.restoreDefaultQr();
                this.showAlert('QR borrado correctamente', 'success');
            } else {
                this.showAlert(result.message || 'Error al borrar el QR', 'danger');
            }
        } catch (error) {
            console.error('Error:', error);
            this.showAlert('Error de conexión. Intenta nuevamente.', 'danger');
        }
    }

    async restoreDefaultQr() {
        if (!this.qrImage) return;

        const timestamp = new Date().getTime();
        const defaultSrc = `${this.defaultQrPath}?t=${timestamp}`;

        // Efecto de transición
        this.qrImage.classList.add('qr-loading');

        // Restaurar imagen por defecto
        this.qrImage.src = defaultSrc;
        this.qrImage.alt = "QR por defecto";

        // Actualizar tooltip
        if (typeof bootstrap !== 'undefined') {
            const tooltip = bootstrap.Tooltip.getInstance(this.qrImage);
            if (tooltip) {
                tooltip.dispose();
                this.qrImage.setAttribute('title', 'QR por defecto - Sube el QR oficial del encuentro');
                new bootstrap.Tooltip(this.qrImage);
            }
        }

        // Actualizar fecha
        if (this.qrUpdatedText) {
            this.qrUpdatedText.textContent = 'Nunca';
        }

        // Remover efecto de carga
        setTimeout(() => {
            this.qrImage.classList.remove('qr-loading');
        }, 1000);
    }

    showQrFullscreen() {
        if (!this.qrImage) return;

        const modalHtml = `
            <div class="modal fade" id="qrFullscreenModal" tabindex="-1">
                <div class="modal-dialog modal-dialog-centered">
                    <div class="modal-content bg-transparent border-0">
                        <div class="modal-header border-0">
                            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button>
                        </div>
                        <div class="modal-body text-center p-0">
                            <img src="${this.qrImage.src}"
                                 alt="${this.qrImage.alt}"
                                 class="img-fluid rounded">
                            <div class="mt-3 text-white">
                                <small>Escanea el código QR para realizar tu pago</small>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `;

        // Eliminar modal existente
        const existingModal = document.getElementById('qrFullscreenModal');
        if (existingModal) {
            existingModal.remove();
        }

        // Agregar nuevo modal
        document.body.insertAdjacentHTML('beforeend', modalHtml);

        // Mostrar modal
        const modal = new bootstrap.Modal(document.getElementById('qrFullscreenModal'), {
            backdrop: 'static',
            keyboard: true
        });
        modal.show();

        // Estilizar modal para modo oscuro
        const modalElement = document.getElementById('qrFullscreenModal');
        if (modalElement) {
            modalElement.addEventListener('shown.bs.modal', () => {
                modalElement.querySelector('.modal-content').style.backgroundColor = 'rgba(0,0,0,0.9)';
            });
        }
    }

    setLoadingState(isLoading) {
        if (!this.uploadBtn) return;

        if (isLoading) {
            this.uploadBtn.disabled = true;
            this.uploadBtn.innerHTML = `
                <span class="spinner-border spinner-border-sm me-1" role="status"></span>
                Subiendo...
            `;
            this.fileInput.disabled = true;
        } else {
            this.uploadBtn.disabled = false;
            this.uploadBtn.innerHTML = '<i class="bi bi-upload me-1"></i> Actualizar QR';
            this.fileInput.disabled = false;
        }
    }

    resetForm() {
        if (this.form) {
            this.form.reset();
        }
        this.qrPreviewContainer.classList.add('d-none');
        this.qrPreview.src = '';
        this.fileInput.value = '';
    }

    showAlert(message, type) {
        // Eliminar alertas anteriores
        const existingAlerts = document.querySelectorAll('.qr-alert');
        existingAlerts.forEach(alert => alert.remove());

        // Crear nueva alerta
        const alertDiv = document.createElement('div');
        alertDiv.className = `alert alert-${type} qr-alert alert-dismissible fade show mt-3`;
        alertDiv.innerHTML = `
            <div class="d-flex align-items-center">
                <i class="bi ${type === 'success' ? 'bi-check-circle' : 'bi-exclamation-triangle'} me-2"></i>
                <div>${message}</div>
                <button type="button" class="btn-close ms-auto" data-bs-dismiss="alert"></button>
            </div>
        `;

        // Insertar después del contenedor del QR
        const qrContainer = document.querySelector('.qr-card .card-body');
        if (qrContainer) {
            qrContainer.appendChild(alertDiv);
        }

        // Auto-eliminar después de 5 segundos
        setTimeout(() => {
            if (alertDiv.parentNode) {
                const bsAlert = new bootstrap.Alert(alertDiv);
                bsAlert.close();
            }
        }, 5000);
    }
}

// Exportar para uso global
if (typeof module !== 'undefined' && module.exports) {
    module.exports = QRManager;
} else {
    window.QRManager = QRManager;
}