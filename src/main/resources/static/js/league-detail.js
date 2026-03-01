document.addEventListener('DOMContentLoaded', function() {
    // Animación de entrada para la tarjeta
    const card = document.querySelector('.league-card');
    if (card) {
        card.style.opacity = '0';
        card.style.transform = 'translateY(20px)';
        setTimeout(() => {
            card.style.transition = 'all 0.6s cubic-bezier(0.165, 0.84, 0.44, 1)';
            card.style.opacity = '1';
            card.style.transform = 'translateY(0)';
        }, 100);
    }

    // Efecto de parallax suave en el fondo (opcional)
    window.addEventListener('scroll', () => {
        const scrolled = window.pageYOffset;
        const bg = document.querySelector('.league-detail-section');
        if (bg) {
            bg.style.backgroundPositionY = (scrolled * 0.3) + 'px';
        }
    });
});