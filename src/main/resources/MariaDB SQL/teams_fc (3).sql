-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 02-07-2025 a las 04:19:38
-- Versión del servidor: 10.4.32-MariaDB
-- Versión de PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de datos: `teams_fc`
--

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `encuentros`
--

CREATE TABLE `encuentros` (
  `id` bigint(20) NOT NULL,
  `clima` varchar(255) DEFAULT NULL,
  `duracion` int(11) NOT NULL,
  `estado` enum('CANCELADO','FINALIZADO','PENDIENTE') DEFAULT NULL,
  `fecha` date DEFAULT NULL,
  `jornada` varchar(255) DEFAULT NULL,
  `tipo_de_cancha` varchar(255) DEFAULT NULL,
  `ubicacion` varchar(255) DEFAULT NULL,
  `equipo_a_id` bigint(20) DEFAULT NULL,
  `equipo_b_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `encuentros`
--

INSERT INTO `encuentros` (`id`, `clima`, `duracion`, `estado`, `fecha`, `jornada`, `tipo_de_cancha`, `ubicacion`, `equipo_a_id`, `equipo_b_id`) VALUES
(4, 'Despejado', 60, 'PENDIENTE', '2025-07-11', 'Jornada 12', 'Fútbol 5', 'Cancha del barrio', 5, 6);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `equipos`
--

CREATE TABLE `equipos` (
  `id` bigint(20) NOT NULL,
  `nombre` varchar(255) DEFAULT NULL,
  `observaciones` varchar(255) DEFAULT NULL,
  `resultado` enum('EMPATE','GANO','PERDIO') DEFAULT NULL,
  `encuentro_id` bigint(20) DEFAULT NULL,
  `match_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `equipos`
--

INSERT INTO `equipos` (`id`, `nombre`, `observaciones`, `resultado`, `encuentro_id`, `match_id`) VALUES
(5, 'rodillones', NULL, NULL, 4, NULL),
(6, 'losrengos', NULL, NULL, 4, NULL);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `estadisticas_jugador`
--

CREATE TABLE `estadisticas_jugador` (
  `id` bigint(20) NOT NULL,
  `partidos_empatados` int(11) NOT NULL,
  `partidos_ganados` int(11) NOT NULL,
  `posicion_mas_frecuente` enum('ARQUERO','DEFENSA','DELANTERO','MEDIOCAMPISTA','THE_BEST_PLAYER') DEFAULT NULL,
  `total_asistencias` int(11) NOT NULL,
  `total_goles` int(11) NOT NULL,
  `total_participaciones` int(11) NOT NULL,
  `veces_como_arquero` int(11) NOT NULL,
  `jugador_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `estadisticas_jugador`
--

INSERT INTO `estadisticas_jugador` (`id`, `partidos_empatados`, `partidos_ganados`, `posicion_mas_frecuente`, `total_asistencias`, `total_goles`, `total_participaciones`, `veces_como_arquero`, `jugador_id`) VALUES
(1, 0, 0, 'THE_BEST_PLAYER', 0, 0, 1, 0, 13);

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `jugadores_por_equipo`
--

CREATE TABLE `jugadores_por_equipo` (
  `equipo_id` bigint(20) NOT NULL,
  `jugador_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `participaciones`
--

CREATE TABLE `participaciones` (
  `id` bigint(20) NOT NULL,
  `asistencia_confirmada` bit(1) NOT NULL,
  `asistencias` int(11) NOT NULL,
  `fue_arquero` tinyint(1) NOT NULL DEFAULT 0,
  `goles_marcados` int(11) NOT NULL,
  `posicion_jugó` enum('ARQUERO','DEFENSA','DELANTERO','MEDIOCAMPISTA','THE_BEST_PLAYER') DEFAULT NULL,
  `encuentro_id` bigint(20) DEFAULT NULL,
  `jugador_id` bigint(20) DEFAULT NULL,
  `equipo_id` bigint(20) NOT NULL,
  `posicion_de_juego` enum('ARQUERO','DEFENSA','DELANTERO','MEDIOCAMPISTA','THE_BEST_PLAYER','VOLANTE') DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `participaciones`
--

INSERT INTO `participaciones` (`id`, `asistencia_confirmada`, `asistencias`, `fue_arquero`, `goles_marcados`, `posicion_jugó`, `encuentro_id`, `jugador_id`, `equipo_id`, `posicion_de_juego`) VALUES
(1, b'1', 0, 0, 0, NULL, 4, 13, 5, 'THE_BEST_PLAYER');

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `players`
--

CREATE TABLE `players` (
  `id` bigint(20) NOT NULL,
  `last_name` varchar(255) DEFAULT NULL,
  `name` varchar(255) DEFAULT NULL,
  `barrio_residencia` varchar(255) DEFAULT NULL,
  `contacto_emergencia` varchar(255) DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `edad` int(11) DEFAULT NULL,
  `email` varchar(255) DEFAULT NULL,
  `eps` varchar(255) DEFAULT NULL,
  `password` varchar(255) DEFAULT NULL,
  `telefono` varchar(255) DEFAULT NULL,
  `photo` varchar(255) DEFAULT NULL,
  `playing_position` varchar(50) NOT NULL,
  `registration_date` datetime(6) DEFAULT NULL,
  `role` enum('ADMIN','USER') DEFAULT NULL,
  `user_name` varchar(255) DEFAULT NULL,
  `username` varchar(255) NOT NULL,
  `personal_data_password` varchar(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `players`
--

INSERT INTO `players` (`id`, `last_name`, `name`, `barrio_residencia`, `contacto_emergencia`, `direccion`, `edad`, `email`, `eps`, `password`, `telefono`, `photo`, `playing_position`, `registration_date`, `role`, `user_name`, `username`, `personal_data_password`) VALUES
(1, 'lugo', 'andres', 'caicedo', '323380894', 'calle 11 # 54-60', 42, 'andreslugox@gmail.com', 'sura', '$2a$12$rDb7rkc1L.pAUPalpR6Y/OZUMR65QnUAZNRwWw9NKDNa1yZy66sAW', '310514772', 'no', 'THE_BEST_PLAYER', '2025-06-19 19:12:56.000000', 'ADMIN', 'Lugo', '', ''),
(3, 'Lugo', 'Andres', 'Centro', '310514772', 'Calle 123', 40, 'admin@example.com', 'SaludTotal', '$2a$10$24qCPxWryx6cO5QqLbPHPeLSyNTvXVVi7Jang8QcohL8ljjLA8QYK', '300123456', '', 'DEFENSA', '2025-06-22 13:36:22.839252', 'ADMIN', 'admin', '', ''),
(5, 'Pérez', 'Juan', 'Centro', '3001112233', 'Calle 123', 24, 'juan@example.com', 'Sura', '$2a$10$fzzm9Lj6v444SZ0jHz5psuX5F54IX7wszHY94jKPlTHjTJrO3jWLK', '3123456789', NULL, 'DELANTERO', '2025-06-24 00:00:00.000000', 'USER', NULL, 'juancho10', ''),
(7, 'Pérez', 'fulano', 'Centro', '3001112233', 'Calle 123', 25, 'fulano@example.com', 'Sura', '$2a$10$QEMZTB2xeQ54dUfpd9Dp4e4Ubtic4rd88/grxecnPRMyZDzUxg5uO', '3123456789', 'https://example.com/photo.jpg', 'ARQUERO', '2025-06-24 00:00:00.000000', 'USER', NULL, 'fulanito', ''),
(8, 'Pérez', 'fulano', 'america', '3001112233', 'Calle 123', 25, 'crak@example.com', 'Sura', '$2a$10$u.MRLqcgFQvkoyf/.efrC.McX1HMJj/HwnP/p3DUjRIYzNaTXSXCS', '3123456789', 'https://example.com/photo.jpg', 'ARQUERO', '2025-06-24 00:00:00.000000', 'USER', NULL, 'cracker', ''),
(9, 'pecueca', 'repakete', 'america', '3001112233', 'Calle 123', 25, 'PAKETE@example.com', 'Sura', NULL, '3123456789', 'https://example.com/photo.jpg', 'DEFENSA', '2025-06-26 14:49:52.551105', 'USER', NULL, 'pakete', 'test1234567'),
(10, 'Lugo', 'Andres', 'Centro', '310514772', 'Calle 123', 40, 'admin@example.com', 'SaludTotal', NULL, '300123456', '', 'DEFENSA', '2025-06-26 17:52:33.823468', 'ADMIN', NULL, 'andreslugo', '$2a$10$Dx5z8J7TVMCv3RjXXH7Ot.zcq1qDvD5aJpO9jJ6y32MGYbPtJJLvq'),
(11, 'pecueca', 'mostrinin', 'america', '3001112233', 'Calle 123', 42, 'PAKETE@example.com', 'Sura', NULL, '3123456789', 'https://example.com/photo.jpg', 'DEFENSA', '2025-06-26 22:01:48.472340', 'USER', NULL, 'mostrete', '$2a$10$9Nwbt85ykPLJRcgaGVDzh.33hOkaWXpiMTcXXL4v7rAAHnB5nSrsS'),
(12, 'Lugo', 'daniela', 'Centro', '310514772', 'Calle 123', 40, 'admin1@example.com', 'SaludTotal', NULL, '300123456', '', 'DEFENSA', '2025-06-28 13:56:18.048761', 'ADMIN', NULL, 'andresDaniela', '$2a$10$uxBzZlsJVAjhy.hwB6GDVeHW8Ruqadgdf2QLBFqQBGZ9SK2Xsku/e'),
(13, 'messi', 'leo', 'america', '3001112233', 'MIAMI', 38, 'messi@example.com', 'Sura', NULL, '3123456789', 'https://example.com/photo.jpg', 'THE_BEST_PLAYER', '2025-06-30 20:40:25.268374', 'USER', NULL, 'MESSI', 'test1');

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `encuentros`
--
ALTER TABLE `encuentros`
  ADD PRIMARY KEY (`id`),
  ADD KEY `fk_encuentros_equipo_a_id` (`equipo_a_id`),
  ADD KEY `fk_encuentros_equipo_b_id` (`equipo_b_id`);

--
-- Indices de la tabla `equipos`
--
ALTER TABLE `equipos`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKstl4icqg22foqbckeo6tsj0gb` (`encuentro_id`),
  ADD KEY `fk_equipos_encuentro` (`match_id`);

--
-- Indices de la tabla `estadisticas_jugador`
--
ALTER TABLE `estadisticas_jugador`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKfo9aggvl6rqt00ic1uimtkpsn` (`jugador_id`);

--
-- Indices de la tabla `jugadores_por_equipo`
--
ALTER TABLE `jugadores_por_equipo`
  ADD KEY `FKc2vw53ty0pluoikomobl4j64f` (`jugador_id`),
  ADD KEY `FK9tgdkw68nqlqxjs63lcok1fty` (`equipo_id`);

--
-- Indices de la tabla `participaciones`
--
ALTER TABLE `participaciones`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FK63j5w1r5n3fpfni1dlj0d3up1` (`encuentro_id`),
  ADD KEY `FKs4gcrihxtww3io8d118kk5qfw` (`jugador_id`),
  ADD KEY `FKe4h41knst4uhs94j67wby66i7` (`equipo_id`);

--
-- Indices de la tabla `players`
--
ALTER TABLE `players`
  ADD PRIMARY KEY (`id`);

--
-- AUTO_INCREMENT de las tablas volcadas
--

--
-- AUTO_INCREMENT de la tabla `encuentros`
--
ALTER TABLE `encuentros`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT de la tabla `equipos`
--
ALTER TABLE `equipos`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT de la tabla `estadisticas_jugador`
--
ALTER TABLE `estadisticas_jugador`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- AUTO_INCREMENT de la tabla `participaciones`
--
ALTER TABLE `participaciones`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- AUTO_INCREMENT de la tabla `players`
--
ALTER TABLE `players`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=14;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `encuentros`
--
ALTER TABLE `encuentros`
  ADD CONSTRAINT `fk_encuentros_equipo_a_id` FOREIGN KEY (`equipo_a_id`) REFERENCES `equipos` (`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_encuentros_equipo_b_id` FOREIGN KEY (`equipo_b_id`) REFERENCES `equipos` (`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_equipo_a` FOREIGN KEY (`equipo_a_id`) REFERENCES `equipos` (`id`),
  ADD CONSTRAINT `fk_equipo_b` FOREIGN KEY (`equipo_b_id`) REFERENCES `equipos` (`id`);

--
-- Filtros para la tabla `equipos`
--
ALTER TABLE `equipos`
  ADD CONSTRAINT `FKstl4icqg22foqbckeo6tsj0gb` FOREIGN KEY (`encuentro_id`) REFERENCES `encuentros` (`id`),
  ADD CONSTRAINT `fk_equipos_encuentro` FOREIGN KEY (`match_id`) REFERENCES `encuentros` (`id`) ON DELETE CASCADE;

--
-- Filtros para la tabla `estadisticas_jugador`
--
ALTER TABLE `estadisticas_jugador`
  ADD CONSTRAINT `FKgndxae8bpvpqon9lfp29o7xrb` FOREIGN KEY (`jugador_id`) REFERENCES `players` (`id`);

--
-- Filtros para la tabla `jugadores_por_equipo`
--
ALTER TABLE `jugadores_por_equipo`
  ADD CONSTRAINT `FK9tgdkw68nqlqxjs63lcok1fty` FOREIGN KEY (`equipo_id`) REFERENCES `equipos` (`id`),
  ADD CONSTRAINT `FKc2vw53ty0pluoikomobl4j64f` FOREIGN KEY (`jugador_id`) REFERENCES `players` (`id`);

--
-- Filtros para la tabla `participaciones`
--
ALTER TABLE `participaciones`
  ADD CONSTRAINT `FK63j5w1r5n3fpfni1dlj0d3up1` FOREIGN KEY (`encuentro_id`) REFERENCES `encuentros` (`id`),
  ADD CONSTRAINT `FKe4h41knst4uhs94j67wby66i7` FOREIGN KEY (`equipo_id`) REFERENCES `equipos` (`id`),
  ADD CONSTRAINT `FKs4gcrihxtww3io8d118kk5qfw` FOREIGN KEY (`jugador_id`) REFERENCES `players` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
