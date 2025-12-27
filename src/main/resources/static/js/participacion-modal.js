document.addEventListener('DOMContentLoaded', function () {
    const modalEl = document.getElementById('confirmarModal');
    const posicionSelect = document.getElementById('posicionSelect');

    // CSRF (si lo necesitas para AJAX)
    const csrfMeta = document.querySelector('meta[name="_csrf"]');
    const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
    const csrfToken = csrfMeta ? csrfMeta.getAttribute('content') : null;
    const csrfHeader = csrfHeaderMeta ? csrfHeaderMeta.getAttribute('content') : 'X-CSRF-TOKEN';

    async function fetchJson(url, opts={}) {
        opts.headers = Object.assign({}, opts.headers || {}, { 'Accept': 'application/json' });
        if (csrfToken) opts.headers[csrfHeader] = csrfToken;
        const res = await fetch(url, opts);
        if (!res.ok) {
            const txt = await res.text().catch(()=>null);
            const err = new Error(txt || res.statusText || 'Error');
            err.status = res.status;
            err.body = txt;
            throw err;
        }
        return res.json();
    }

    async function refreshPosiciones() {
        try {
            const posiciones = await fetchJson('/api/user/participacion/posicionesDisponibles'); // coincide con el GET que agregamos
            // limpiar select (conserva la opción placeholder)
            while (posicionSelect.options.length > 1) posicionSelect.remove(1);
            posiciones.forEach(p => {
                const opt = document.createElement('option');
                opt.value = p.posicion;
                opt.textContent = p.posicion + ` (${p.disponibles} disponibles)`;
                if (p.disponibles <= 0) {
                    opt.disabled = true;
                    opt.textContent += ' — AGOTADO';
                }
                posicionSelect.appendChild(opt);
            });
        } catch (err) {
            console.error('Error cargando posiciones', err);
            // fallback: mostrar mensaje en modal
            const msg = document.getElementById('formMessage');
            if (msg) {
                msg.innerHTML = '<div class="alert alert-warning">No se pudo cargar disponibilidad. Intentá de nuevo.</div>';
            }
        }
    }

    // cuando se abre el modal actualizamos disponibilidad
    if (modalEl) {
        modalEl.addEventListener('show.bs.modal', function () {
            refreshPosiciones();
        });
    }

    // intercept submit: enviamos por AJAX para manejar errores sin recargar
    const form = document.getElementById('confirmarForm');
    if (form) {
        form.addEventListener('submit', async function (ev) {
            ev.preventDefault();
            const selected = posicionSelect.value;
            if (!selected) {
                const msg = document.getElementById('formMessage');
                if (msg) msg.innerHTML = '<div class="alert alert-danger">Elegí una posición válida.</div>';
                return;
            }
            try {
                const body = { posicion: selected };
                const dto = await fetchJson('/api/user/participacion/confirmar', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(body)
                });
                // éxito
                const modal = bootstrap.Modal.getInstance(modalEl);
                modal.hide();
                // mostrar toast sencillo
                const container = document.getElementById('toastContainer');
                if (container) {
                    const el = document.createElement('div');
                    el.className = 'toast align-items-center text-bg-success border-0';
                    el.setAttribute('role','alert');
                    el.innerHTML = `<div class="d-flex"><div class="toast-body">Confirmado. ¡Te esperamos!</div><button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>`;
                    container.appendChild(el);
                    new bootstrap.Toast(el).show();
                    setTimeout(()=>el.remove(),4000);
                }
                // opcional: recargar zona de confirmados o página
                setTimeout(()=> location.reload(), 800);
            } catch (err) {
                console.error(err);
                const msg = document.getElementById('formMessage');
                if (err.status === 409 || err.status === 400 || err.status === 403) {
                    const text = err.body || err.message || 'La posición no está disponible';
                    if (msg) msg.innerHTML = `<div class="alert alert-warning">${text}</div>`;
                } else {
                    if (msg) msg.innerHTML = `<div class="alert alert-danger">Error interno. Intentá de nuevo.</div>`;
                }
                // refrescar disponibilidad por si cambió
                refreshPosiciones();
            }
        });
    }
});
