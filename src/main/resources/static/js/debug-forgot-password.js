// debug-forgot-password.js
console.log('DEBUG: Archivo cargado!');

window.onload = function() {
    console.log('DEBUG: Página completamente cargada');

    const elements = ['sendRecoveryBtn', 'recoverEmail', 'recoverModal', 'recoverForm'];

    elements.forEach(id => {
        const el = document.getElementById(id);
        console.log(`DEBUG: Elemento #${id}:`, el ? 'ENCONTRADO' : 'NO ENCONTRADO');
    });

    const sendBtn = document.getElementById('sendRecoveryBtn');
    if (sendBtn) {
        console.log('DEBUG: Agregando evento al botón');

        sendBtn.addEventListener('click', function(e) {
            console.log('DEBUG: ¡CLICK RECIBIDO!');
            console.log('DEBUG: Tipo de evento:', e.type);
            console.log('DEBUG: Timestamp:', e.timeStamp);

            const emailInput = document.getElementById('recoverEmail');
            if (emailInput) {
                console.log('DEBUG: Email value:', emailInput.value);

                // PRUEBA SIMPLE
                if (emailInput.value) {
                    alert('✅ DEBUG: Email capturado: ' + emailInput.value);
                } else {
                    alert('❌ DEBUG: Email está vacío');
                }
            }

            // Prevenir comportamiento por defecto SI ES NECESARIO
            e.preventDefault();
            e.stopPropagation();
        });

        // También probar con mousedown
        sendBtn.addEventListener('mousedown', function() {
            console.log('DEBUG: Mouse down en botón');
        });

    } else {
        console.error('DEBUG: ERROR CRÍTICO - Botón NO existe en el DOM');

        // Buscar el botón de otra manera
        const buttons = document.querySelectorAll('button');
        console.log('DEBUG: Todos los botones en la página:', buttons.length);

        buttons.forEach((btn, index) => {
            console.log(`DEBUG: Botón ${index}:`, btn.innerHTML, 'ID:', btn.id);
        });
    }

    // Verificar si Bootstrap está cargado
    console.log('DEBUG: Bootstrap disponible?', typeof bootstrap !== 'undefined');
    if (typeof bootstrap !== 'undefined') {
        console.log('DEBUG: Modal disponible?', typeof bootstrap.Modal !== 'undefined');
    }
};