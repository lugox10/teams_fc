document.addEventListener('DOMContentLoaded', function () {
    // CSRF
    const csrfMeta = document.querySelector('meta[name="_csrf"]');
    const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
    const csrfToken = csrfMeta ? csrfMeta.getAttribute('content') : null;
    const csrfHeader = csrfHeaderMeta ? csrfHeaderMeta.getAttribute('content') : 'X-CSRF-TOKEN';

    function fetchWithCsrf(url, options = {}) {
        options.headers = Object.assign({}, options.headers || {}, { [csrfHeader]: csrfToken, 'Accept': 'application/json' });
        return fetch(url, options).then(async resp => {
            if (!resp.ok) {
                const text = await resp.text().catch(() => null);
                const err = new Error(text || resp.statusText || 'Error');
                err.status = resp.status;
                throw err;
            }
            const ct = resp.headers.get('content-type') || '';
            if (ct.includes('application/json')) return resp.json();
            return resp;
        });
    }

    // elementos
    const elA = document.getElementById('team-A');
    const elB = document.getElementById('team-B');

    function refreshCounts() {
        const a = document.querySelectorAll('#team-A > li').length;
        const b = document.querySelectorAll('#team-B > li').length;
        const elAcount = document.getElementById('count-A');
        const elBcount = document.getElementById('count-B');
        if (elAcount) elAcount.textContent = a;
        if (elBcount) elBcount.textContent = b;
    }

    function showToast(message, type='info') {
        const container = document.getElementById('toastContainer');
        const toastEl = document.createElement('div');
        toastEl.className = `toast align-items-center text-bg-${type} border-0`;
        toastEl.setAttribute('role','alert');
        toastEl.innerHTML = `<div class="d-flex"><div class="toast-body">${message}</div><button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>`;
        container.appendChild(toastEl);
        const bsToast = new bootstrap.Toast(toastEl);
        bsToast.show();
        setTimeout(()=> { try{ bsToast.hide(); }catch(e){}; toastEl.remove(); }, 4000);
    }

    // handle drop (Sortable) -> llamar endpoint PUT
    async function handleDrop(evt) {
        try {
            const li = evt.item;
            const participationId = li.getAttribute('data-participation-id');
            const targetList = evt.to;
            const nuevoEquipoId = targetList.dataset.teamId;
            if (!participationId || !nuevoEquipoId) {
                showToast('Falta información al mover', 'warning');
                return;
            }

            const url = `/web/adminHome/admin/api/participaciones/${participationId}/change-team?nuevoEquipoId=${nuevoEquipoId}`;
            const dto = await fetchWithCsrf(url, { method: 'PUT' });

            if (dto && dto.equipoId) {
                li.setAttribute('data-equipo-id', dto.equipoId);
                if (dto.posicionDeJuego) li.setAttribute('data-pos', dto.posicionDeJuego);
            }

            refreshCounts();
            showToast('Jugador movido correctamente', 'success');
        } catch (err) {
            console.error(err);
            showToast('Error moviendo jugador', 'danger');
            refreshCounts();
        }
    }

    // init Sortable si está disponible
    if (elA && elB && typeof Sortable !== 'undefined') {
        new Sortable(elA, {
            group: 'shared-teams',
            animation: 150,
            onAdd: function (evt) { handleDrop(evt); }
        });
        new Sortable(elB, {
            group: 'shared-teams',
            animation: 150,
            onAdd: function (evt) { handleDrop(evt); }
        });
    }

    // ajax-change-team buttons
    document.querySelectorAll('.ajax-change-team').forEach(btn => {
        btn.addEventListener('click', async function (e) {
            const pid = this.dataset.participationId;
            const targetTeamId = this.dataset.targetTeamId;
            if (!pid || !targetTeamId) return showToast('Falta info', 'warning');
            try {
                const url = `/web/adminHome/admin/api/participaciones/${pid}/change-team?nuevoEquipoId=${targetTeamId}`;
                const dto = await fetchWithCsrf(url, { method: 'PUT' });
                // mover li al target (buscar ul[data-team-id=...])
                const li = document.querySelector(`li[data-participation-id='${pid}']`);
                let targetList = null;
                if (dto && dto.equipoId != null) {
                    targetList = document.querySelector(`ul[data-team-id='${dto.equipoId}']`);
                }
                if (!targetList) {
                    targetList = document.querySelector(`ul[data-team-id='${targetTeamId}']`);
                }
                if (li && targetList) targetList.appendChild(li);
                refreshCounts();
                showToast('Jugador movido (AJAX)', 'success');
            } catch (err) {
                console.error(err);
                showToast('Error al mover (AJAX)', 'danger');
            }
        });
    });

    // position selects -> PUT change-position
    document.querySelectorAll('select.position-select').forEach(sel => {
        sel.addEventListener('change', async function () {
            const pid = this.dataset.participationId;
            const nuevaPos = this.value;
            if (!pid || !nuevaPos) return;
            try {
                const url = `/web/adminHome/admin/api/participaciones/${pid}/change-position?nuevaPosicion=${encodeURIComponent(nuevaPos)}`;
                const dto = await fetchWithCsrf(url, { method: 'PUT' });
                // actualizar label en li
                const li = document.querySelector(`li[data-participation-id='${pid}']`);
                if (li) {
                    const lbl = li.querySelector('.pos-label');
                    if (lbl) lbl.textContent = (dto && dto.posicionDeJuego) ? dto.posicionDeJuego : nuevaPos;
                    li.setAttribute('data-pos', (dto && dto.posicionDeJuego) ? dto.posicionDeJuego : nuevaPos);
                }
                showToast('Posición actualizada', 'success');
            } catch (err) {
                console.error(err);
                showToast('Error actualizando posición', 'danger');
            }
        });
    });

    // preselect selects y refresh
    document.querySelectorAll('li[data-participation-id]').forEach(li => {
        const pid = li.getAttribute('data-participation-id');
        const pos = li.getAttribute('data-pos');
        if (pos) {
            const sel = document.querySelector(`select.position-select[data-participation-id='${pid}']`);
            if (sel) sel.value = pos;
        }
    });

    refreshCounts();
});
