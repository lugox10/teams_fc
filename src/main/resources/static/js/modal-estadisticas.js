// /js/modal-estadisticas.js
document.addEventListener("DOMContentLoaded", function () {
    const btnAbrirModal = document.getElementById("btnConfirmarCerrar");
    const modalConfirmacion = new bootstrap.Modal(document.getElementById("modalConfirmarCerrar"));
    const btnConfirmar = document.getElementById("confirmarCerrarEncuentro");
    const form = document.getElementById("form-estadisticas");

    // Paso 1: Abrir modal de confirmación
    btnAbrirModal?.addEventListener("click", () => {
        modalConfirmacion.show();
    });

    // Paso 2: Confirmar cierre y submit con campo oculto
    btnConfirmar?.addEventListener("click", () => {
        // Agregamos el campo oculto con el valor que esperás en el controller
        const inputAccion = document.createElement("input");
        inputAccion.type = "hidden";
        inputAccion.name = "accion";
        inputAccion.value = "guardarYcerrar";
        form.appendChild(inputAccion);

        form.submit();
    });
});
