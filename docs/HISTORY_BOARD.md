# History Board — Peluquería Laurita (Agenda y gestión)

**Asignatura:** DSY1102 · Desarrollo Orientado a Objetos (Evaluación Final Transversal)  
**Caso de negocio:** Peluquería Laurita (lunes a domingo, horarios rotativos por estilista)  
**Equipo:** Jonathan Garrido y Camila Echeverría  
**Motor de base de datos:** MySQL 8 (JDBC)  
**Tecnologías:** Java (JDK 26, target Java 21), Maven, JavaFX, FXML

---

## 1. Resumen por etapas (formato oficial del enunciado)

| Fecha / etapa | Tarea y evidencia | Responsable(s) | Estado / bloqueo | Siguiente paso |
|---|---|---|---|---|
| **Análisis** | Definición del caso de peluquería, problema, actores (recepcionista, estilista, cliente), requisitos funcionales y criterios de aceptación (`README.md`, entrevistas y revisión de precios/duraciones). | Jonathan Garrido y Camila Echeverría | Hecho | Pasar a diseño de tablas y clases |
| **Diseño** | Modelo relacional en MySQL (10 tablas con llaves, `UNIQUE` y `CHECK`), diagrama de clases con herencia (`Persona` → `Cliente`/`Estilista`), interfaz (`Cobrable`), polimorfismo (`ItemCita`) y arquitectura por capas (`scripts/01_schema.sql`, commits `44ea4e4`, `97bdb48`). | Jonathan Garrido y Camila Echeverría | Hecho | Construir proyecto base y capas |
| **Construcción — Base y BD** | Creación del proyecto Maven + JavaFX (`pom.xml`, `module-info.java`), `.gitignore`, `config.example.properties` y scripts SQL con datos de prueba (commits `09d9a82`, `44ea4e4`). | Jonathan Garrido | Hecho | Implementar modelo y validaciones |
| **Construcción — Modelo y utilidades** | Excepciones personalizadas, validaciones de RUT chileno/correo/teléfono, enums, `Persona`, `Cliente`, `Estilista`, `Servicio`, `Producto`, `Cita` e `ItemCita` (commits `f41f6bb`, `97bdb48`). | Camila Echeverría | Hecho | Conectar MySQL y programar DAOs |
| **Construcción — Conexión, DAO y Service** | `DatabaseConnection`, `BaseDao`, `CrudDAO`, implementaciones `*DaoMySql` con `PreparedStatement` y `try-with-resources`, transacciones de cita/stock y `CitaService` (commit `a4dc84e`). | Jonathan Garrido | Hecho | Construir pantallas FXML y controladores |
| **Construcción — Interfaz Servicios** | Pantalla `servicio-view.fxml` y `ServicioController` con CRUD completo, filtro de búsqueda, botón Actualizar y asignación de estilistas por servicio (commit `d7bb797`). | Camila Echeverría | Hecho | Construir módulos de clientes y estilistas |
| **Construcción — Interfaz Clientes y Estilistas** | Pantallas `cliente-view.fxml` y `estilista-view.fxml` con CRUD, motivo al eliminar clientes y disponibilidad semanal con fechas del mes (commit `28141d7`). | Camila Echeverría (vistas) y Jonathan Garrido (DAOs/horarios) | Hecho | Integrar pantalla principal y agenda de citas |
| **Construcción — Agenda de Citas** | Pantalla `cita-view.fxml`, `CitaController`, `main-view.fxml` y `MainController` con recarga automática, cálculo de duración/precio, **Modificar cita** con ventana de disponibilidad y bloqueo de feriados irrenunciables (commit `203717a` y mejoras posteriores). | Jonathan Garrido y Camila Echeverría | Hecho | Documentar ejecución y realizar pruebas |
| **Pruebas** | Plan de pruebas funcionales ejecutado al 100% (`docs/PRUEBAS.md`): **20 casos aprobados** con capturas reales en `docs/capturas/` (MySQL, CRUDs, RUT, choques, modificación de cita, bloqueo de feriados, stock y error sin MySQL). | Jonathan Garrido y Camila Echeverría | Hecho | Adjuntar informe en formato final para entrega |
| **Cierre** | `README.md`, History Board actualizado, hoja de estilos `styles.css` (commit `b22c66a`) e informe final completo (`docs/INFORME.md`). | Jonathan Garrido y Camila Echeverría | En curso | Ensayar exposición de 10 minutos |

---

## 2. Tablero detallado de tareas y trazabilidad

