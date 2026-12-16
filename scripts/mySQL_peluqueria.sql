-- ============================================================================
-- Peluquería: Script completo (usuario, esquema relacional, datos de prueba
-- y consultas de verificación) - MySQL 8.0.16 o superior
-- ============================================================================

-- 1. BASE DE DATOS Y TABLAS (Fase 2 - 01_schema.sql)
DROP DATABASE IF EXISTS peluqueria_db;  -- solo para desarrollo: borra todo y recrea
CREATE DATABASE peluqueria_db CHARACTER SET utf8mb4;
USE peluqueria_db;

-- 2. USUARIO DE LA APLICACIÓN (cambia 'TU_CLAVE_AQUI' por la clave que elijas)
--    Si no quieres subir tu clave a Git, NO subas este archivo con la clave real.
CREATE USER IF NOT EXISTS 'peluqueria_user'@'localhost' IDENTIFIED BY 'TU_CLAVE_AQUI';
GRANT ALL PRIVILEGES ON peluqueria_db.* TO 'peluqueria_user'@'localhost';
FLUSH PRIVILEGES;

CREATE TABLE cliente (
    id_cliente      INT          NOT NULL AUTO_INCREMENT,
    rut             VARCHAR(12)  NOT NULL,
    nombre          VARCHAR(60)  NOT NULL,
    apellido        VARCHAR(60)  NOT NULL,
    telefono        VARCHAR(15)  NOT NULL,
    correo          VARCHAR(100) NOT NULL,
    observaciones   VARCHAR(255) NULL,
    fecha_registro  DATE         NOT NULL DEFAULT (CURRENT_DATE),
    CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_rut UNIQUE (rut)
) ENGINE=InnoDB;

CREATE TABLE estilista (
    id_estilista    INT          NOT NULL AUTO_INCREMENT,
    rut             VARCHAR(12)  NOT NULL,
    nombre          VARCHAR(60)  NOT NULL,
    apellido        VARCHAR(60)  NOT NULL,
    telefono        VARCHAR(15)  NOT NULL,
    correo          VARCHAR(100) NOT NULL,
    especialidad    VARCHAR(15)  NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_estilista PRIMARY KEY (id_estilista),
    CONSTRAINT uq_estilista_rut UNIQUE (rut),
    CONSTRAINT ck_estilista_especialidad CHECK (especialidad IN
        ('CORTE','BARBERIA','COLOR','TRATAMIENTO','PEINADO','GENERAL'))
) ENGINE=InnoDB;

CREATE TABLE horario_estilista (
    id_horario      INT      NOT NULL AUTO_INCREMENT,
    id_estilista    INT      NOT NULL,
    dia_semana      TINYINT  NOT NULL,  -- 1 = lunes ... 7 = domingo
    hora_inicio     TIME     NOT NULL,
    hora_fin        TIME     NOT NULL,
    CONSTRAINT pk_horario PRIMARY KEY (id_horario),
    CONSTRAINT uq_horario_dia UNIQUE (id_estilista, dia_semana),
    CONSTRAINT fk_horario_estilista FOREIGN KEY (id_estilista)
        REFERENCES estilista (id_estilista) ON DELETE CASCADE,
    CONSTRAINT ck_horario_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_horario_horas CHECK (hora_fin > hora_inicio)
) ENGINE=InnoDB;

CREATE TABLE servicio (
    id_servicio     INT          NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(80)  NOT NULL,
    categoria       VARCHAR(15)  NOT NULL,
    precio          INT          NOT NULL,  -- pesos chilenos, sin decimales
    duracion_min    INT          NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_servicio PRIMARY KEY (id_servicio),
    CONSTRAINT uq_servicio_nombre UNIQUE (nombre),
    CONSTRAINT ck_servicio_categoria CHECK (categoria IN
        ('CORTE','BARBERIA','COLOR','TRATAMIENTO','PEINADO')),
    CONSTRAINT ck_servicio_precio CHECK (precio > 0),
    CONSTRAINT ck_servicio_duracion CHECK (duracion_min BETWEEN 15 AND 480 AND duracion_min % 15 = 0)
) ENGINE=InnoDB;

CREATE TABLE producto (
    id_producto     INT          NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(80)  NOT NULL,
    marca           VARCHAR(50)  NOT NULL,
    precio          INT          NOT NULL,
    stock           INT          NOT NULL,
    CONSTRAINT pk_producto PRIMARY KEY (id_producto),
    CONSTRAINT uq_producto_nombre UNIQUE (nombre),
    CONSTRAINT ck_producto_precio CHECK (precio > 0),
    CONSTRAINT ck_producto_stock CHECK (stock >= 0)
) ENGINE=InnoDB;

