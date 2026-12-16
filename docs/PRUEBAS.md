# Plan y Tabla de Pruebas Funcionales

**Proyecto:** Peluquería — Agenda y gestión (DSY1102)  
**Integrantes:** Jonathan Garrido y Camila Echeverría  
**Entorno probado:** JDK 26 (target Java 21), JavaFX 21.0.5, MySQL 8, IntelliJ IDEA

---

## 1. Verificación de base de datos y módulos CRUD

| N.º | Módulo | Caso de prueba | Resultado esperado | Estado | Evidencia / captura |
|---|---|---|---|---|---|
| 0 | MySQL | Ejecutar el esquema y comprobar tablas en `peluqueria_db` | Se crean las 10 tablas (`cita`, `cita_producto`, `cita_servicio`, `cliente`, `estilista`, `estilista_servicio`, `horario_estilista`, `notificacion`, `producto`, `servicio`) | Aprobado | [Ver captura](capturas/00_mysql_tablas.jpg) |
| 1 | Servicios | Abrir la pestaña **Catálogo de servicios** al iniciar la app | Se cargan los 12 servicios iniciales desde MySQL con precio en CLP, duración y estado activo | Aprobado | [Ver captura](capturas/01_catalogo_servicios.png) |
| 2 | Servicios | Registrar un servicio nuevo (*manicure*, categoría *Tratamiento*, `$10.000`, `60 min`) | Se guarda en MySQL, muestra confirmación verde y aparece en la tabla | Aprobado | [Ver captura](capturas/02_registro_servicio_manicure.png) |
| 3 | Servicios | Seleccionar un servicio existente (*Hidratación capilar*) para editarlo | Carga sus datos en el formulario en modo edición y habilita **Guardar cambios** | Aprobado | [Ver captura](capturas/03_edicion_servicio.png) |
| 4 | Servicios | Intentar registrar un servicio con duración `50` (no múltiplo de 15) | Muestra alerta roja clara (*"La duración debe ser múltiplo de 15 minutos, entre 15 y 480."*) y no guarda | Aprobado | [Ver captura](capturas/04_validacion_duracion_servicio.jpg) |
| 5 | Clientes | Registrar un cliente nuevo con RUT inválido (`12345678-0`) | `Validaciones` rechaza el dato (*"El RUT no es válido (el dígito verificador no coincide)."*) y no inserta | Aprobado | [Ver captura](capturas/05_validacion_rut_cliente.jpg) |
| 6 | Clientes | Eliminar un cliente eligiendo motivo (*No se presentó*) con citas asociadas | Solicita motivo y elimina al cliente y sus citas en transacción mostrando confirmación verde | Aprobado | [Ver captura](capturas/06_eliminar_cliente_motivo.jpg) |
| 7 | Estilistas | Configurar disponibilidad semanal y servicios asignados a un estilista | Permite marcar días, horario inicio/término y servicios que realiza | Aprobado | [Ver captura](capturas/07_estilista_horarios.png) |

---

## 2. Pruebas de citas, reglas de negocio y manejo de errores

