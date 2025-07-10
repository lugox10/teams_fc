document.addEventListener('DOMContentLoaded', function () {
    const monkey = document.getElementById('monkey-face');
    const username = document.getElementById('username');
    const password = document.getElementById('password');

    if (!monkey || !username || !password) {
        console.error("🐵 Error: No se encontraron los elementos necesarios.");
        return;
    }

    const srcMira = monkey.dataset.srcMira;
    const srcTapa = monkey.dataset.srcTapa;

    console.log("✅ Script cargado. Ruta mira:", srcMira, "| tapa:", srcTapa);

    username.addEventListener('focus', () => {
        monkey.src = srcMira;
        monkey.style.transform = 'scale(1.05)';
    });

    password.addEventListener('focus', () => {
        monkey.src = srcTapa;

        // Efecto rebote divertido al taparse
        monkey.style.transition = 'transform 0.15s ease';
        monkey.style.transform = 'scale(1.1) rotate(5deg)';
        setTimeout(() => {
            monkey.style.transform = 'scale(1.05) rotate(3deg)';
        }, 150);
    });

    password.addEventListener('blur', () => {
        monkey.src = srcMira;
        monkey.style.transform = 'scale(1)';
    });

    // Parpadeo automático cada 6 segundos
    setInterval(() => {
        monkey.style.animation = 'blink 0.2s ease-in-out';
        setTimeout(() => {
            monkey.style.animation = ''; // quitar la animación para permitir repetirla
        }, 200);
    }, 6000);
});
