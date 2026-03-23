// Obtener contexto
function getContextPath() {
    const path = window.location.pathname;
    const match = path.match(/^\/[^/]+/);
    return match ? match[0] : '';
}
const contextPath = getContextPath();

// AJAX para mover jugador
async function changePlayerTeam(participationId, targetTeamId) {
    try {
        const base = contextPath.replace(/^\/+|\/+$/g, '');
        const prefix = base ? '/' + base : '';
        const url = `${prefix}/web/adminHome/admin/api/participaciones/${participationId}/change-team?nuevoEquipoId=${targetTeamId}`;
        const response = await fetch(url, {
            method: 'PUT',
            headers: { 'Accept': 'application/json' }
        });
        if (response.ok) {
            location.reload();
        } else {
            const text = await response.text();
            alert('Error al mover jugador: ' + (text || 'Respuesta vacía'));
        }
    } catch (err) {
        alert('Error de red');
    }
}

// Funciones auxiliares
function getPlayerName(player) {
    return player.nombreJugador || player.nombre;
}

function getPlayerPosition(player) {
    const pos = player.posicion;
    if (!pos) return '';
    const map = {
        'GK': 'POR', 'LB': 'LI', 'CB': 'DFC', 'RB': 'LD',
        'LM': 'MI', 'CM': 'MC', 'RM': 'MD', 'LW': 'EI',
        'RW': 'ED', 'ST': 'DEL', 'CF': 'DEL'
    };
    return map[pos] || pos;
}

function safeArray(value) {
    return Array.isArray(value) ? value : [];
}

// Crear tarjeta de jugador (solo texto)
function createPlayerCard(player, currentTeamId, maxPlayers) {
    const card = document.createElement('div');
    card.className = 'player-card';
    card.setAttribute('data-id', player.id);
    card.setAttribute('draggable', 'true');

    const infoDiv = document.createElement('div');
    infoDiv.className = 'player-info';
    infoDiv.innerHTML = `
        <div class="player-name">${escapeHtml(getPlayerName(player))}</div>
        <div class="player-pos">${getPlayerPosition(player)}</div>
    `;

    const btnGroup = document.createElement('div');
    btnGroup.className = 'btn-group';

    const btnA = document.createElement('button');
    btnA.className = 'btn-neon';
    btnA.textContent = '→ A';
    btnA.addEventListener('click', (e) => {
        e.stopPropagation();
        if (currentTeamId === 'A') {
            alert('Ya está en equipo A');
            return;
        }
        const teamACount = document.querySelectorAll('#teamAPlayers .player-card').length;
        if (teamACount >= maxPlayers) {
            alert(`Equipo A lleno (máx ${maxPlayers})`);
            return;
        }
        changePlayerTeam(player.id, 'A');
    });

    const btnB = document.createElement('button');
    btnB.className = 'btn-neon';
    btnB.textContent = '→ B';
    btnB.addEventListener('click', (e) => {
        e.stopPropagation();
        if (currentTeamId === 'B') {
            alert('Ya está en equipo B');
            return;
        }
        const teamBCount = document.querySelectorAll('#teamBPlayers .player-card').length;
        if (teamBCount >= maxPlayers) {
            alert(`Equipo B lleno (máx ${maxPlayers})`);
            return;
        }
        changePlayerTeam(player.id, 'B');
    });

    btnGroup.appendChild(btnA);
    btnGroup.appendChild(btnB);

    if (currentTeamId && currentTeamId !== 'pool') {
        const btnRemove = document.createElement('button');
        btnRemove.className = 'btn-neon btn-remove';
        btnRemove.textContent = '✖ Quitar';
        btnRemove.addEventListener('click', (e) => {
            e.stopPropagation();
            changePlayerTeam(player.id, null);
        });
        btnGroup.appendChild(btnRemove);
    }

    card.appendChild(infoDiv);
    card.appendChild(btnGroup);

    // Drag & drop
    card.ondragstart = (e) => {
        e.dataTransfer.setData('text/plain', player.id);
        e.dataTransfer.effectAllowed = 'move';
        card.classList.add('dragging');
    };
    card.ondragend = () => card.classList.remove('dragging');

    return card;
}

// Escapar HTML para evitar inyección
function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/[&<>]/g, function(m) {
        if (m === '&') return '&amp;';
        if (m === '<') return '&lt;';
        if (m === '>') return '&gt;';
        return m;
    });
}

// Renderizar equipo
function renderTeam(teamData, containerId, teamId, maxPlayers) {
    const container = document.getElementById(containerId);
    if (!container) return;
    container.innerHTML = '';
    const players = safeArray(teamData.jugadores || teamData);
    players.forEach(player => {
        container.appendChild(createPlayerCard(player, teamId, maxPlayers));
    });
    const countSpan = document.getElementById(teamId === 'A' ? 'countA' : 'countB');
    if (countSpan) countSpan.textContent = players.length;
}

// Renderizar piscina
function renderPool(poolPlayers, maxPlayers) {
    const container = document.getElementById('poolPlayers');
    if (!container) return;
    container.innerHTML = '';
    safeArray(poolPlayers).forEach(player => {
        container.appendChild(createPlayerCard(player, 'pool', maxPlayers));
    });
}

// Zonas de drop
function enableDropZones(maxPlayers) {
    const zones = [
        { element: document.getElementById('teamAPlayers'), teamId: 'A' },
        { element: document.getElementById('teamBPlayers'), teamId: 'B' },
        { element: document.getElementById('poolPlayers'), teamId: null }
    ];
    zones.forEach(zone => {
        if (!zone.element) return;
        zone.element.addEventListener('dragover', e => e.preventDefault());
        zone.element.addEventListener('drop', async e => {
            e.preventDefault();
            const playerId = e.dataTransfer.getData('text/plain');
            if (!playerId) return;
            if (zone.teamId !== null) {
                const teamContainer = zone.element.closest('.team-side')?.querySelector('.players-container');
                const currentCount = teamContainer ? teamContainer.querySelectorAll('.player-card').length : 0;
                if (currentCount >= maxPlayers) {
                    alert(`El equipo ya tiene ${maxPlayers} jugadores (máximo)`);
                    return;
                }
            }
            await changePlayerTeam(parseInt(playerId), zone.teamId);
        });
    });
}

// Inicialización
document.addEventListener('DOMContentLoaded', () => {
    const textarea = document.getElementById('teamsDataJson');
    if (!textarea || !textarea.value.trim()) {
        console.error('No se encontraron datos de equipos');
        return;
    }
    let teamsData;
    try {
        teamsData = JSON.parse(textarea.value);
    } catch (e) {
        console.error('Error al parsear datos', e);
        return;
    }
    const maxPlayers = teamsData.maxPlayersPerTeam || 11;
    renderTeam(teamsData.teamA, 'teamAPlayers', 'A', maxPlayers);
    renderTeam(teamsData.teamB, 'teamBPlayers', 'B', maxPlayers);
    renderPool(teamsData.poolPlayers, maxPlayers);
    enableDropZones(maxPlayers);
});