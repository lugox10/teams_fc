// Efecto glow en botones btn-glow.js
document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.btn-glow').forEach(btn => {
        btn.addEventListener('mouseenter', () => btn.classList.add('btn-glow-active'));
        btn.addEventListener('mouseleave', () => btn.classList.remove('btn-glow-active'));
    });
});
