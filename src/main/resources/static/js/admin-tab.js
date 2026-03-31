// admin-tab.js - Mantiene la pestaña activa después de la paginación
document.addEventListener('DOMContentLoaded', function() {
    // Obtener el activeTab de un atributo data (lo pasaremos desde Thymeleaf)
    const activeTabElement = document.getElementById('activeTabData');
    let activeTab = 'partido';

    if (activeTabElement) {
        activeTab = activeTabElement.getAttribute('data-active-tab');
    }

    // Activar la pestaña correspondiente
    if (activeTab === 'todos') {
        const tabTrigger = document.querySelector('#tab-todos');
        if (tabTrigger) {
            const tab = new bootstrap.Tab(tabTrigger);
            tab.show();
        }
    } else {
        const tabTrigger = document.querySelector('#tab-confirmados');
        if (tabTrigger) {
            const tab = new bootstrap.Tab(tabTrigger);
            tab.show();
        }
    }
});