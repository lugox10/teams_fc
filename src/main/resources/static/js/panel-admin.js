// panel-admin.js - Versión solo visual (sin confirmación)
document.addEventListener('DOMContentLoaded', function () {
    console.log('🚀 panel-admin.js cargado (solo visual)');

    function getContextPath() {
        const path = window.location.pathname;
        const contextEnd = path.indexOf('/', 1);
        if (contextEnd > 0) return path.substring(0, contextEnd);
        return '';
    }

    const contextPath = getContextPath();

    function closeModalSafely(modalEl) {
        if (!modalEl) return;
        try {
            const modalInstance = bootstrap.Modal.getInstance(modalEl);
            if (modalInstance) modalInstance.hide();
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

    const paymentModal = document.getElementById('modalPaymentProof');
    const modalImage = document.getElementById('pp-image');
    const modalUsername = document.getElementById('pp-username');
    const modalDate = document.getElementById('pp-date');
    const imageLoading = document.getElementById('image-loading');
    const imageLoaded = document.getElementById('image-loaded');
    const noImage = document.getElementById('no-image');

    if (!paymentModal) {
        console.warn('⚠️ modalPaymentProof no encontrado — omitiendo lógica modal.');
        return;
    }

    // ---- show.bs.modal ----
    paymentModal.addEventListener('show.bs.modal', function (event) {
        try {
            const trigger = event.relatedTarget;
            if (!trigger) {
                console.warn('show.bs.modal sin relatedTarget.');
                return;
            }

            const username = trigger.getAttribute('data-username') || '--';
            const imgPath = trigger.getAttribute('data-img') || '';
            const date = trigger.getAttribute('data-date') || '--';

            console.log('DEBUG BTN DATA:', { username, imgPath, date });

            if (modalUsername) modalUsername.textContent = username;
            if (modalDate) modalDate.textContent = date;

            imageLoading?.classList.add('d-none');
            imageLoaded?.classList.add('d-none');
            noImage?.classList.add('d-none');

            const fullImagePath = imgPath && imgPath.trim() !== '' ? imgPath : '';

            if (fullImagePath && modalImage) {
                imageLoading?.classList.remove('d-none');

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

                modalImage.src = fullImagePath;
                modalImage.alt = `Comprobante de ${username}`;
            } else {
                imageLoading?.classList.add('d-none');
                imageLoaded?.classList.add('d-none');
                noImage?.classList.remove('d-none');
                if (modalImage) {
                    modalImage.src = '';
                    modalImage.alt = 'Sin comprobante';
                }
            }
        } catch (err) {
            console.error('❌ Error en show.bs.modal:', err);
        }
    });

    // ---- hidden.bs.modal ----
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

    // ---- Fallback para botones sin data-bs-toggle ----
    document.body.addEventListener('click', function (ev) {
        const btn = ev.target.closest('.btn-ver-comprobante');
        if (!btn) return;

        const hasToggle = btn.getAttribute('data-bs-toggle');
        if (hasToggle) return;

        ev.preventDefault();
        ev.stopPropagation();

        const username = btn.getAttribute('data-username') || '--';
        const imgPath = btn.getAttribute('data-img') || '';
        const date = btn.getAttribute('data-date') || '--';

        if (modalUsername) modalUsername.textContent = username;
        if (modalDate) modalDate.textContent = date;

        imageLoading?.classList.add('d-none');
        imageLoaded?.classList.add('d-none');
        noImage?.classList.add('d-none');

        const fullImagePath = imgPath && imgPath.trim() !== '' ? imgPath : '';

        if (fullImagePath && modalImage) {
            imageLoading?.classList.remove('d-none');
            modalImage.onload = function () {
                imageLoading?.classList.add('d-none');
                imageLoaded?.classList.remove('d-none');
                noImage?.classList.add('d-none');
                console.log('✅ Imagen cargada (fallback):', fullImagePath);
            };
            modalImage.onerror = function () {
                imageLoading?.classList.add('d-none');
                imageLoaded?.classList.add('d-none');
                noImage?.classList.remove('d-none');
                console.error('❌ Error cargando imagen (fallback):', fullImagePath);
            };
            modalImage.src = fullImagePath;
            modalImage.alt = `Comprobante de ${username}`;
        } else {
            imageLoading?.classList.add('d-none');
            imageLoaded?.classList.add('d-none');
            noImage?.classList.remove('d-none');
            if (modalImage) modalImage.src = '';
        }

        try {
            const bsModal = new bootstrap.Modal(paymentModal, {
                backdrop: true,
                keyboard: true,
                focus: true
            });
            bsModal.show();
        } catch (err) {
            console.error('❌ Error abriendo modal manual:', err);
        }
    });

    console.log('✅ panel-admin.js (solo visual) inicializado correctamente');
});