| N.º | Módulo | Caso de prueba | Resultado esperado | Estado | Evidencia / captura |
|---|---|---|---|---|---|
| 8 | Citas | Agendar cita normal (cliente *Felipe Navarro*, estilista *Matias Valdes*, `14/12/2026 13:00`) | Se guarda en `cita` y su detalle, muestra confirmación verde (`Cita #6 agendada...`) y aparece en la tabla | Aprobado | [Ver captura](capturas/08_cita_agendada.jpg) |
| 9 | Citas | Intentar agendar otra cita con el mismo estilista que se cruce con una cita existente (`19/12/2026 10:00`) | Rechazada por `HorarioNoDisponibleException`: *"Linneth Provoste ya tiene una cita que se cruza con ese horario."* (`rollback`) | Aprobado | [Ver captura](capturas/09_choque_horarios.jpg) |
| 10 | Citas | Agendar con el mismo estilista justo al término de la cita anterior (`12:45–13:00` y `13:00–13:15`) | Se permite porque una termina exactamente cuando la otra empieza (citas `#5` y `#6`) | Aprobado | [Ver captura](capturas/08_cita_agendada.jpg) |
| 11 | Citas | Intentar agendar un servicio de 60 min a las `18:30` (excede cierre a las `19:00`) | Rechazada: *"La cita queda fuera del horario de Matias Vldes (10:00 a 19:00)."* | Aprobado | [Ver captura](capturas/11_fuera_de_horario.jpg) |
| 12 | Citas | Intentar agendar un día en que el estilista no tiene horario disponible (`18/12/2026`) | Rechazada con alerta roja: *"Linneth Provoste no trabaja ese día."* | Aprobado | [Ver captura](capturas/12_estilista_no_trabaja.jpg) |
| 13 | Citas | Intentar agendar con un estilista un servicio que no tiene asignado | Rechazada con alerta roja: *"Linneth Provoste no tiene asignado el servicio..."* | Aprobado | [Ver captura](capturas/13_servicio_no_asignado.jpg) |
| 14 | Citas | Agendar cita con menos de 1 hora de anticipación o en el pasado (`15/12/2026`) | Rechazada por `CitaService`: *"La cita debe agendarse con al menos 1 hora de anticipación."* | Aprobado | [Ver captura](capturas/14_anticipacion_minima.jpg) |
| 15 | Citas | Cancelar una cita indicando motivo (*No confirmó hora*) | Cambia estado a `Cancelada` (`Cita #11 marcada como Cancelada (No confirmó hora).`) y libera el horario | Aprobado | [Ver captura](capturas/15_cancelar_cita_motivo.jpg) |
| 16 | Citas / Stock | Marcar como **Atendida** una cita con servicio + producto (`Cita #12`, `$43.990`) | Cambia estado a `Atendida` en transacción y descuenta el stock del producto en MySQL | Aprobado | [Ver captura](capturas/16_cita_atendida_stock.png) |
| 17 | Conexión | Operar con el servicio de MySQL apagado (y prueba de credenciales) | Muestra alerta roja controlada (*"no se pudo conectar con MySQL"*) y la aplicación **no se cierra** | Aprobado | [Ver captura](capturas/17_error_conexion_mysql_apagado.png) |
| 18 | Citas | Reprogramar una cita existente (`Cita #15`) usando **Modificar cita** y la ventana de disponibilidad | Abre los días y horas libres del estilista, carga el nuevo horario y al presionar **Guardar cambios** actualiza la cita en transacción (`Cita #15 modificada...`) | Aprobado | [Ver captura](capturas/18_modificar_cita.jpg) |
| 19 | Estilistas / Citas | Bloquear fechas como **Feriado irrenunciable** desde **Estilistas** (`Bloquear día feriado`) | Registra los feriados en MySQL (`feriado_bloqueado`), los marca en rojo en el calendario semanal (`(FERIADO)`) e impide agendar o reprogramar citas durante todo ese día | Aprobado | [Ver captura](capturas/19_feriado_bloqueado.jpg) |

---

## 3. Evidencias visuales (capturas reales del sistema)

### Prueba 0 — Tablas creadas en MySQL (`peluqueria_db`)
![Tablas en MySQL](capturas/00_mysql_tablas.jpg)

### Prueba 1 — Carga inicial del catálogo de servicios desde MySQL
![Catálogo de servicios](capturas/01_catalogo_servicios.png)

### Prueba 2 — Registro de servicio nuevo (`manicure`)
![Registro de manicure](capturas/02_registro_servicio_manicure.png)

### Prueba 3 — Edición de servicio seleccionado (`Hidratación capilar`)
![Edición de servicio](capturas/03_edicion_servicio.png)

### Prueba 4 — Validación de duración no múltiplo de 15 minutos
![Validación de duración](capturas/04_validacion_duracion_servicio.jpg)

### Prueba 5 — Validación de RUT chileno inválido en Clientes
![Validación de RUT](capturas/05_validacion_rut_cliente.jpg)

### Prueba 6 — Eliminación de cliente con motivo y citas en transacción
![Eliminar cliente con motivo](capturas/06_eliminar_cliente_motivo.jpg)

### Prueba 7 — Disponibilidad semanal y servicios asignados por estilista
![Disponibilidad de estilista](capturas/07_estilista_horarios.png)

### Pruebas 8 y 10 — Cita agendada y citas consecutivas sin choque (`#5` y `#6`)
![Cita agendada](capturas/08_cita_agendada.jpg)

### Prueba 9 — Control anti-choque de horarios (`HorarioNoDisponibleException`)
![Choque de horarios](capturas/09_choque_horarios.jpg)

### Prueba 11 — Cita fuera del horario laboral del estilista
![Fuera de horario](capturas/11_fuera_de_horario.jpg)

### Prueba 12 — Validación de día sin horario laboral del estilista
![Estilista no trabaja ese día](capturas/12_estilista_no_trabaja.jpg)

### Prueba 13 — Servicio no asignado al estilista
![Servicio no asignado](capturas/13_servicio_no_asignado.jpg)

### Prueba 14 — Validación de anticipación mínima de 1 hora
![Anticipación mínima](capturas/14_anticipacion_minima.jpg)

### Prueba 15 — Cancelación de cita indicando motivo
![Cancelar cita con motivo](capturas/15_cancelar_cita_motivo.jpg)

### Prueba 16 — Cita marcada como Atendida con descuento de stock
![Cita atendida con stock](capturas/16_cita_atendida_stock.png)

### Prueba 17 — Manejo controlado con MySQL apagado (sin cierre inesperado)
![Error controlado MySQL apagado](capturas/17_error_conexion_mysql_apagado.png)

### Prueba 18 — Modificar cita existente con ventana de disponibilidad del estilista
![Modificar cita](capturas/18_modificar_cita.jpg)

### Prueba 19 — Bloqueo de días feriados irrenunciables en Estilistas
![Feriado irrenunciable bloqueado](capturas/19_feriado_bloqueado.jpg)
