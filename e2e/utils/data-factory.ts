const RANDOM_CHARS = 'abcdefghijklmnopqrstuvwxyz0123456789';

export interface AdminData {
  userName: string;
  email: string;
  name: string;
  lastName: string;
  password: string;
  telefono: string;
  nombreLiga: string;
}

export type PlayingPosition =
  | 'ARQUERO'
  | 'DEFENSA'
  | 'VOLANTE'
  | 'MEDIOCAMPISTA'
  | 'DELANTERO'
  | 'THE_BEST_PLAYER';

export interface PlayerData {
  userName: string;
  email: string;
  name: string;
  lastName: string;
  password: string;
  playingPosition: PlayingPosition;
  edad: number;
}

const PLAYING_POSITIONS: PlayingPosition[] = [
  'ARQUERO',
  'DEFENSA',
  'VOLANTE',
  'MEDIOCAMPISTA',
  'DELANTERO',
  'THE_BEST_PLAYER',
];

/**
 * Genera un identificador corto y único para una ejecución de prueba.
 * Date.now().toString(36) ocupa ~8 chars; usamos solo los 2 últimos para
 * que, junto con 4 chars aleatorios, el total no supere los 6 chars.
 */
export function generateRunId(): string {
  const timePart = Date.now().toString(36).slice(-2).padStart(2, '0');
  const randomPart = Array.from({ length: 4 }, () =>
    RANDOM_CHARS[Math.floor(Math.random() * RANDOM_CHARS.length)],
  ).join('');

  return `${timePart}${randomPart}`.slice(0, 6);
}

export function generateAdminData(prefix = 'a_'): AdminData {
  const runId = generateRunId();
  const safePrefix = prefix.replace(/[^a-zA-Z0-9._-]/g, '');
  // Conservamos el runId completo aunque el prefijo sea largo, para no
  // perder la unicidad al truncar a 20 caracteres.
  const prefixPart = safePrefix.slice(0, Math.max(0, 20 - runId.length));
  const userName = `${prefixPart}${runId}`.slice(0, 20);
  const telefono = `3${Array.from(
    { length: 9 },
    () => Math.floor(Math.random() * 10),
  ).join('')}`;

  return {
    userName,
    email: `${userName}@example.com`,
    name: 'Admin',
    lastName: 'Test',
    password: 'Admin123$',
    telefono,
    // El DTO no admite "_" en nombreLiga; usamos "-" para cumplir su regex.
    nombreLiga: `liga-${runId}`.slice(0, 20),
  };
}

export function generatePlayerData(prefix = ''): PlayerData {
  const runId = generateRunId();
  const safePrefix = prefix.replace(/[^a-zA-Z0-9._-]/g, '');
  const suffix = `p_${runId}`;
  const prefixPart = safePrefix.slice(0, Math.max(0, 20 - suffix.length));
  const userName = `${prefixPart}${suffix}`.slice(0, 20);

  return {
    userName,
    email: `${userName}@example.com`,
    name: 'Player',
    lastName: 'Test',
    password: 'Player123$',
    playingPosition:
      PLAYING_POSITIONS[Math.floor(Math.random() * PLAYING_POSITIONS.length)],
    edad: Math.floor(Math.random() * (80 - 18 + 1)) + 18,
  };
}

// Ejemplo (comentado) para validar formato:
// console.log(generateAdminData('a_'));
// {
//   userName: 'a_k7x9qz',
//   email: 'a_k7x9qz@example.com',
//   name: 'Admin',
//   lastName: 'Test',
//   password: 'Admin123$',
//   telefono: '3471582096',
//   nombreLiga: 'liga-k7x9qz'
// }
