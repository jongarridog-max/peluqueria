USE peluqueria_db;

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
