// Rebote iconos icon-bounce.js
document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.icon-btn').forEach(icon => {
        icon.addEventListener('mouseenter', () => icon.classList.add('animate-bounce'));
        icon.addEventListener('animationend', () => icon.classList.remove('animate-bounce'));
    });
});
