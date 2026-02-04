document.addEventListener("DOMContentLoaded", () => {

    const form = document.querySelector("form");
    const checkbox = document.getElementById("acceptTerms");
    const btnSubmit = document.getElementById("btnSubmit");

    let formDirty = false;

    // 🔹 Estado inicial del botón
    btnSubmit.disabled = !checkbox.checked;

    // 🔹 Habilitar botón al aceptar términos
    checkbox.addEventListener("change", () => {
        btnSubmit.disabled = !checkbox.checked;
        formDirty = true;
    });

    // 🔹 Detectar cambios en cualquier campo
    form.querySelectorAll("input, select, textarea").forEach(el => {
        el.addEventListener("change", () => {
            formDirty = true;
        });
    });

    // 🔹 Al enviar, ya no advertimos salida
    form.addEventListener("submit", () => {
        formDirty = false;
    });

    // 🔹 Advertencia al salir sin guardar
    window.addEventListener("beforeunload", (e) => {
        if (formDirty) {
            e.preventDefault();
            e.returnValue = ""; // requerido por el navegador
        }
    });

});
