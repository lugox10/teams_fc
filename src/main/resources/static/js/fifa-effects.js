// FIFA Card Effects - Versión móvil amigable
class FifaCardEffects {
    constructor() {
        // Detectar si es móvil (pantalla < 768px o dispositivo táctil)
        this.isMobile = window.matchMedia('(max-width: 768px)').matches || 'ontouchstart' in window;

        if (!this.isMobile) {
            this.initCardEffects();
            this.initHoverEffects();
        }
        this.initProgressBars(); // Las barras de progreso son seguras
    }

    initCardEffects() {
        // Efecto ripple (solo para desktop)
        document.querySelectorAll('.fifa-card').forEach(card => {
            card.addEventListener('click', (e) => {
                const ripple = document.createElement('span');
                const rect = card.getBoundingClientRect();
                const size = Math.max(rect.width, rect.height);
                const x = e.clientX - rect.left - size / 2;
                const y = e.clientY - rect.top - size / 2;

                ripple.style.cssText = `
                    position: absolute;
                    border-radius: 50%;
                    background: rgba(255, 255, 255, 0.5);
                    transform: scale(0);
                    animation: ripple 0.6s linear;
                    width: ${size}px;
                    height: ${size}px;
                    top: ${y}px;
                    left: ${x}px;
                    pointer-events: none;
                `;

                card.style.position = 'relative';
                card.style.overflow = 'hidden';
                card.appendChild(ripple);

                setTimeout(() => ripple.remove(), 600);
            });
        });
    }

    initProgressBars() {
        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    const progressBar = entry.target;
                    const width = progressBar.getAttribute('data-width') || '100%';
                    setTimeout(() => {
                        progressBar.style.width = width;
                    }, 300);
                }
            });
        }, { threshold: 0.5 });

        document.querySelectorAll('.progress-bar-fifa').forEach(bar => {
            const originalWidth = bar.style.width;
            bar.style.width = '0%';
            bar.setAttribute('data-width', originalWidth);
            observer.observe(bar);
        });
    }

    initHoverEffects() {
        // Parallax effect solo en desktop
        document.querySelectorAll('.fifa-card').forEach(card => {
            card.addEventListener('mousemove', (e) => {
                const rect = card.getBoundingClientRect();
                const x = e.clientX - rect.left;
                const y = e.clientY - rect.top;

                const centerX = rect.width / 2;
                const centerY = rect.height / 2;

                const rotateY = (x - centerX) / 25;
                const rotateX = (centerY - y) / 25;

                card.style.transform = `
                    perspective(1000px)
                    rotateX(${rotateX}deg)
                    rotateY(${rotateY}deg)
                    translateY(-8px)
                `;
            });

            card.addEventListener('mouseleave', () => {
                card.style.transform = 'translateY(-8px)';
                setTimeout(() => {
                    card.style.transform = '';
                }, 300);
            });
        });
    }
}

// Inicializar cuando DOM esté listo
document.addEventListener('DOMContentLoaded', () => {
    new FifaCardEffects();
});

// Agregar CSS para ripple
const style = document.createElement('style');
style.textContent = `
    @keyframes ripple {
        to {
            transform: scale(4);
            opacity: 0;
        }
    }
`;
document.head.appendChild(style);

// ranking.js
// ranking.js
document.addEventListener('DOMContentLoaded', function() {
    const cards = document.querySelectorAll('.summary-card');
    const tables = {
        '#tablaPuntaje': document.getElementById('tablaPuntaje'),
        '#tablaGoleadores': document.getElementById('tablaGoleadores'),
        '#tablaAsistidores': document.getElementById('tablaAsistidores')
    };

    cards.forEach(card => {
        card.addEventListener('click', function(e) {
            const targetId = this.getAttribute('data-target');
            // Ocultar todas las tablas
            Object.values(tables).forEach(table => {
                if (table) table.classList.add('d-none');
            });
            // Quitar active de todas las cards
            cards.forEach(c => c.classList.remove('active'));
            // Mostrar la tabla correspondiente
            const targetTable = tables[targetId];
            if (targetTable) targetTable.classList.remove('d-none');
            // Marcar esta card como activa
            this.classList.add('active');
        });
    });
});

document.addEventListener('DOMContentLoaded', function() {
    const toggleBtn = document.getElementById('toggleLeaguesBtn');
    const leaguesSection = document.getElementById('leaguesSection');

    if (toggleBtn && leaguesSection) {
        // Estado inicial: colapsado
        leaguesSection.classList.add('collapsed');
        toggleBtn.setAttribute('aria-expanded', 'false');

        toggleBtn.addEventListener('click', function() {
            const isCollapsed = leaguesSection.classList.contains('collapsed');
            if (isCollapsed) {
                leaguesSection.classList.remove('collapsed');
                toggleBtn.setAttribute('aria-expanded', 'true');
            } else {
                leaguesSection.classList.add('collapsed');
                toggleBtn.setAttribute('aria-expanded', 'false');
            }
        });
    }
});