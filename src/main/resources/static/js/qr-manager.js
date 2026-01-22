// src/main/resources/static/js/admin/qr-manager.js
// QR Manager – versión final estable (Teams FC)

class QRManager {

    /* ================= CONSTRUCTOR ================= */

    constructor() {
        this.form = document.getElementById('qrForm');
        this.fileInput = document.getElementById('qrFileInput');
        this.uploadBtn = document.getElementById('uploadQrBtn');
        this.deleteBtn = document.getElementById('deleteQrBtn');

        this.qrImage = document.getElementById('qrCurrentImage');
        this.qrPreview = document.getElementById('qrPreviewImage');
        this.qrPreviewContainer = document.getElementById('qrPreviewContainer');

        this.defaultQrPath = '/images/qr.jpeg';
    }

    /* ================= INIT ================= */

    init() {
        if (this.form) {
            this.form.addEventListener('submit', (e) => this.handleSubmit(e));
        }

        if (this.fileInput) {
            this.fileInput.addEventListener('change', () => {
                this.previewQrImage(this.fileInput);
            });
        }

        if (this.deleteBtn) {
            this.deleteBtn.addEventListener('click', (e) => {
                e.preventDefault();
                this.deleteQr();
            });
        }

        // Fallback seguro si el QR no existe (404)
        if (this.qrImage) {
            this.qrImage.addEventListener('error', () => {
                console.warn('⚠️ QR no encontrado, usando default');
                this.qrImage.src = this.defaultQrPath;
            });
        }

        console.log('✅ QRManager inicializado');
    }

    /* ================= HELPERS ================= */

    normalizeWebPath(path) {
        if (!path) return null;

        // 🔥 BLOQUEO TOTAL A LEGACY
        if (path.startsWith('/qr/')) return null;

        if (path.startsWith('http')) return path;
        if (path.startsWith('/uploads/')) return path;
        if (path.startsWith('uploads/')) return '/' + path;

        return '/uploads/' + path;
    }

    setImageSrcSafe(src) {
        if (!this.qrImage || !src) return;

        const normalized = this.normalizeWebPath(src);
        if (!normalized) return;

        const safeSrc = normalized + '?t=' + Date.now();

        if (this.qrImage.src !== safeSrc) {
            this.qrImage.src = safeSrc;
            console.log('🖼️ QR actualizado ->', safeSrc);
        }
    }

    /* ================= PREVIEW ================= */

    previewQrImage(input) {
        if (!input.files || !input.files[0]) return;

        const file = input.files[0];

        if (!file.type.startsWith('image/')) {
            this.showAlert('Selecciona una imagen válida', 'danger');
            input.value = '';
            return;
        }

        if (file.size > 5 * 1024 * 1024) {
            this.showAlert('La imagen no puede superar 5MB', 'warning');
            input.value = '';
            return;
        }

        const reader = new FileReader();
        reader.onload = (e) => {
            if (this.qrPreview) {
                this.qrPreview.src = e.target.result;
            }
            if (this.qrPreviewContainer) {
                this.qrPreviewContainer.classList.remove('d-none');
            }
        };
        reader.readAsDataURL(file);
    }

    /* ================= SUBMIT ================= */

    async handleSubmit(event) {
        event.preventDefault();

        if (!this.fileInput || !this.fileInput.files[0]) {
            this.showAlert('Selecciona un QR primero', 'warning');
            return;
        }

        const formData = new FormData();
        formData.append('file', this.fileInput.files[0]);

        this.setLoadingState(true);

        try {
            const response = await fetch('/web/adminHome/admin/upload-qr', {
                method: 'POST',
                body: formData,
                credentials: 'same-origin'
            });

            if (!response.ok) {
                throw new Error('Error al subir QR');
            }

            // Redirección clásica (Thymeleaf)
            window.location.reload();

        } catch (err) {
            console.error(err);
            this.showAlert('Error subiendo el QR', 'danger');
        } finally {
            this.setLoadingState(false);
            this.resetForm();
        }
    }

    /* ================= DELETE ================= */

    async deleteQr() {
        if (!confirm('¿Eliminar QR actual y volver al default?')) return;

        try {
            const response = await fetch('/web/admin/qr/delete-global', {
                method: 'DELETE',
                credentials: 'same-origin'
            });

            const result = await response.json();

            if (result.success) {
                this.setImageSrcSafe(this.defaultQrPath);
                this.showAlert('QR eliminado', 'success');
            } else {
                this.showAlert(result.message || 'No se pudo eliminar', 'danger');
            }

        } catch (err) {
            console.error(err);
            this.showAlert('Error de conexión', 'danger');
        }
    }

    /* ================= UI ================= */

    setLoadingState(loading) {
        if (!this.uploadBtn || !this.fileInput) return;

        if (loading) {
            this.uploadBtn.disabled = true;
            this.fileInput.disabled = true;
        } else {
            this.uploadBtn.disabled = false;
            this.fileInput.disabled = false;
        }
    }

    resetForm() {
        if (this.fileInput) this.fileInput.value = '';
        if (this.qrPreviewContainer) {
            this.qrPreviewContainer.classList.add('d-none');
        }
    }

    showAlert(message, type = 'info') {
        alert(message); // simple, estable, sin dependencias
    }
}

/* ================= BOOTSTRAP ================= */

document.addEventListener('DOMContentLoaded', () => {
    const qrManager = new QRManager();
    qrManager.init();
});