CREATE TABLE cita (
    id_cita            INT         NOT NULL AUTO_INCREMENT,
    id_cliente         INT         NOT NULL,
    id_estilista       INT         NOT NULL,
    fecha_hora_inicio  DATETIME    NOT NULL,
    fecha_hora_fin     DATETIME    NOT NULL,
    estado             VARCHAR(12) NOT NULL DEFAULT 'PENDIENTE',
    total              INT         NOT NULL,
    creada_en          DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_cita PRIMARY KEY (id_cita),
    CONSTRAINT fk_cita_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente),
    CONSTRAINT fk_cita_estilista FOREIGN KEY (id_estilista) REFERENCES estilista (id_estilista),
    CONSTRAINT ck_cita_fechas CHECK (fecha_hora_fin > fecha_hora_inicio),
    CONSTRAINT ck_cita_estado CHECK (estado IN
        ('PENDIENTE','CONFIRMADA','ATENDIDA','CANCELADA','NO_ASISTIO')),
    CONSTRAINT ck_cita_total CHECK (total >= 0),
    INDEX idx_cita_estilista_fecha (id_estilista, fecha_hora_inicio)
) ENGINE=InnoDB;

CREATE TABLE cita_servicio (
    id_cita            INT NOT NULL,
    id_servicio        INT NOT NULL,
    precio_aplicado    INT NOT NULL,  -- precio del momento: un cambio posterior no altera citas viejas
    duracion_aplicada  INT NOT NULL,
    CONSTRAINT pk_cita_servicio PRIMARY KEY (id_cita, id_servicio),
    CONSTRAINT fk_cs_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita) ON DELETE CASCADE,
    CONSTRAINT fk_cs_servicio FOREIGN KEY (id_servicio) REFERENCES servicio (id_servicio),
    CONSTRAINT ck_cs_precio CHECK (precio_aplicado >= 0),
    CONSTRAINT ck_cs_duracion CHECK (duracion_aplicada > 0)
) ENGINE=InnoDB;

CREATE TABLE cita_producto (
    id_cita            INT NOT NULL,
    id_producto        INT NOT NULL,
    cantidad           INT NOT NULL,
    precio_aplicado    INT NOT NULL,
    CONSTRAINT pk_cita_producto PRIMARY KEY (id_cita, id_producto),
    CONSTRAINT fk_cp_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita) ON DELETE CASCADE,
    CONSTRAINT fk_cp_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto),
    CONSTRAINT ck_cp_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_cp_precio CHECK (precio_aplicado >= 0)
) ENGINE=InnoDB;

CREATE TABLE notificacion (
    id_notificacion    INT          NOT NULL AUTO_INCREMENT,
    id_cita            INT          NOT NULL,
    tipo               VARCHAR(10)  NOT NULL,  -- HORAS_24 u HORAS_2
    fecha_programada   DATETIME     NOT NULL,
    fecha_envio        DATETIME     NULL,
    estado             VARCHAR(10)  NOT NULL DEFAULT 'PENDIENTE',
    error              VARCHAR(255) NULL,
    CONSTRAINT pk_notificacion PRIMARY KEY (id_notificacion),
    CONSTRAINT uq_notificacion UNIQUE (id_cita, tipo),
    CONSTRAINT fk_notif_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita) ON DELETE CASCADE,
    CONSTRAINT ck_notif_tipo CHECK (tipo IN ('HORAS_24','HORAS_2')),
    CONSTRAINT ck_notif_estado CHECK (estado IN ('PENDIENTE','ENVIADA','FALLIDA'))
) ENGINE=InnoDB;

