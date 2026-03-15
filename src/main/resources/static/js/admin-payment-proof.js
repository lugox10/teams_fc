// admin-payment-proof.js - Versión única y robusta
document.addEventListener('DOMContentLoaded', function() {
    console.log('🔧 admin-payment-proof.js cargado');

    const modal = document.getElementById('modalPaymentProof');
    if (!modal) {
        console.log('❌ No se encontró el modal con id modalPaymentProof');
        return;
    }

    // Referencias a los elementos del modal
    const usernameElement = document.getElementById('pp-username');
    const dateElement = document.getElementById('pp-date');
    const imageElement = document.getElementById('pp-image');
    const usernameInput = document.getElementById('pp-username-input');
    const confirmForm = document.getElementById('confirmPaymentForm');
    const loadingDiv = document.getElementById('image-loading');
    const loadedDiv = document.getElementById('image-loaded');
    const noImageDiv = document.getElementById('no-image');

    // Verificar que existan los elementos necesarios
    if (!usernameElement || !dateElement || !imageElement || !usernameInput || !confirmForm || !loadingDiv || !loadedDiv || !noImageDiv) {
        console.error('❌ Faltan elementos en el modal. Revisa los IDs.');
        return;
    }

    // Cuando el modal se va a mostrar
    modal.addEventListener('show.bs.modal', function(event) {
        console.log('🔄 Abriendo modal de comprobante...');

        // El botón que activó el modal
        const button = event.relatedTarget;
        if (!button) {
            console.warn('No se encontró el botón que abrió el modal');
            return;
        }

        // Extraer información de los atributos data-*
        const username = button.getAttribute('data-username');
        const imgPath = button.getAttribute('data-img');
        const date = button.getAttribute('data-date');
        const matchId = button.getAttribute('data-match-id');

        console.log('Datos extraídos:', { username, imgPath, date, matchId });

        // Actualizar texto de usuario y fecha
        usernameElement.textContent = username || '--';
        dateElement.textContent = date || '--';
        usernameInput.value = username || '';

        // Actualizar acción del formulario de confirmación
        if (matchId && username) {
            confirmForm.action = `/web/payments/admin/${matchId}/player/confirmar`;
            console.log('Form action actualizada:', confirmForm.action);
        } else {
            confirmForm.action = '';
        }

        // Manejar la imagen
        if (imgPath && imgPath.trim() !== '') {
            // Construir ruta absoluta si es necesario
            let fullImgPath = imgPath;
            if (!fullImgPath.startsWith('http') && !fullImgPath.startsWith('/')) {
                fullImgPath = '/uploads/' + fullImgPath;
            }

            // Mostrar estado de carga
            loadingDiv.classList.remove('d-none');
            loadedDiv.classList.add('d-none');
            noImageDiv.classList.add('d-none');

            // Cargar imagen
            imageElement.src = fullImgPath;
            imageElement.onload = function() {
                console.log('✅ Imagen cargada correctamente');
                loadingDiv.classList.add('d-none');
                loadedDiv.classList.remove('d-none');
            };
            imageElement.onerror = function() {
                console.error('❌ Error al cargar la imagen:', fullImgPath);
                loadingDiv.classList.add('d-none');
                noImageDiv.classList.remove('d-none');
            };
        } else {
            // No hay imagen
            console.log('ℹ️ No hay comprobante para este jugador');
            loadingDiv.classList.add('d-none');
            loadedDiv.classList.add('d-none');
            noImageDiv.classList.remove('d-none');
            imageElement.src = ''; // Limpiar imagen anterior
        }
    });

    // Cuando el modal se oculta, limpiar para evitar mostrar imágenes antiguas
    modal.addEventListener('hidden.bs.modal', function() {
        console.log('🟡 Modal oculto, limpiando');
        imageElement.src = '';
        imageElement.onload = null;
        imageElement.onerror = null;
        loadingDiv.classList.add('d-none');
        loadedDiv.classList.add('d-none');
        noImageDiv.classList.add('d-none');
        usernameElement.textContent = '--';
        dateElement.textContent = '--';
        usernameInput.value = '';
        confirmForm.action = '';
    });

    // Manejar el envío del formulario de confirmación (opcional, si quieres AJAX)
    confirmForm.addEventListener('submit', function(e) {
        e.preventDefault(); // Prevenir envío tradicional para manejar con AJAX
        const formData = new FormData(confirmForm);
        const action = confirmForm.action;
        if (!action) {
            alert('No se puede confirmar: falta información');
            return;
        }
        // Mostrar loading en el botón
        const submitBtn = confirmForm.querySelector('button[type="submit"]');
        const originalText = submitBtn.innerHTML;
        submitBtn.disabled = true;
        submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Confirmando...';

        fetch(action, {
            method: 'POST',
            body: formData,
            credentials: 'same-origin',
            headers: {
                'X-Requested-With': 'XMLHttpRequest'
            }
        })
        .then(response => {
            if (response.ok) {
                // Cerrar modal y recargar o mostrar mensaje
                const bsModal = bootstrap.Modal.getInstance(modal);
                bsModal.hide();
                // Opcional: mostrar un toast de éxito
                alert('✅ Pago confirmado');
                // Recargar la página para actualizar la tabla
                window.location.reload();
            } else {
                alert('❌ Error al confirmar el pago');
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('❌ Error de conexión');
        })
        .finally(() => {
            submitBtn.disabled = false;
            submitBtn.innerHTML = originalText;
        });
    });
});