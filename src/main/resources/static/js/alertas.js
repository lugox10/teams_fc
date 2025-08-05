    // alertas.js
    document.addEventListener("DOMContentLoaded", () => {
      setTimeout(() => {
        const alertSuccess = document.querySelector(".alert-success");
        const alertDanger = document.querySelector(".alert-danger");

        if (alertSuccess) alertSuccess.remove();
        if (alertDanger) alertDanger.remove();
      }, 5000); // ⏱️ Oculta las alertas después de 5 segundos
    });
