# Plan y Tabla de Pruebas Funcionales

**Proyecto:** Peluquería — Agenda y gestión (DSY1102)  
**Integrantes:** Jonathan Garrido y Camila Echeverría  
**Entorno probado:** Java 21, JavaFX 21.0.5, MySQL 8, IntelliJ IDEA

---

## 1. Verificación de base de datos y módulos CRUD

| N.º | Módulo | Caso de prueba | Resultado esperado | Estado | Evidencia / captura |
|---|---|---|---|---|---|
| 0 | MySQL | Ejecutar el esquema y comprobar tablas en `peluqueria_db` | Se crean las 10 tablas (`cita`, `cita_producto`, `cita_servicio`, `cliente`, `estilista`, `estilista_servicio`, `horario_estilista`, `notificacion`, `producto`, `servicio`) | Aprobado | [Ver captura](capturas/00_mysql_tablas.jpg) |
| 1 | Servicios | Abrir la pestaña **Catálogo de servicios** al iniciar la app | Se cargan los 12 servicios iniciales desde MySQL con precio en CLP, duración y estado activo | Aprobado | [Ver captura](capturas/01_catalogo_servicios.png) |
| 2 | Servicios | Registrar un servicio nuevo (*manicure*, categoría *Tratamiento*, `$10.000`, `60 min`) | Se guarda en MySQL, muestra confirmación verde y aparece en la tabla | Aprobado | [Ver captura](capturas/02_registro_servicio_manicure.png) |
| 3 | Servicios | Seleccionar un servicio existente (*Hidratación capilar*) para editarlo | Carga sus datos en el formulario en modo edición y habilita **Guardar cambios** | Aprobado | [Ver captura](capturas/03_edicion_servicio.png) |
| 4 | Servicios | Intentar registrar un servicio con duración `50`, precio `"abc"` o nombre repetido | Muestra alerta roja clara (múltiplo de 15 / número entero / valor único) y no guarda datos inválidos | Por evidenciar | *[Pendiente captura]* |
| 5 | Clientes | Registrar un cliente nuevo con RUT inválido (ej. `12345678-0`) o correo sin `@` | `Validaciones` rechaza el dato con mensaje claro y el cliente no se inserta | Por evidenciar | *[Pendiente captura]* |
| 6 | Clientes | Registrar un cliente válido, buscarlo por nombre/RUT y eliminarlo eligiendo motivo (*Por cancelación de hora*, *No confirmó hora* o *No se presentó*) | Se registra, se filtra correctamente y solicita motivo antes de eliminar | Por evidenciar | *[Pendiente captura]* |
| 7 | Estilistas | Configurar disponibilidad semanal y servicios asignados a un estilista | Permite marcar días, horario inicio/término y servicios que realiza | Aprobado | [Ver captura](capturas/07_estilista_horarios.png) |

---

## 2. Pruebas de citas, reglas de negocio y manejo de errores

| N.º | Módulo | Caso de prueba | Resultado esperado | Estado | Evidencia / captura |
|---|---|---|---|---|---|
| 8 | Citas | Agendar cita normal (cliente *Felipe Navarro*, estilista *Matias Valdes*, `14/12/2026 13:00`) | Se guarda en `cita` y su detalle, muestra confirmación verde (`Cita #6 agendada...`) y aparece en la tabla de agenda | Aprobado | [Ver captura](capturas/08_cita_agendada.jpg) |
| 9 | Citas | Intentar agendar otra cita con el mismo estilista que se cruce con una cita existente | Rechazada por `HorarioNoDisponibleException`: *"ya tiene una cita que se cruza con ese horario"* (`rollback`) | Por evidenciar | *[Pendiente captura]* |
| 10 | Citas | Agendar con el mismo estilista justo al término de la cita anterior (ej. `12:45–13:00` y `13:00–13:15`) | Se permite porque una termina exactamente cuando la otra empieza (ver citas #5 y #6 en captura #8) | Aprobado | [Ver captura](capturas/08_cita_agendada.jpg) |
| 11 | Citas | Intentar agendar un servicio que excede la hora de cierre del estilista | Rechazada: *"La cita queda fuera del horario de..."* | Por evidenciar | *[Pendiente captura]* |
| 12 | Citas | Seleccionar un estilista en un día en que no tiene horario disponible | Muestra aviso claro: *"El estilista no trabaja ese día."* y bloquea el agendamiento | Aprobado | [Ver captura](capturas/12_estilista_no_trabaja.png) |
| 13 | Citas | Intentar asignar a un estilista un servicio que no tiene asignado | Rechazada con mensaje indicando que el estilista no tiene asignado ese servicio | Por evidenciar | *[Pendiente captura]* |
| 14 | Citas | Agendar cita con menos de 1 hora de anticipación o en el pasado | Rechazada por `CitaService`: *"La cita debe agendarse con al menos 1 hora de anticipación."* | Por evidenciar | *[Pendiente captura]* |
| 15 | Citas | Cancelar una cita indicando motivo (*Por cancelación de hora*, *No confirmó hora* o *No se presentó*) | Cambia estado a `Cancelada` o `No asistió` y libera el horario del estilista | Por evidenciar | *[Pendiente captura]* |
| 16 | Citas / Stock | Marcar como **Atendida** una cita con producto (con stock y sin stock) | Con stock descuenta en MySQL; sin stock lanza `StockInsuficienteException` y hace `rollback` | Por evidenciar | *[Pendiente captura]* |
| 17 | Conexión | Error de conexión / credenciales de MySQL al operar desde la interfaz | Muestra alerta roja controlada (*"usuario o clave de MySQL incorrectos"*) y la aplicación **no se cierra** | Aprobado | [Ver captura](capturas/17_error_conexion_controlado.png) |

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

### Prueba 7 — Disponibilidad semanal y servicios asignados por estilista
![Disponibilidad de estilista](capturas/07_estilista_horarios.png)

### Pruebas 8 y 10 — Cita agendada y citas consecutivas sin choque (`#5` y `#6`)
![Cita agendada](capturas/08_cita_agendada.jpg)

### Prueba 12 — Validación de día sin horario laboral del estilista
![Estilista no trabaja ese día](capturas/12_estilista_no_trabaja.png)

### Prueba 17 — Manejo controlado de error de conexión/credenciales MySQL
![Error controlado MySQL](capturas/17_error_conexion_controlado.png)
