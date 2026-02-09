// js/toasts.js
document.addEventListener('DOMContentLoaded', function() {
    // Toast fijo arriba-centrado
    const toastEl = document.getElementById('globalToast');
    
    if (toastEl) {
        // Configurar toast de Bootstrap
        const toast = new bootstrap.Toast(toastEl, {
            autohide: true,
            delay: 5000, // 5 segundos visibles
            animation: true
        });
        
        // Mostrar automáticamente
        toast.show();
        
        // Opcional: Sonido de notificación
        if (toastEl.classList.contains('bg-success')) {
            playSuccessSound();
        } else if (toastEl.classList.contains('bg-danger')) {
            playErrorSound();
        }
    }
    
    // Función para sonidos opcionales
    function playSuccessSound() {
        try {
            const audio = new Audio('/sounds/success.mp3');
            audio.volume = 0.3;
            audio.play().catch(e => console.log("Audio no disponible"));
        } catch (e) {}
    }
    
    function playErrorSound() {
        try {
            const audio = new Audio('/sounds/error.mp3');
            audio.volume = 0.2;
            audio.play().catch(e => console.log("Audio no disponible"));
        } catch (e) {}
    }
    
    // Opcional: Auto-ocultar después de 8 segundos máximo
    setTimeout(() => {
        if (toastEl && document.body.contains(toastEl)) {
            const toastInstance = bootstrap.Toast.getInstance(toastEl);
            if (toastInstance) toastInstance.hide();
        }
    }, 8000);
});
// Inicializar toasts automáticamente
document.addEventListener('DOMContentLoaded', function() {
    const toastEl = document.getElementById('globalToast');

    if (toastEl) {
        try {
            const toast = new bootstrap.Toast(toastEl, {
                autohide: true,
                delay: 5000,
                animation: true
            });
            toast.show();
        } catch (error) {
            console.warn('Error inicializando toast:', error);
        }
    }
});