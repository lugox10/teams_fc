// admin-payment-proof.js
document.addEventListener('DOMContentLoaded', function() {
    console.log('🔧 admin-payment-proof.js cargado');

    const modal = document.getElementById('modalPaymentProof');
    if (!modal) {
        console.log('❌ No se encontró el modal con id modalPaymentProof');
        return;
    }

    // Cuando el modal se va a mostrar
    modal.addEventListener('show.bs.modal', function(event) {
        console.log('🔄 Abriendo modal de comprobante...');

        // El botón que activó el modal
        const button = event.relatedTarget;

        // Extraer información de los atributos data-*
        const username = button.getAttribute('data-username');
        const imgPath = button.getAttribute('data-img');
        const date = button.getAttribute('data-date');
        const matchId = button.getAttribute('data-match-id');

        console.log('Datos extraídos:', { username, imgPath, date, matchId });

        // Actualizar el contenido del modal
        const usernameElement = document.getElementById('pp-username');
        const dateElement = document.getElementById('pp-date');
        const imageElement = document.getElementById('pp-image');
        const usernameInput = document.getElementById('pp-username-input');
        const confirmForm = document.getElementById('confirmPaymentForm');

        if (usernameElement) {
            usernameElement.textContent = username || '--';
        }

        if (dateElement) {
            dateElement.textContent = date || '--';
        }

        if (imageElement && imgPath) {
            // Asegurar que la ruta de la imagen sea correcta
            let fullImgPath = imgPath;
            if (!imgPath.startsWith('http') && !imgPath.startsWith('/')) {
                fullImgPath = '/' + imgPath;
            }
            imageElement.src = fullImgPath;
            console.log('Imagen cargada:', fullImgPath);
        }

        // Configurar el formulario de confirmación
        if (confirmForm && matchId && username) {
            // Actualizar la acción del formulario con el matchId y username
            confirmForm.action = `/web/payments/admin/${matchId}/player/confirmar`;
            console.log('Form action actualizada:', confirmForm.action);
        }

        if (usernameInput) {
            usernameInput.value = username || '';
        }
    });

    // Cuando el modal se oculta, limpiar la imagen para no mantenerla en caché
    modal.addEventListener('hidden.bs.modal', function() {
        const imageElement = document.getElementById('pp-image');
        if (imageElement) {
            imageElement.src = '';
        }
    });
});