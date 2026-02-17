
<script>
document.addEventListener("DOMContentLoaded", () => {

  const btn = document.getElementById("btnGuardarParcial");
  const form = document.getElementById("form-estadisticas");

  if (!btn || !form) {
    console.error("❌ Botón o formulario no encontrado");
    return;
  }

  btn.addEventListener("click", async () => {
    console.log("🟢 click detectado");

    const data = new FormData(form);
    data.set("accion", "guardar");

    try {
      const res = await fetch(form.action, {
        method: "POST",
        body: data,
        headers: {
          "X-Requested-With": "XMLHttpRequest"
        }
      });

      if (!res.ok) throw new Error("Error HTTP");

      console.log("✅ guardado OK");
      mostrarToast("✅ Estadísticas guardadas", "info");

    } catch (e) {
      console.error(e);
      mostrarToast("❌ Error al guardar", "danger");
    }
  });
});
</script>
