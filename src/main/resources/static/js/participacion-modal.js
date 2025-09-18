// Asegurarse de que el DOM esté completamente cargado antes de ejecutar el script
// nombre de esta archivo: participacion-modal.js
document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('confirmarForm');
  if (!form) {
    console.warn('No se encontró el formulario confirmarForm');
    return; // Salimos si no existe para evitar errores
  }
  const select = form.querySelector('select');
  const formMessage = document.getElementById('formMessage');

  form.addEventListener('submit', function(event) {
    event.preventDefault();
    formMessage.innerHTML = ''; // limpio mensajes previos

    if (!select.value) {
      select.classList.add('is-invalid');
      formMessage.innerHTML = `<div class="alert alert-danger">Por favor, elegí una posición válida.</div>`;
      return;
    } else {
      select.classList.remove('is-invalid');
    }

    form.submit();
  });
});
