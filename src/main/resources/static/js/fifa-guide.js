document.addEventListener('DOMContentLoaded', function() {
    // Inicializar tooltips con estilo personalizado
    const tooltipElements = document.querySelectorAll('[data-bs-toggle="tooltip"]');
    tooltipElements.forEach(el => {
        new bootstrap.Tooltip(el, {
            template: '<div class="tooltip fifa-tooltip" role="tooltip"><div class="tooltip-arrow"></div><div class="tooltip-inner"></div></div>'
        });
    });

    // Cargar contenido personalizado en el modal de ayuda
    const guideModal = document.getElementById('guideModal');
    if (guideModal) {
        guideModal.addEventListener('show.bs.modal', function () {
            const contentDiv = document.getElementById('pageGuideContent');
            const modalBody = document.getElementById('guideModalBody');
            if (contentDiv && modalBody) {
                modalBody.innerHTML = contentDiv.innerHTML;
            }
        });
    }
});

document.addEventListener('DOMContentLoaded', function() {
    const guideModal = document.getElementById('guideModal');

    if (guideModal) {
        guideModal.addEventListener('show.bs.modal', function () {
            const contentDiv = document.querySelector('main #pageGuideContent') || document.getElementById('pageGuideContent');
            const modalBody = document.getElementById('guideModalBody');

            if (contentDiv && modalBody) {
                modalBody.innerHTML = contentDiv.innerHTML;
            }
        });
    }
});