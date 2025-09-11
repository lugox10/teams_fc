// homePlayer.js
document.addEventListener("DOMContentLoaded", function () {
    // Selecciona todos los elementos que tengan el atributo data-bs-toggle="tooltip"
    var tooltipTriggerList = [].slice.call(
        document.querySelectorAll('[data-bs-toggle="tooltip"]')
    );

    // Inicializa el tooltip de Bootstrap en cada uno
    tooltipTriggerList.map(function (tooltipTriggerEl) {
        return new bootstrap.Tooltip(tooltipTriggerEl);
    });
});
