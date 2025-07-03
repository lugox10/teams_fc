-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Servidor: 127.0.0.1
-- Tiempo de generación: 06-07-2025 a las 20:45:37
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
  `estado` enum('ACTUAL','FINALIZADO','CANCELADO') DEFAULT NULL,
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
(4, 'Despejado', 60, 'FINALIZADO', '2025-07-11', 'Jornada 12', 'Fútbol 5', 'Cancha del barrio', 5, 6);

--
-- Disparadores `encuentros`
--
DELIMITER $$
CREATE TRIGGER `evitar_actual_en_update` BEFORE UPDATE ON `encuentros` FOR EACH ROW BEGIN
  IF NEW.estado = 'ACTUAL' AND OLD.estado != 'ACTUAL' THEN
    IF (SELECT COUNT(*) FROM encuentros WHERE estado = 'ACTUAL') > 0 THEN
      SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Ya existe un encuentro con estado ACTUAL';
    END IF;
  END IF;
END
$$
DELIMITER ;
DELIMITER $$
CREATE TRIGGER `evitar_multiples_actual` BEFORE INSERT ON `encuentros` FOR EACH ROW BEGIN
  IF NEW.estado = 'ACTUAL' THEN
    IF (SELECT COUNT(*) FROM encuentros WHERE estado = 'ACTUAL') > 0 THEN
      SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Ya existe un encuentro con estado ACTUAL';
    END IF;
  END IF;
END
$$
DELIMITER ;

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
  `partidos_empatados` int(11) NOT NULL,
  `partidos_ganados` int(11) NOT NULL,
  `total_asistencias` int(11) NOT NULL,
  `total_goles` int(11) NOT NULL,
  `total_participaciones` int(11) NOT NULL,
  `veces_como_arquero` int(11) NOT NULL,
  `id` bigint(20) NOT NULL,
  `jugador_id` bigint(20) DEFAULT NULL,
  `posicion_mas_frecuente` enum('ARQUERO','DEFENSA','DELANTERO','MEDIOCAMPISTA','THE_BEST_PLAYER','VOLANTE') DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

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
  `asistencia_confirmada` bit(1) NOT NULL,
  `asistencias` int(11) NOT NULL,
  `fue_arquero` bit(1) NOT NULL,
  `goles_marcados` int(11) NOT NULL,
  `encuentro_id` bigint(20) NOT NULL,
  `equipo_id` bigint(20) NOT NULL,
  `id` bigint(20) NOT NULL,
  `jugador_id` bigint(20) NOT NULL,
  `posicion_de_juego` enum('ARQUERO','DEFENSA','DELANTERO','MEDIOCAMPISTA','THE_BEST_PLAYER','VOLANTE') DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

-- --------------------------------------------------------

--
-- Estructura de tabla para la tabla `players`
--

CREATE TABLE `players` (
  `edad` int(11) DEFAULT NULL,
  `id` bigint(20) NOT NULL,
  `registration_date` datetime(6) DEFAULT NULL,
  `barrio_residencia` varchar(255) DEFAULT NULL,
  `contacto_emergencia` varchar(255) DEFAULT NULL,
  `direccion` varchar(255) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `eps` varchar(255) DEFAULT NULL,
  `last_name` varchar(255) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `personal_data_password` varchar(255) NOT NULL,
  `photo` varchar(255) DEFAULT NULL,
  `telefono` varchar(255) DEFAULT NULL,
  `username` varchar(255) NOT NULL,
  `playing_position` enum('ARQUERO','DEFENSA','DELANTERO','MEDIOCAMPISTA','THE_BEST_PLAYER','VOLANTE') NOT NULL,
  `role` enum('ADMIN','USER') DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

--
-- Volcado de datos para la tabla `players`
--

INSERT INTO `players` (`edad`, `id`, `registration_date`, `barrio_residencia`, `contacto_emergencia`, `direccion`, `email`, `eps`, `last_name`, `name`, `personal_data_password`, `photo`, `telefono`, `username`, `playing_position`, `role`) VALUES
(40, 1, '2025-07-03 19:30:43.360784', 'Centro', '310514772', 'Calle 123', 'admin1@example.com', 'SaludTotal', 'Lugo', 'daniela', '$2a$10$jdqxSgnOTIqfch/eYEhFW.9Pxv2J.hLrv1r1zQBhNRpSGgOe4Drha', '', '300123456', 'andresDaniela', 'DEFENSA', 'ADMIN');

--
-- Índices para tablas volcadas
--

--
-- Indices de la tabla `encuentros`
--
ALTER TABLE `encuentros`
  ADD PRIMARY KEY (`id`),
  ADD KEY `FKkswwpnmrh1ksoh44ff7ojh5pr` (`equipo_a_id`),
  ADD KEY `FK8s0q43q0kp4hyh0d54q7ywalg` (`equipo_b_id`);

--
-- Indices de la tabla `equipos`
--
ALTER TABLE `equipos`
  ADD PRIMARY KEY (`id`),
  ADD KEY `fk_equipos_encuentro` (`match_id`),
  ADD KEY `FKstl4icqg22foqbckeo6tsj0gb` (`encuentro_id`);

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
  ADD KEY `FKe4h41knst4uhs94j67wby66i7` (`equipo_id`),
  ADD KEY `FKs4gcrihxtww3io8d118kk5qfw` (`jugador_id`);

--
-- Indices de la tabla `players`
--
ALTER TABLE `players`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `UKpnrwm9bkjel7qss1ekm05j953` (`email`),
  ADD UNIQUE KEY `UKp1chj5w2v1nune5xmmd94u1yj` (`username`);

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
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `participaciones`
--
ALTER TABLE `participaciones`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT de la tabla `players`
--
ALTER TABLE `players`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- Restricciones para tablas volcadas
--

--
-- Filtros para la tabla `encuentros`
--
ALTER TABLE `encuentros`
  ADD CONSTRAINT `FK8s0q43q0kp4hyh0d54q7ywalg` FOREIGN KEY (`equipo_b_id`) REFERENCES `equipos` (`id`),
  ADD CONSTRAINT `FKkswwpnmrh1ksoh44ff7ojh5pr` FOREIGN KEY (`equipo_a_id`) REFERENCES `equipos` (`id`),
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
