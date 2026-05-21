/**
 * Búsqueda de ligas con resaltado de las coincidencias
 * No oculta las demás ligas, solo añade un borde dorado a las encontradas
 */
document.addEventListener('DOMContentLoaded', function() {
    const searchInput = document.getElementById('searchInput');
    const searchButton = document.getElementById('searchButton');
    const spinner = document.getElementById('searchSpinner');

    // Si los elementos no existen, salimos sin errores
    if (!searchInput || !searchButton || !spinner) {
        console.log('Script buscar-ligas.js: elementos no encontrados en esta página');
        return;
    }

    // Función para quitar resaltados previos
    function clearHighlights() {
        document.querySelectorAll('.league-card-item').forEach(card => {
            card.classList.remove('highlight-card');
        });
    }

    // Función de búsqueda
    function performSearch() {
        const term = searchInput.value.trim();
        clearHighlights();

        if (term === '') {
            return;
        }

        spinner.style.display = 'block';

        const url = `/teams-fc/web/league/api/search?term=${encodeURIComponent(term)}`;
        fetch(url)
            .then(response => {
                if (!response.ok) throw new Error('Error en la respuesta');
                return response.json();
            })
            .then(data => {
                if (data.length === 0) {
                    alert('No se encontraron ligas con ese nombre');
                } else {
                    data.forEach(liga => {
                        const card = document.querySelector(`.league-card-item[data-id="${liga.id}"]`);
                        if (card) {
                            card.classList.add('highlight-card');
                        }
                    });
                    const firstCard = document.querySelector('.league-card-item.highlight-card');
                    if (firstCard) {
                        firstCard.scrollIntoView({ behavior: 'smooth', block: 'center' });
                    }
                }
            })
            .catch(error => {
                console.error('Error:', error);
                alert('Error al buscar. Intenta de nuevo.');
            })
            .finally(() => {
                spinner.style.display = 'none';
            });
    }

    // Eventos (ahora seguros)
    searchButton.addEventListener('click', (e) => {
        e.preventDefault();
        performSearch();
    });

    searchInput.addEventListener('keypress', (e) => {
        if (e.key === 'Enter') {
            e.preventDefault();
            performSearch();
        }
    });
});