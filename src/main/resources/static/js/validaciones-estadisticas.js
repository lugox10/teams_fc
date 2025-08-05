
export function validarEstadisticas() {
    const rows = document.querySelectorAll("#form-estadisticas tbody tr");
    let totalGoles = 0;
    let totalAsistencias = 0;
    let advertencias = [];
    const alertaEstadisticas = document.getElementById("alerta-estadisticas");

    rows.forEach((row, index) => {
        const goles = parseInt(row.querySelector("input[name*='goles']").value) || 0;
        const asistencias = parseInt(row.querySelector("input[name*='asistencias']").value) || 0;
        const nombreJugador = row.querySelector("td:first-child").textContent.trim();

        totalGoles += goles;
        totalAsistencias += asistencias;

        if (goles > 0 && asistencias > 0 && goles === asistencias) {
            advertencias.push(`❌ El jugador <strong>${nombreJugador}</strong> no puede haberse autoasistido ${goles} veces.`);
        }
    });

    if (totalAsistencias > totalGoles) {
        advertencias.push(`❌ Hay más asistencias (${totalAsistencias}) que goles (${totalGoles}).`);
    }

    if (totalGoles > 0 && totalAsistencias === 0) {
        advertencias.push(`⚠️ Hay goles pero ninguna asistencia. ¿Son todos de penal?`);
    }

    if (totalGoles === 0 && totalAsistencias > 0) {
        advertencias.push(`❌ Hay asistencias pero ningún gol. Eso no es coherente.`);
    }

    if (advertencias.length > 0) {
        alertaEstadisticas.classList.remove("d-none");
        alertaEstadisticas.innerHTML = advertencias.map(msg => `<div>${msg}</div>`).join("");
        return false;
    }

    alertaEstadisticas.classList.add("d-none");
    alertaEstadisticas.innerHTML = "";
    return true;
}
