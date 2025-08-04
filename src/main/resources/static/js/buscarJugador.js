document.addEventListener('DOMContentLoaded', function () {
    const jugadores = window.jugadores || [];
    const input = document.getElementById('buscarJugador');
    const sugerenciasDiv = document.getElementById('sugerencias');

    input.addEventListener('input', function () {
        const query = this.value.toLowerCase();
        sugerenciasDiv.innerHTML = '';

        if (query.length === 0) return;

        jugadores
            .filter(j => j.userName.toLowerCase().includes(query)
                      || j.name.toLowerCase().includes(query)
                      || j.lastName.toLowerCase().includes(query))
            .slice(0, 10)
            .forEach(j => {
                const div = document.createElement('div');
                div.textContent = `${j.name} ${j.lastName} (@${j.userName})`;
                div.addEventListener('click', () => {
                    input.value = j.userName;
                    sugerenciasDiv.innerHTML = '';
                });
                sugerenciasDiv.appendChild(div);
            });
    });

    document.addEventListener('click', function (e) {
        if (!sugerenciasDiv.contains(e.target)) {
            sugerenciasDiv.innerHTML = '';
        }
    });
});
