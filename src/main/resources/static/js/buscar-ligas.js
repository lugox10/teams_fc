/**
 * Búsqueda de ligas con resaltado de las coincidencias
 * No oculta las demás ligas, solo añade un borde dorado a las encontradas
 */
document.addEventListener('DOMContentLoaded', function() {
    const searchInput = document.getElementById('searchInput');
    const searchButton = document.getElementById('searchButton');
    const spinner = document.getElementById('searchSpinner');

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
            // Si el campo está vacío, solo limpiamos resaltados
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
                    // Resaltar cada liga encontrada
                    data.forEach(liga => {
                        const card = document.querySelector(`.league-card-item[data-id="${liga.id}"]`);
                        if (card) {
                            card.classList.add('highlight-card');
                        }
                    });
                    // Hacer scroll a la primera resaltada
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

    // Eventos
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