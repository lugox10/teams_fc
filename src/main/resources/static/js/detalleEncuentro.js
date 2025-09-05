// detalleEncuentro.js
document.addEventListener("DOMContentLoaded", () => {
    console.log("📌 Script detalleEncuentro cargado");

    const handleCerrarClick = () => {
        console.log("🧠 Click en botón cerrar");

        const params = new URLSearchParams(window.location.search);
        const from = params.get("from");

        if (from?.toLowerCase() === "admin") {
            window.location.href = "/web/adminHome";
        } else {
            window.location.href = "/";
        }
    };

    const btnCerrar = document.getElementById("btn-cerrar-detalle");
    if (btnCerrar) {
        console.log("✅ Botón 'Cerrar' encontrado");
        btnCerrar.addEventListener("click", handleCerrarClick);
    } else {
        console.warn("⚠️ No se encontró el botón 'btn-cerrar-detalle'");
    }

    // Delegación por si el botón se renderiza dinámicamente
    document.addEventListener("click", (e) => {
        if (e.target.id === "btn-cerrar-detalle") {
            handleCerrarClick();
        }
    });
});
