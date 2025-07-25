document.addEventListener("DOMContentLoaded", function () {
    const btnCerrar = document.getElementById("btnConfirmarCerrar");
    const modalCerrar = document.getElementById("modalConfirmarCerrar");
    const btnConfirmar = document.getElementById("confirmarCerrarEncuentro");

    if (btnCerrar && modalCerrar && btnConfirmar) {
        btnCerrar.addEventListener("click", () => {
            const modal = new bootstrap.Modal(modalCerrar);
            modal.show();
        });

        btnConfirmar.addEventListener("click", () => {
            const form = document.querySelector('#modalEstadisticas form');
            const accionInput = document.createElement("input");
            accionInput.type = "hidden";
            accionInput.name = "accion";
            accionInput.value = "cerrar";
            form.appendChild(accionInput);
            form.submit();
        });
    }

    // 🧪 Por si necesitás mostrar el modal automáticamente al llegar (por ejemplo desde redirect)
    const paramMostrar = new URLSearchParams(window.location.search).get("mostrarEstadisticas");
    if (paramMostrar === "true") {
        const modalEstadisticas = document.getElementById("modalEstadisticas");
        if (modalEstadisticas) {
            const modal = new bootstrap.Modal(modalEstadisticas);
            modal.show();
        }
    }
});
