class LeagueModule {
    constructor() {
        this.container = document.getElementById('miembros-container');
        if (!this.container) return;

        this.sizeSelector = document.getElementById('sizeSelector');
        this.currentPage = 0;
        this.currentSize = 10;

        this.initSizeSelector();
        this.attachPaginationEvents();
        this.initFifaEffects();
        this.initProgressBars();
    }

    initSizeSelector() {
        if (!this.sizeSelector) return;
        this.sizeSelector.addEventListener('change', (e) => {
            const size = parseInt(e.target.value);
            this.loadPage(0, size);
        });
        this.currentSize = parseInt(this.sizeSelector.value) || 10;
    }

    attachPaginationEvents() {
        const links = this.container.querySelectorAll('.pagination a[data-page]');
        links.forEach(link => {
            link.addEventListener('click', (e) => {
                e.preventDefault();
                const page = link.getAttribute('data-page');
                if (page !== null && !link.closest('.disabled')) {
                    this.loadPage(parseInt(page), this.currentSize);
                }
            });
        });
    }

    loadPage(page, size) {
        if (size) this.currentSize = size;
        const url = `/teams-fc/web/league/mi-liga/miembros?page=${page}&size=${this.currentSize}`;

        fetch(url, {
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        })
            .then(response => {
                if (!response.ok) throw new Error('Error en la respuesta');
                return response.text();
            })
            .then(html => {
                this.container.innerHTML = html;
                // Reasignar referencias después de actualizar el DOM
                this.sizeSelector = document.getElementById('sizeSelector');
                this.initSizeSelector();
                this.attachPaginationEvents();
                // Opcional: actualizar la URL en la barra de direcciones
                window.history.pushState({}, '', `/teams-fc/web/league/mi-liga?page=${page}&size=${this.currentSize}`);
            })
            .catch(err => {
                console.error('Error cargando miembros:', err);
                this.container.innerHTML = '<div class="alert alert-danger">Error al cargar los miembros. Intenta de nuevo.</div>';
            });
    }

    // Efectos FIFA (opcional, pero ya los tienes)
    initFifaEffects() { /* ... */ }
    createRipple(e, card) { /* ... */ }
    parallaxEffect(e, card) { /* ... */ }
    resetParallax(card) { /* ... */ }
    initProgressBars() { /* ... */ }
}

document.addEventListener('DOMContentLoaded', () => {
    new LeagueModule();
});

// Añadir keyframes si no existen
if (!document.querySelector('#ripple-style')) {
    const style = document.createElement('style');
    style.id = 'ripple-style';
    style.textContent = `
        @keyframes ripple {
            to { transform: scale(4); opacity: 0; }
        }
    `;
    document.head.appendChild(style);
}