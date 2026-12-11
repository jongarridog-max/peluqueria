# Plan y Tabla de Pruebas Funcionales

**Proyecto:** Peluquería — Agenda y gestión (DSY1102)  
**Integrantes:** Jonathan Garrido y Camila Echeverría  
**Entorno probado:** Java 21, JavaFX 21.0.5, MySQL 8, IntelliJ IDEA

> **Cómo completar la columna de evidencia:** al ejecutar cada caso en la aplicación, guarden la captura en `docs/capturas/` (por ejemplo `prueba_01.png`) o péguenla directamente al pasar el informe a Word/PDF.

---

## 1. Pruebas de módulos CRUD y validaciones

| N.º | Módulo | Caso de prueba | Resultado esperado | Estado | Evidencia / captura |
|---|---|---|---|---|---|
| 1 | Servicios | Abrir la pestaña **Catálogo de servicios** al iniciar la app | Se cargan los 12 servicios iniciales desde MySQL con precio en CLP, duración y estilistas asignados | Probado | *[Pegar captura]* |
| 2 | Servicios | Registrar un servicio nuevo (ej. *Manicure*, categoría *Tratamiento*, `$10.000`, `60 min`) marcando estilistas | Se guarda en MySQL, aparece en la tabla y queda visible automáticamente en **Agenda y citas** | Probado | *[Pegar captura]* |
| 3 | Servicios | Editar precio o estilistas de un servicio existente y presionar **Guardar cambios** | Los cambios se actualizan en la tabla y persisten al cerrar y volver a abrir la app | Probado | *[Pegar captura]* |
| 4 | Servicios | Intentar registrar un servicio con duración `50` o precio `"abc"`, o con nombre repetido | Muestra alerta roja clara (múltiplo de 15 / número entero / valor único) y no guarda datos inválidos | Probado | *[Pegar captura]* |
| 5 | Clientes | Registrar un cliente nuevo con RUT inválido (ej. `12345678-0`) o correo sin `@` | `Validaciones` rechaza el dato con mensaje claro y el cliente no se inserta | Por evidenciar | *[Pegar captura]* |
| 6 | Clientes | Registrar un cliente válido, buscarlo por nombre/RUT y luego eliminarlo eligiendo motivo (*Por cancelación de hora*, *No confirmó hora* o *No se presentó*) | Se registra, se encuentra en el filtro y al eliminar solicita el motivo antes de borrarlo | Por evidenciar | *[Pegar captura]* |
| 7 | Estilistas | Registrar un estilista nuevo configurando su disponibilidad semanal (con fechas del mes) y sus servicios asignados | Se guarda en `estilista`, `horario_estilista` y `estilista_servicio`, y aparece disponible en **Agenda y citas** | Probado | *[Pegar captura]* |

---

## 2. Pruebas de citas, reglas de negocio y transacciones

| N.º | Módulo | Caso de prueba | Resultado esperado | Estado | Evidencia / captura |
|---|---|---|---|---|---|
| 8 | Citas | Agendar cita normal (cliente existente, estilista disponible, servicio asignado, fecha futura con más de 1 hora de anticipación) | Se guarda en `cita` y `cita_servicio`, aparece en la tabla de agenda con duración y total calculados | Probado | *[Pegar captura]* |
| 9 | Citas | Intentar agendar otra cita con el mismo estilista que se cruce con el horario de una cita existente (ej. cita 11:00–12:15, intentar a las 11:30) | Rechazada por `HorarioNoDisponibleException`: *"ya tiene una cita que se cruza con ese horario"* (`rollback`) | Por evidenciar | *[Pegar captura]* |
| 10 | Citas | Agendar con el mismo estilista justo al término de la cita anterior (ej. 12:15) | Se permite porque una termina exactamente cuando la otra empieza | Por evidenciar | *[Pegar captura]* |
| 11 | Citas | Intentar agendar un servicio que se pasa de la hora de cierre del estilista (ej. 60 min empezando a las 18:30 con cierre a las 19:00) | Rechazada: *"La cita queda fuera del horario de..."* | Por evidenciar | *[Pegar captura]* |
| 12 | Citas | Intentar agendar un domingo (día sin horario para el estilista) | Rechazada: *"no trabaja ese día"* | Probado | *[Pegar captura]* |
| 13 | Citas | Intentar asignar a un estilista un servicio que no tiene asignado (desmarcando el filtro) | Rechazada con mensaje claro indicando que el estilista no tiene asignado ese servicio | Por evidenciar | *[Pegar captura]* |
| 14 | Citas | Agendar cita con menos de 1 hora de anticipación o en el pasado | Rechazada por `CitaService`: *"La cita debe agendarse con al menos 1 hora de anticipación."* | Por evidenciar | *[Pegar captura]* |
| 15 | Citas | Cancelar una cita indicando motivo (*Por cancelación de hora*, *No confirmó hora* o *No se presentó*) y agendar otra en el mismo horario | La cita cambia a `Cancelada` o `No asistió` y el horario queda libre para agendar la nueva cita | Por evidenciar | *[Pegar captura]* |
| 16 | Citas / Stock | Marcar como **Atendida** una cita con producto con stock suficiente vs. con stock insuficiente | Con stock: cambia a `Atendida` y descuenta stock en MySQL. Sin stock: lanza `StockInsuficienteException` y hace `rollback` (ni el estado ni el stock cambian) | Por evidenciar | *[Pegar captura]* |
| 17 | Conexión | Apagar el servicio de MySQL e intentar operar desde la interfaz | Muestra mensaje de error de conexión controlado en pantalla y la aplicación **no se cierra** | Por evidenciar | *[Pegar captura]* |
