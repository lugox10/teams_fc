// panel-admin.js - Versión final (completa, segura y compatible)
document.addEventListener('DOMContentLoaded', function () {
    console.log('🚀 panel-admin.js cargado (versión completa)');

    // ---- Helpers ----
    function getContextPath() {
        const path = window.location.pathname;
        const contextEnd = path.indexOf('/', 1);
        if (contextEnd > 0) return path.substring(0, contextEnd);
        return '';
    }
    const contextPath = getContextPath();

    function showToast(message, duration = 3000) {
        let container = document.getElementById('toast-container-panel');
        if (!container) {
            container = document.createElement('div');
            container.id = 'toast-container-panel';
            container.style.position = 'fixed';
            container.style.top = '18px';
            container.style.right = '18px';
            container.style.zIndex = '11000';
            document.body.appendChild(container);
        }
        const toast = document.createElement('div');
        toast.className = 'toast show';
        const isError = message.includes('❌');
        toast.style.cssText = `
            min-width: 220px;
            max-width: 420px;
            color: #fff;
            background: ${isError ? '#dc3545' : '#28a745'};
            padding: 10px 14px;
            border-radius: 6px;
            box-shadow: 0 6px 18px rgba(0,0,0,0.15);
            margin-bottom: 8px;
        `;
        toast.innerHTML = `<div style="display:flex;justify-content:space-between;align-items:center;"><div style="flex:1">${message}</div><button class="btn-close btn-close-white" style="margin-left:10px"></button></div>`;
        container.appendChild(toast);
        toast.querySelector('.btn-close')?.addEventListener('click', () => toast.remove());
        setTimeout(() => toast.remove(), duration);
    }

    function closeModalSafely(modalEl) {
        if (!modalEl) return;
        try {
            const modalInstance = bootstrap.Modal.getInstance(modalEl);
            if (modalInstance) modalInstance.hide();
            // fallback cleanup
            modalEl.classList.remove('show');
            modalEl.style.display = 'none';
            document.querySelectorAll('.modal-backdrop').forEach(b => b.remove());
            document.body.classList.remove('modal-open');
            document.body.style.removeProperty('overflow');
            document.body.style.removeProperty('padding-right');
        } catch (err) {
            console.warn('closeModalSafely fallback error', err);
        }
    }

    // ---- Elementos del DOM ----
    const paymentModal = document.getElementById('modalPaymentProof');
    const modalImage = document.getElementById('pp-image');
    const modalUsername = document.getElementById('pp-username');
    const modalDate = document.getElementById('pp-date');
    const confirmForm = document.getElementById('confirmPaymentForm');
    const imageLoading = document.getElementById('image-loading');
    const imageLoaded = document.getElementById('image-loaded');
    const noImage = document.getElementById('no-image');

    if (!paymentModal) {
        console.warn('⚠️ modalPaymentProof no encontrado — omitiendo lógica modal.');
        return;
    }

    // ---- show.bs.modal: poblar datos desde el botón que abrió el modal (relatedTarget) ----
    paymentModal.addEventListener('show.bs.modal', function (event) {
        try {
            const trigger = event.relatedTarget; // botón que disparó el modal
            if (!trigger) {
                console.warn('show.bs.modal sin relatedTarget (trigger desconocido).');
                return;
            }

            const username = trigger.getAttribute('data-username') || '--';
            const imgPath = trigger.getAttribute('data-img') || null;
            const date = trigger.getAttribute('data-date') || '--';
            const matchId = trigger.getAttribute('data-match-id') || '';

            // Poner textos
            if (modalUsername) modalUsername.textContent = username;
            if (modalDate) modalDate.textContent = date;

            // Configurar action del form confirm (si existe)
            if (confirmForm) {
                const action = `${contextPath || ''}/web/payments/admin/${matchId}/player/confirmar`;
                confirmForm.action = action;
                const usernameInput = confirmForm.querySelector("input[name='username']");
                if (usernameInput) usernameInput.value = username;
            }

            // Reset visual states
            imageLoading?.classList.add('d-none');
            imageLoaded?.classList.add('d-none');
            noImage?.classList.add('d-none');

            // Cargar imagen si existe
            if (imgPath && modalImage) {
                // construir ruta completa
                let fullImagePath = imgPath;
                if (!fullImagePath.startsWith('/') && !fullImagePath.startsWith('http')) {
                    fullImagePath = '/uploads/' + fullImagePath;
                }
                if (contextPath && fullImagePath.startsWith('/') && !fullImagePath.startsWith(contextPath)) {
                    fullImagePath = contextPath + fullImagePath;
                }

                // mostrar loader
                imageLoading?.classList.remove('d-none');

                // set handlers
                modalImage.onload = function () {
                    imageLoading?.classList.add('d-none');
                    imageLoaded?.classList.remove('d-none');
                    noImage?.classList.add('d-none');
                    console.log('✅ Imagen cargada:', fullImagePath);
                };
                modalImage.onerror = function () {
                    imageLoading?.classList.add('d-none');
                    imageLoaded?.classList.add('d-none');
                    noImage?.classList.remove('d-none');
                    console.error('❌ Error cargando imagen:', fullImagePath);
                };

                // asignar src (dispara onload/onerror)
                modalImage.src = fullImagePath;
                modalImage.alt = `Comprobante de ${username}`;
            } else {
                // no hay imagen
                imageLoading?.classList.add('d-none');
                imageLoaded?.classList.add('d-none');
                noImage?.classList.remove('d-none');
                if (modalImage) modalImage.src = '';
                if (modalImage) modalImage.alt = 'Sin comprobante';
            }
        } catch (err) {
            console.error('❌ Error en show.bs.modal:', err);
        }
    });

    // ---- hidden.bs.modal: limpieza completa y segura ----
    paymentModal.addEventListener('hidden.bs.modal', function () {
        try {
            console.log('🟡 modalPaymentProof hidden - limpiando estado');
            if (modalImage) {
                modalImage.src = '';
                modalImage.onload = null;
                modalImage.onerror = null;
            }
            if (modalUsername) modalUsername.textContent = '--';
            if (modalDate) modalDate.textContent = '--';
            if (confirmForm) {
                confirmForm.reset();
                const usernameInput = confirmForm.querySelector("input[name='username']");
                if (usernameInput) usernameInput.value = '';
                confirmForm.action = '';
            }
            imageLoading?.classList.add('d-none');
            imageLoaded?.classList.add('d-none');
            noImage?.classList.add('d-none');
            document.querySelectorAll('.modal-backdrop').forEach(b => b.remove());
            document.body.classList.remove('modal-open');
            document.body.style.removeProperty('overflow');
            document.body.style.removeProperty('padding-right');
        } catch (err) {
            console.error('❌ Error limpiando modal:', err);
        }
    });

    // ---- Envío del formulario de confirmación (AJAX) ----
    if (confirmForm) {
        confirmForm.addEventListener('submit', function (e) {
            e.preventDefault();

            const submitBtn = confirmForm.querySelector('button[type="submit"]');
            const originalHtml = submitBtn ? submitBtn.innerHTML : null;

            const formData = new FormData(confirmForm);
            const action = confirmForm.action;
            if (!action) {
                showToast('❌ Acción inválida. Recarga la página e intenta de nuevo.', 4000);
                return;
            }
            const username = formData.get('username') || '';
            if (!username) {
                showToast('❌ No se encontró username del jugador.', 3000);
                return;
            }

            // UI bloqueo
            if (submitBtn) {
                submitBtn.disabled = true;
                submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Confirmando...';
            }

            // Enviar como application/x-www-form-urlencoded (backend espera formulario)
            const body = new URLSearchParams();
            for (const pair of formData.entries()) {
                body.append(pair[0], pair[1]);
            }

            fetch(action, {
                method: 'POST',
                credentials: 'same-origin',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    'X-Requested-With': 'XMLHttpRequest'
                },
                body: body.toString()
            })
            .then(resp => {
                if (submitBtn) {
                    submitBtn.disabled = false;
                    if (originalHtml) submitBtn.innerHTML = originalHtml;
                }
                if (resp.ok) {
                    showToast('✅ Pago confirmado correctamente', 1800);
                    // cerrar modal y recargar para refrescar tabla
                    closeModalSafely(paymentModal);
                    setTimeout(() => window.location.reload(), 900);
                } else {
                    return resp.text().then(text => {
                        console.error('Respuesta error:', resp.status, text);
                        showToast('❌ Error al confirmar: ' + (text || resp.status), 4000);
                    });
                }
            })
            .catch(err => {
                console.error('❌ Fetch confirm error:', err);
                if (submitBtn) {
                    submitBtn.disabled = false;
                    if (originalHtml) submitBtn.innerHTML = originalHtml;
                }
                showToast('❌ Error de red al confirmar. Reintenta.', 4000);
            });
        });
    } else {
        console.warn('⚠️ confirmPaymentForm no encontrado — no se manejarán confirmaciones AJAX');
    }

    // ---- Compatibilidad: si por algún motivo hay botones sin data-bs-toggle (fallback) ----
    // Esto permite que botones que no usan data-bs-toggle aún funcionen (menos recomendado).
    document.body.addEventListener('click', function (ev) {
        const btn = ev.target.closest('.btn-ver-comprobante');
        if (!btn) return;
        // Si el botón ya usa bootstrap (data-bs-toggle), no hacemos nada: bootstrap disparará show.bs.modal
        const hasToggle = btn.getAttribute('data-bs-toggle');
        if (hasToggle) return;
        // Si no tiene data-bs-toggle, prevenimos navegación y abrimos modal manualmente (poblamos datos y mostramos)
        ev.preventDefault();
        ev.stopPropagation();

        // construir un evento fake similar a show.bs.modal.relatedTarget
        const username = btn.getAttribute('data-username') || '--';
        const imgPath = btn.getAttribute('data-img') || null;
        const date = btn.getAttribute('data-date') || '--';
        const matchId = btn.getAttribute('data-match-id') || '';

        // Poblar manualmente (reusar lógica)
        if (modalUsername) modalUsername.textContent = username;
        if (modalDate) modalDate.textContent = date;
        if (confirmForm) {
            const action = `${contextPath || ''}/web/payments/admin/${matchId}/player/confirmar`;
            confirmForm.action = action;
            const usernameInput = confirmForm.querySelector("input[name='username']");
            if (usernameInput) usernameInput.value = username;
        }

        // cargar imagen (igual que en show.bs.modal)
        imageLoading?.classList.remove('d-none');
        imageLoaded?.classList.add('d-none');
        noImage?.classList.add('d-none');

        if (imgPath && modalImage) {
            let fullImagePath = imgPath;
            if (!fullImagePath.startsWith('/') && !fullImagePath.startsWith('http')) fullImagePath = '/uploads/' + fullImagePath;
            if (contextPath && fullImagePath.startsWith('/') && !fullImagePath.startsWith(contextPath)) fullImagePath = contextPath + fullImagePath;

            modalImage.onload = function () {
                imageLoading?.classList.add('d-none');
                imageLoaded?.classList.remove('d-none');
            };
            modalImage.onerror = function () {
                imageLoading?.classList.add('d-none');
                imageLoaded?.classList.add('d-none');
                noImage?.classList.remove('d-none');
            };
            modalImage.src = fullImagePath;
            modalImage.alt = `Comprobante de ${username}`;
        } else {
            imageLoading?.classList.add('d-none');
            imageLoaded?.classList.add('d-none');
            noImage?.classList.remove('d-none');
            if (modalImage) modalImage.src = '';
        }

        // abrir modal manualmente con bootstrap API
        try {
            const bsModal = new bootstrap.Modal(paymentModal, { backdrop: true, keyboard: true, focus: true });
            bsModal.show();
        } catch (err) {
            console.error('❌ Error abriendo modal manual:', err);
        }
    });

    console.log('✅ panel-admin.js inicializado correctamente (archivo completo)');
});
