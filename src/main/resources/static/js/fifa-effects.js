// FIFA Card Effects
class FifaCardEffects {
    constructor() {
        this.initCardEffects();
        this.initProgressBars();
        this.initHoverEffects();
    }

    initCardEffects() {
        // Add ripple effect to cards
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
        // Animate progress bars on scroll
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
        // Parallax effect on hover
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

// Initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', () => {
    new FifaCardEffects();
});

// Add CSS for ripple animation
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