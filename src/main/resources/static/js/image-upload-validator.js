document.addEventListener('DOMContentLoaded', () => {

    const inputs = document.querySelectorAll('.image-upload-input');

    inputs.forEach(input => {

        input.addEventListener('change', function () {

            const alertaId = this.id + 'Alerta';
            let alerta = document.getElementById(alertaId);

            // fallback por si el div no existe
            if (!alerta) {
                alerta = document.createElement('div');
                alerta.id = alertaId;
                alerta.className = 'mt-2';
                this.parentNode.appendChild(alerta);
            }

            const file = this.files[0];

            if (!file) {
                alerta.style.display = 'none';
                return;
            }

            const maxBytes = 5 * 1024 * 1024;

            const permitidos = [
                'image/jpeg',
                'image/png',
                'image/webp',
                'image/avif'
            ];

            // ========= TAMAÑO =========
            if (file.size > maxBytes) {

                alerta.style.display = 'block';
                alerta.className = 'mt-2 alert alert-danger py-2 px-3';

                alerta.innerHTML =
                    '<i class="bi bi-exclamation-triangle-fill me-2"></i>' +
                    'La imagen supera el límite de <strong>5 MB</strong>.';

                this.value = '';
                return;
            }

            // ========= MIME =========
            if (!permitidos.includes(file.type)) {

                alerta.style.display = 'block';
                alerta.className = 'mt-2 alert alert-danger py-2 px-3';

                alerta.innerHTML =
                    '<i class="bi bi-x-circle-fill me-2"></i>' +
                    'Formato no permitido. Solo JPG, PNG, WEBP o AVIF.';

                this.value = '';
                return;
            }

            // ========= AVIF =========
            if (file.type === 'image/avif') {

                alerta.style.display = 'block';
                alerta.className = 'mt-2 alert alert-warning py-2 px-3';

                alerta.innerHTML =
                    '<i class="bi bi-info-circle-fill me-2"></i>' +
                    'Imagen AVIF detectada. Se guardará sin optimización.';

                return;
            }

            // ========= OK =========
            alerta.style.display = 'block';
            alerta.className = 'mt-2 alert alert-success py-2 px-3';

            alerta.innerHTML =
                '<i class="bi bi-check-circle-fill me-2"></i>' +
                'Imagen lista: <strong>' + file.name + '</strong> (' +
                Math.round(file.size / 1024) + ' KB)';
        });
    });
});