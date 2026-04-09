// homePlayer.js
document.addEventListener("DOMContentLoaded", function () {

    // =========================
    // LECTURA DE INPUTS OCULTOS
    // =========================
    const toastShowInput = document.getElementById('toastShow');
    const toastMessageInput = document.getElementById('toastMessage');
    const toastTypeInput = document.getElementById('toastType');
    const openConfirmModalInput = document.getElementById('openConfirmModal');

    const showToast = toastShowInput?.value === 'true';
    const toastMessage = toastMessageInput?.value || '';
    const toastType = toastTypeInput?.value || 'info';
    const openConfirmModal = openConfirmModalInput?.value === 'true';

    console.log('🎯 homePlayer.js state:', {
        showToast,
        toastMessage,
        toastType,
        openConfirmModal
    });

    // =========================
    // TOAST PERSONALIZADO
    // =========================
    if (showToast && toastMessage) {

        const toastDiv = document.createElement('div');

        toastDiv.style.position = 'fixed';
        toastDiv.style.top = '20px';
        toastDiv.style.left = '50%';
        toastDiv.style.transform = 'translateX(-50%)';
        toastDiv.style.zIndex = '9999';
        toastDiv.style.padding = '12px 24px';
        toastDiv.style.borderRadius = '8px';
        toastDiv.style.boxShadow = '0 4px 12px rgba(0,0,0,0.15)';
        toastDiv.style.fontWeight = '500';
        toastDiv.style.fontSize = '16px';
        toastDiv.style.display = 'flex';
        toastDiv.style.alignItems = 'center';
        toastDiv.style.gap = '8px';
        toastDiv.style.maxWidth = '90%';
        toastDiv.style.minWidth = '300px';
        toastDiv.style.backdropFilter = 'blur(10px)';

        let bgColor;
        let iconHtml;

        switch (toastType) {
            case 'Aprovecha y escoge tu posición!':
                bgColor = 'rgba(40, 167, 69, 0.95)';
                iconHtml = '✔';
                break;
            case ' A tiempo Debe estar tu posicicon':
                bgColor = 'rgba(220, 53, 69, 0.95)';
                iconHtml = '✖';
                break;
            case 'Casi te quedas sin posición!':
                bgColor = 'rgba(255, 193, 7, 0.95)';
                toastDiv.style.color = '#000';
                iconHtml = '⚠';
                break;
            default:
                bgColor = 'rgba(23, 162, 184, 0.95)';
                iconHtml = 'ℹ';
        }

        toastDiv.style.backgroundColor = bgColor;
        toastDiv.style.color = toastType === 'warning' ? '#000' : '#fff';

        const iconSpan = document.createElement('span');
        iconSpan.textContent = iconHtml;

        const messageSpan = document.createElement('span');
        messageSpan.textContent = toastMessage;
        messageSpan.style.flex = '1';

        const closeBtn = document.createElement('span');
        closeBtn.innerHTML = '&times;';
        closeBtn.style.cursor = 'pointer';
        closeBtn.style.fontSize = '20px';
        closeBtn.style.fontWeight = 'bold';
        closeBtn.style.marginLeft = '8px';
        closeBtn.onclick = () => toastDiv.remove();

        toastDiv.appendChild(iconSpan);
        toastDiv.appendChild(messageSpan);
        toastDiv.appendChild(closeBtn);

        document.body.appendChild(toastDiv);

        setTimeout(() => {
            toastDiv.style.opacity = '0';
            toastDiv.style.transition = 'opacity 0.3s';
            setTimeout(() => toastDiv.remove(), 300);
        }, 5000);
    }

    // =========================
    // REABRIR MODAL SI HAY ERROR
    // =========================
    if (openConfirmModal) {
        const modalEl = document.getElementById('confirmarModal');

        if (modalEl && typeof bootstrap !== 'undefined') {
            const modal = new bootstrap.Modal(modalEl);
            modal.show();
            console.log('🔁 Modal reabierto automáticamente');
        }
    }

});
// Manejar el modal de confirmación
document.addEventListener('DOMContentLoaded', function() {
    var confirmarModal = document.getElementById('confirmarModal');
    if (confirmarModal) {
        confirmarModal.addEventListener('show.bs.modal', function (event) {
            var button = event.relatedTarget; // Botón que abrió el modal
            var matchId = button.getAttribute('data-match-id');
            var inputMatchId = document.getElementById('matchIdInput');
            if (inputMatchId) {
                inputMatchId.value = matchId;
            } else {
                // Si no existe, lo creamos dinámicamente (opcional)
                var form = document.getElementById('confirmarForm');
                var input = document.createElement('input');
                input.type = 'hidden';
                input.name = 'matchId';
                input.id = 'matchIdInput';
                input.value = matchId;
                form.appendChild(input);
            }
        });
    }
});