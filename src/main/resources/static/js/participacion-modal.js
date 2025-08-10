document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('confirmarForm');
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

    // Aquí podés agregar fetch para enviar el formulario con AJAX si querés
    // Pero por simplicidad, solo enviamos el form normal:

    form.submit();
  });
});
