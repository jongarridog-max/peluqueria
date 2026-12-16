-- Peluquería: esquema relacional (MySQL 8.0.16 o superior)
DROP DATABASE IF EXISTS peluqueria_db;  -- solo para desarrollo: borra todo y recrea
CREATE DATABASE peluqueria_db CHARACTER SET utf8mb4;
USE peluqueria_db;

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
