function mostrarToast(mensaje, tipo = 'success') {
    const toastBody = document.getElementById('toastBody');
    const toastEl = document.getElementById('liveToast');
    const toast = new bootstrap.Toast(toastEl);

    // Clases según tipo
    const tipos = {
        success: 'text-bg-success',
        error: 'text-bg-danger',
        info: 'text-bg-info',
        warning: 'text-bg-warning'
    };

    // Limpiar clases anteriores
    toastEl.className = 'toast align-items-center border-0';
    toastEl.classList.add(tipos[tipo] || 'text-bg-success');

    toastBody.textContent = mensaje;
    toast.show();
}
