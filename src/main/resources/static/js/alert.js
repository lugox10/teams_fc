document.addEventListener("DOMContentLoaded", () => {
    const alert = document.querySelector(".alert");
    if (!alert) return;

    // transición suave
    alert.style.transition = "opacity 0.5s ease";

    // fade out
    setTimeout(() => {
        alert.style.opacity = "0";
    }, 4500);

    // remover del DOM
    setTimeout(() => {
        alert.remove();
    }, 5000);
});