| ID | Etapa | Tarea | Responsable | Estado | Evidencia |
|---|---|---|---|---|---|
| T-01 | Análisis | Definir problema, actores y catálogo inicial de servicios | Ambos | Hecho | `README.md`, `scripts/02_datos_prueba.sql` |
| T-02 | Diseño | Diseñar esquema relacional y restricciones en MySQL | Jonathan Garrido | Hecho | Commit `44ea4e4` (`scripts/01_schema.sql`) |
| T-03 | Diseño | Diseñar jerarquía de clases, interfaz `Cobrable` y enums | Camila Echeverría | Hecho | Commit `97bdb48` (`model/`) |
| T-04 | Construcción | Configurar proyecto Maven JavaFX 21 y `module-info.java` | Jonathan Garrido | Hecho | Commit `09d9a82` (`pom.xml`, `module-info.java`) |
| T-05 | Construcción | Implementar `Validaciones` (RUT, correo, teléfono), `Entradas`, `Mensajes` y excepciones | Camila Echeverría | Hecho | Commit `f41f6bb` (`util/`, `exception/`) |
| T-06 | Construcción | Implementar `DatabaseConnection`, `BaseDao`, DAOs MySQL y `CitaService` | Jonathan Garrido | Hecho | Commit `a4dc84e` (`database/`, `dao/`, `service/`) |
| T-07 | Construcción | Crear CRUD de Servicios y asignación de estilistas | Camila Echeverría | Hecho | Commit `d7bb797` (`servicio-view.fxml`, `ServicioController.java`) |
| T-08 | Construcción | Crear CRUD de Clientes (con motivo al eliminar) y Estilistas (con horarios semanales) | Ambos | Hecho | Commit `28141d7` (`cliente-view.fxml`, `estilista-view.fxml`) |
| T-09 | Construcción | Crear pantalla de Agenda de Citas y navegación por pestañas | Ambos | Hecho | Commit `203717a` (`cita-view.fxml`, `main-view.fxml`) |
| T-10 | Cierre | Documentar configuración en `README.md` y actualizar History Board | Ambos | Hecho | `README.md`, `docs/HISTORY_BOARD.md` |
| T-11 | Pruebas | Ejecutar plan de pruebas funcionales y adjuntar las 20 capturas reales | Ambos | Hecho | `docs/PRUEBAS.md` y `docs/capturas/` |
| T-12 | Construcción | Implementar reprogramación de citas (disponibilidad), feriados irrenunciables, colación `13:00–14:00` y botón único **Cancelar cita** | Ambos | Hecho | `CitaService`, `CitaController`, `FeriadoDAO`, `EstilistaController` |
| T-13 | Cierre | Aplicar diseño visual CSS, finalizar informe y preparar exposición | Ambos | En curso | Commit `b22c66a` (`styles.css`), `docs/INFORME.md` |

---

## 3. Cambios de alcance, dificultades y cómo se resolvieron

1. **Error de conexión inicial (`config.properties` no encontrado y error 1045 de MySQL):**
   - *Causa:* Se había editado `config.example.properties` en vez de crear `config.properties`, y el usuario `peluqueria_user` tenía una contraseña distinta en MySQL.
   - *Solución:* Se creó `src/main/resources/config.properties` (ignorado en `.gitignore`), se actualizó la clave de `peluqueria_user` con `ALTER USER` en MySQL y se documentó el paso en `README.md`.
2. **Servicios nuevos no visibles en Agenda y asignación flexible de estilistas:**
   - *Causa:* Al principio solo existía una columna `especialidad` por estilista, por lo que un servicio nuevo (como *manicure* o un nuevo servicio de *barbería*) no se podía asignar libremente a estilistas específicos, y al cambiar de pestaña no se recargaba la lista.
   - *Solución:* Se agregó la tabla `estilista_servicio` (`scripts/03_estilista_servicio.sql`), casillas para asignar estilistas desde `Catálogo de servicios` y `Estilistas`, y recarga automática al cambiar de pestaña en `MainController`.
3. **Estilistas nuevos sin horario disponible:**
   - *Causa:* Al crear un estilista nuevo en la interfaz, no tenía registros en `horario_estilista` y `Agenda y citas` mostraba "El estilista no trabaja ese día".
   - *Solución:* Se agregó en la pestaña `Estilistas` la configuración de disponibilidad semanal (Lunes a Domingo con horas de inicio y término) y un selector de semana que muestra las fechas exactas del mes para evitar confusiones.
4. **Registro de motivo al cancelar citas o eliminar clientes:**
   - *Causa:* Se necesitaba diferenciar el motivo al dar de baja una cita o cliente.
   - *Solución:* Se añadió un selector de motivo (*Por cancelación de hora*, *No confirmó hora*, *No se presentó*) mediante `Mensajes.elegirMotivo(...)`, registrando `NO_ASISTIO` en citas cuando el cliente no se presentó.
5. **Trabajo en programación en pareja desde un solo equipo:**
   - *Causa:* El computador personal de Camila Echeverría presentó fallas técnicas durante el desarrollo.
   - *Acuerdo:* Se continuó trabajando en conjunto (programación en pareja) desde el equipo de Jonathan Garrido, registrando a ambos integrantes como coautores en los commits y manteniendo comprensión completa del proyecto para la defensa.
6. **Reprogramación de citas, feriados irrenunciables, colación y simplificación de cancelación:**
   - *Causa:* Al revisar la operación diaria de Peluquería Laurita se detectó que cambiar una hora obligaba a borrar y recrear la cita, faltaba bloquear feriados irrenunciables y la hora de colación (`13:00` a `14:00`), y tener dos botones (*Cancelar* y *Eliminar*) resultaba confuso.
   - *Solución:* Se incorporó **Modificar cita** (con ventana de días y horas libres reales del estilista), **Bloquear día feriado** (`feriado_bloqueado`), el bloqueo automático de colación `13:00–14:00` en `CitaService` y `Estilistas`, y un único botón **Cancelar cita** que pide motivo y elimina la reserva de la agenda.
