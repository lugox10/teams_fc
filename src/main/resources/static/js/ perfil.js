.profile-img-wrapper {
    max-width: 250px;  /* Tamaño máximo en escritorio */
}

@media (max-width: 768px) {
    .profile-img-wrapper {
        max-width: 150px; /* Tamaño máximo en móviles */
    }
}

.profile-img {
    width: 100%;        /* La imagen ocupa todo el ancho del wrapper */
    height: auto;
    aspect-ratio: 1/1;  /* Mantiene la forma cuadrada */
    object-fit: cover;   /* Recorta si es necesario para llenar el círculo */
    border-radius: 50%;
    transition: transform 0.3s;
}

.profile-img:hover {
    transform: scale(1.05);
}

.stats-badge {
    font-size: 0.85rem;
    font-weight: 500;
    padding: 0.25em 0.5em;
    background-color: #f8f9fa;
    border-radius: 0.5rem;
}

.progress-bar.text-start {
    text-align: left !important;
    padding-left: 0.5rem;
}