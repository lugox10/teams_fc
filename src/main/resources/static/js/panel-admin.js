// panel-admin.js
// ==========================
// JS central para panel-admin (DOM ready)
// ==========================

document.addEventListener("DOMContentLoaded", () => {

    // --------------------------
    // CSRF (Spring) — si estás usando Spring Security con CSRF ON
    // Incluir en <head> de tu layout:
    // <meta name="_csrf" th:content="${_csrf.token}"/>
    // <meta name="_csrf_header" th:content="${_csrf.headerName}"/>
    // --------------------------
    const csrfTokenMeta = document.querySelector('meta[name="_csrf"]');
    const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
    const CSRF_TOKEN = csrfTokenMeta ? csrfTokenMeta.getAttribute("content") : null;
    const CSRF_HEADER = csrfHeaderMeta ? csrfHeaderMeta.getAttribute("content") : "X-CSRF-TOKEN";

    function fetchWithCsrf(url, options = {}) {
        options.headers = options.headers || {};
        if (CSRF_TOKEN) {
            options.headers[CSRF_HEADER] = CSRF_TOKEN;
        }
        return fetch(url, options);
    }

    // ==========================
    // 1. MOSTRAR / OCULTAR QR
    // ==========================
    const qrToggleBtn = document.getElementById("toggleQrBtn");
    const qrContainer = document.getElementById("qrContainer");

    if (qrToggleBtn && qrContainer) {
        qrToggleBtn.addEventListener("click", () => {
            qrContainer.classList.toggle("d-none");
            qrToggleBtn.textContent = qrContainer.classList.contains("d-none")
                ? "Mostrar QR"
                : "Ocultar QR";
        });
    }

    // ==========================
    // 2. CONFIRMAR PARTICIPACIÓN (ADMIN) - botón AJAX
    // Selector esperado: .confirmar-participacion-btn[data-player-id="..."]
    // Endpoint esperado (ajustar si necesario): POST /participaciones/admin/confirmar/{playerId}
    // ==========================
    document.querySelectorAll(".confirmar-participacion-btn").forEach(button => {
        button.addEventListener("click", async (e) => {
            e.preventDefault();
            const playerId = button.dataset.playerId;
            if (!playerId) return console.warn("confirmar: falta data-player-id");

            if (!confirm("✅ Confirmar participación de este jugador?")) return;

            try {
                const resp = await fetchWithCsrf(`/participaciones/admin/confirmar/${playerId}`, {
                    method: "POST",
                    credentials: "same-origin"
                });
                if (resp.ok) {
                    showToast("✅ Participación confirmada");
                    setTimeout(() => location.reload(), 700);
                } else {
                    const text = await resp.text();
                    showToast("❌ Error al confirmar: " + (text || resp.status));
                    console.error("confirmar error", resp.status, text);
                }
            } catch (err) {
                console.error("Error confirmar:", err);
                showToast("❌ Error de red al confirmar");
            }
        });
    });

    // ==========================
    // 3. CANCELAR PARTICIPACIÓN (ADMIN) - botón AJAX
    // Selector esperado: .cancelar-participacion-btn[data-player-id="..."]
    // Endpoint esperado: DELETE /participaciones/admin/cancelar/{playerId}
    // ==========================
    document.querySelectorAll(".cancelar-participacion-btn").forEach(button => {
        button.addEventListener("click", async (e) => {
            e.preventDefault();
            const playerId = button.dataset.playerId;
            if (!playerId) return console.warn("cancelar: falta data-player-id");

            if (!confirm("⚠️ ¿Seguro que deseas cancelar la participación de este jugador?")) return;

            try {
                const resp = await fetchWithCsrf(`/participaciones/admin/cancelar/${playerId}`, {
                    method: "DELETE",
                    credentials: "same-origin"
                });
                if (resp.ok) {
                    showToast("🛑 Participación cancelada");
                    setTimeout(() => location.reload(), 700);
                } else {
                    const text = await resp.text();
                    showToast("❌ Error al cancelar: " + (text || resp.status));
                    console.error("cancelar error", resp.status, text);
                }
            } catch (err) {
                console.error("Error cancelar:", err);
                showToast("❌ Error de red al cancelar");
            }
        });
    });

    // ==========================
    // 4. REGISTRAR ESTADÍSTICAS (forms AJAX)
    // Selector esperado: .registrar-estadisticas-form
    // Endpoint esperado: POST /estadisticas/admin/registrar  (ajustar)
    // ==========================
    document.querySelectorAll(".registrar-estadisticas-form").forEach(form => {
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            const formData = new FormData(form);

            // Si tu endpoint espera JSON, convertimos:
            const obj = {};
            for (const [k, v] of formData.entries()) {
                // Si hay múltiples campos con mismo nombre, podrías querer agruparlos en arrays — ajustar según necesidad.
                obj[k] = v;
            }

            try {
                const resp = await fetchWithCsrf(form.getAttribute("action") || "/estadisticas/admin/registrar", {
                    method: "POST",
                    credentials: "same-origin",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(obj)
                });
                if (resp.ok) {
                    showToast("📊 Estadísticas registradas correctamente");
                    setTimeout(() => location.reload(), 600);
                } else {
                    const text = await resp.text();
                    showToast("❌ Error al registrar estadísticas: " + (text || resp.status));
                    console.error("estadisticas error", resp.status, text);
                }
            } catch (err) {
                console.error("Error estadisticas:", err);
                showToast("❌ Error de red al registrar estadísticas");
            }
        });
    });

    // ==========================
    // 5. BOTÓN DE PAGOS (ejemplo)
    // Si existe #pagarBtn, redirige — ajustar URL a la real
    // ==========================
    const pagarBtn = document.getElementById("pagarBtn");
    if (pagarBtn) {
        pagarBtn.addEventListener("click", () => {
            // Ajustar a tu pasarela
            window.location.href = "/web/player/payments";
        });
    }

    // ==========================
    // 6. TOAST UTILS (simple)
    // ==========================
    function showToast(message, timeout = 2500) {
        // simple fallback: alert si no existe contenedor
        if (!createToastContainer()) {
            alert(message);
            return;
        }
        const container = document.getElementById("toast-container-panel-admin");
        const el = document.createElement("div");
        el.className = "toast align-items-center text-bg-dark border-0 mb-2";
        el.setAttribute("role", "status");
        el.setAttribute("aria-live", "polite");
        el.innerHTML = `<div class="d-flex"><div class="toast-body">${message}</div>
                        <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>`;
        container.appendChild(el);
        const bsToast = new bootstrap.Toast(el, { delay: timeout });
        bsToast.show();
        el.addEventListener("hidden.bs.toast", () => el.remove());
    }

    function createToastContainer() {
        if (document.getElementById("toast-container-panel-admin")) return true;
        const container = document.createElement("div");
        container.id = "toast-container-panel-admin";
        container.style.position = "fixed";
        container.style.top = "1rem";
        container.style.right = "1rem";
        container.style.zIndex = "1060";
        document.body.appendChild(container);
        return true;
    }

}); // DOMContentLoaded
