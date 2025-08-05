document.addEventListener("DOMContentLoaded", () => {
    const handleCerrarClick = () => {
        console.log("🧠 Click en botón cerrar"); // Debug

        const params = new URLSearchParams(window.location.search);
        const from = params.get("from");

        // Redirigir según el origen
        if (from?.toLowerCase() === "admin") {
            window.location.href = "/web/adminHome"; // Ajusta la ruta si es necesario
        } else {
            window.location.href = "/";
        }
    };

    // Intentar encontrar el botón al cargar la página
    const btnCerrar = document.getElementById("btn-cerrar-detalle");
    if (btnCerrar) {
        console.log("✅ Botón 'Cerrar' encontrado");
        btnCerrar.addEventListener("click", handleCerrarClick);
    } else {
        console.warn("⚠️ No se encontró el botón 'btn-cerrar-detalle'");
    }

    // Opcional: Usar event delegation por si el botón es dinámico
    document.addEventListener("click", (e) => {
        if (e.target.id === "btn-cerrar-detalle") {
            handleCerrarClick();
        }
    });
});