// participacion-cancelar.js - VERSIÓN MEJORADA
document.addEventListener('DOMContentLoaded', function() {
    const btnCancelar = document.getElementById('btnCancelarDefinitivo');
    const modal = document.getElementById('cancelarModal');
    const form = document.getElementById('formCancelarParticipacion');

    if (btnCancelar && form) {
        btnCancelar.addEventListener('click', function(event) {
            // El botón está DENTRO del form, así que se envía automáticamente
            // Solo aseguramos que el usuario realmente quiera
            event.preventDefault();
            
            // Mostrar confirmación bonita con SweetAlert2 (si lo tienes) o nativa
            if (window.Swal) {
                window.Swal.fire({
                    title: '¿Estás completamente seguro?',
                    text: "Esta acción cancelará tu participación y no se podrá deshacer",
                    icon: 'warning',
                    showCancelButton: true,
                    confirmButtonColor: '#d33',
                    cancelButtonColor: '#3085d6',
                    confirmButtonText: 'Sí, cancelar',
                    cancelButtonText: 'Volver atrás',
                    reverseButtons: true
                }).then((result) => {
                    if (result.isConfirmed) {
                        form.submit();
                    }
                });
            } else {
                // Confirmación nativa (más básica)
                if (confirm('⚠️ ¿ESTÁS SEGURO DE CANCELAR TU PARTICIPACIÓN?\n\nEsta acción no se puede deshacer.')) {
                    form.submit();
                }
            }
        });
    }
    
    // Resetear cuando se cierra el modal
    if (modal) {
        modal.addEventListener('hidden.bs.modal', function () {
            // Cualquier limpieza necesaria
        });
    }
});