-- Script incremental: agrega la tabla estilista_servicio SIN borrar tus datos actuales.
-- Ejecútalo una sola vez en MySQL Workbench (conexión root).

USE peluqueria_db;

CREATE TABLE IF NOT EXISTS estilista_servicio (
    id_estilista INT NOT NULL,
    id_servicio  INT NOT NULL,
    CONSTRAINT pk_estilista_servicio PRIMARY KEY (id_estilista, id_servicio),
    CONSTRAINT fk_es_estilista FOREIGN KEY (id_estilista) REFERENCES estilista (id_estilista) ON DELETE CASCADE,
    CONSTRAINT fk_es_servicio  FOREIGN KEY (id_servicio)  REFERENCES servicio (id_servicio)   ON DELETE CASCADE
) ENGINE=InnoDB;

-- Asigna inicialmente los servicios existentes según la especialidad de cada estilista
INSERT IGNORE INTO estilista_servicio (id_estilista, id_servicio)
SELECT e.id_estilista, s.id_servicio
FROM estilista e
JOIN servicio s
  ON e.especialidad = 'GENERAL' OR e.especialidad = s.categoria;

-- Verificación
SELECT s.nombre AS servicio,
       GROUP_CONCAT(CONCAT(e.nombre, ' ', e.apellido) ORDER BY e.nombre SEPARATOR ', ') AS estilistas
FROM servicio s
LEFT JOIN estilista_servicio es ON es.id_servicio = s.id_servicio
LEFT JOIN estilista e ON e.id_estilista = es.id_estilista
GROUP BY s.id_servicio, s.nombre
ORDER BY s.nombre;