CREATE TABLE estilista_servicio (
    id_estilista INT NOT NULL,
    id_servicio  INT NOT NULL,
    CONSTRAINT pk_estilista_servicio PRIMARY KEY (id_estilista, id_servicio),
    CONSTRAINT fk_es_estilista FOREIGN KEY (id_estilista) REFERENCES estilista (id_estilista) ON DELETE CASCADE,
    CONSTRAINT fk_es_servicio  FOREIGN KEY (id_servicio)  REFERENCES servicio (id_servicio)   ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE feriado_bloqueado (
    fecha  DATE         NOT NULL,
    motivo VARCHAR(120) NOT NULL,
    CONSTRAINT pk_feriado_bloqueado PRIMARY KEY (fecha)
) ENGINE=InnoDB;

-- ============================================================================
-- 3. DATOS DE PRUEBA (Fase 2 - 02_datos_prueba.sql)
-- ============================================================================

INSERT INTO servicio (nombre, categoria, precio, duracion_min) VALUES
('Corte de mujer (con lavado y secado)', 'CORTE',       27000,  75),
('Corte de hombre',                      'CORTE',       18000,  60),
('Corte de niño/a',                      'CORTE',       17000,  45),
('Corte de puntas',                      'CORTE',       15000,  45),
('Corte + barba',                        'BARBERIA',    20000,  60),
('Tintura',                              'COLOR',       35000, 120),
('Baño de color',                        'COLOR',       40000,  90),
('Balayage',                             'COLOR',       90000, 240),
('Alisado (keratina)',                   'TRATAMIENTO', 55000, 180),
('Hidratación capilar',                  'TRATAMIENTO', 20000,  30),
('Brushing y ondas',                     'PEINADO',     20000,  75),
('Perfilado de cejas',                   'PEINADO',      5000,  15);

INSERT INTO producto (nombre, marca, precio, stock) VALUES
('Shampoo reparador 300 ml',         'Marca Demo',  9990, 15),
('Acondicionador hidratante 300 ml', 'Marca Demo',  9990, 12),
('Mascarilla nutritiva 250 g',       'Marca Demo', 14990,  8),
('Aceite capilar 60 ml',             'Marca Demo', 12990, 10),
('Protector térmico 150 ml',         'Marca Demo', 11990,  9),
('Spray fijador 250 ml',             'Marca Demo',  8990, 14),
('Shampoo matizador violeta 300 ml', 'Marca Demo', 13990,  6),
('Cera de peinado hombre 100 g',     'Marca Demo',  7990, 11);

INSERT INTO estilista (rut, nombre, apellido, telefono, correo, especialidad) VALUES
('15234567-4', 'Daniela', 'Soto',    '+56911110001', 'daniela.soto@correo.example',    'CORTE'),
('16345678-8', 'Matías',  'Fuentes', '+56911110002', 'matias.fuentes@correo.example',  'BARBERIA'),
('17456789-1', 'Camila',  'Rojas',   '+56911110003', 'camila.rojas@correo.example',    'COLOR'),
('18567890-3', 'Javiera', 'Pizarro', '+56911110004', 'javiera.pizarro@correo.example', 'GENERAL');

-- Horario de ejemplo: todos de lunes a sábado, de 10:00 a 19:00
INSERT INTO horario_estilista (id_estilista, dia_semana, hora_inicio, hora_fin)
SELECT e.id_estilista, d.dia, '10:00:00', '19:00:00'
FROM estilista e
JOIN (SELECT 1 AS dia UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) d;

INSERT INTO cliente (rut, nombre, apellido, telefono, correo) VALUES
('19678901-4', 'Valentina', 'Muñoz',     '+56922220001', 'valentina.munoz@correo.example'),
('20123456-5', 'Sebastián', 'Araya',     '+56922220002', 'sebastian.araya@correo.example'),
('14789012-5', 'Francisca', 'Contreras', '+56922220003', 'francisca.contreras@correo.example'),
('13890123-8', 'Ignacio',   'Vera',      '+56922220004', 'ignacio.vera@correo.example'),
('12345678-5', 'Carolina',  'Reyes',     '+56922220005', 'carolina.reyes@correo.example'),
('11222333-9', 'Tomás',     'Herrera',   '+56922220006', 'tomas.herrera@correo.example'),
('16111222-4', 'Antonia',   'Bravo',     '+56922220007', 'antonia.bravo@correo.example'),
('17333444-3', 'Felipe',    'Navarro',   '+56922220008', 'felipe.navarro@correo.example');

-- Tres citas de ejemplo para los próximos días
INSERT INTO cita (id_cliente, id_estilista, fecha_hora_inicio, fecha_hora_fin, estado, total) VALUES
(1, 1, TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '11:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '12:15:00'), 'PENDIENTE',  27000),
(2, 2, TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '15:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '16:00:00'), 'CONFIRMADA', 20000),
(3, 3, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '14:00:00'), 'PENDIENTE',  90000);

INSERT INTO cita_servicio (id_cita, id_servicio, precio_aplicado, duracion_aplicada) VALUES
(1, 1, 27000,  75),
(2, 5, 20000,  60),
(3, 8, 90000, 240);

INSERT INTO estilista_servicio (id_estilista, id_servicio)
SELECT e.id_estilista, s.id_servicio
FROM estilista e
JOIN servicio s
  ON e.especialidad = 'GENERAL' OR e.especialidad = s.categoria;

-- ============================================================================
-- 4. VERIFICACIÓN (debe mostrar 12 servicios, 8 clientes y 3 citas con JOIN)
-- ============================================================================
SELECT COUNT(*) AS total_servicios FROM servicio;
SELECT COUNT(*) AS total_clientes FROM cliente;
SELECT c.id_cita, cl.nombre, e.nombre AS estilista, c.fecha_hora_inicio, c.total
FROM cita c
JOIN cliente cl ON cl.id_cliente = c.id_cliente
JOIN estilista e ON e.id_estilista = c.id_estilista;


-- Usuario de aplicación (cambia 'CAMBIA_ESTA_CLAVE' por tu contraseña local y colócala en config.properties)
CREATE USER IF NOT EXISTS 'peluqueria_user'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
ALTER USER 'peluqueria_user'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON peluqueria_db.* TO 'peluqueria_user'@'localhost';
FLUSH PRIVILEGES;
