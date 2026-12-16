# Informe Final — Sistema de Agenda y Gestión para Peluquería Laurita

**Asignatura:** DSY1102 · Desarrollo Orientado a Objetos  
**Evaluación:** Examen Final Transversal  
**Caso de negocio:** Peluquería Laurita  
**Integrantes:**
- Jonathan Garrido
- Camila Echeverría

**Tecnologías:** Java (JDK 26, compilado con target Java 21), Maven, JavaFX (FXML), JDBC y MySQL 8

---

## 1. Caso de uso, problema y actores

### 1.1 Problema
**Peluquería Laurita** atiende de **lunes a domingo** y cuenta con un equipo de estilistas que trabajan en **horarios rotativos**, con días libres y permisos que varían semana a semana. Al llevar las reservas de forma manual (cuaderno o mensajería) sin coordinar en un solo lugar esos turnos, días libres y permisos, el salón ha tenido múltiples inconvenientes con sus clientes:

- **Mala coordinación de fechas y turnos rotativos:** se agendan horas en días en que el estilista está libre o con permiso, generando reclamos, reprogramaciones de último minuto y pérdida de clientes.
- **Preferencia por estilistas de confianza:** muchos clientes frecuentes solo desean atenderse con un estilista en particular, pero sin una agenda centralizada no se visualiza con claridad qué días y horas atiende ese profesional ni qué servicios específicos realiza.
- **Choques de horarios y cálculo manual de duraciones:** cuando un cliente combina más de un servicio (por ejemplo, corte más tintura), el cálculo manual suele provocar cruces de citas o atenciones que se extienden fuera del horario de cierre.
- **Descontrol de bajas y stock:** falta de seguimiento sobre el motivo cuando se cancela o elimina una reserva (*por cancelación de hora*, *no confirmó hora* o *no se presentó*) y pérdida de trazabilidad del stock de productos vendidos en la atención.

### 1.2 Objetivo del sistema
Desarrollar una aplicación de escritorio en JavaFX conectada a MySQL para **Peluquería Laurita** que centralice el catálogo de servicios, el registro de clientes, la administración de estilistas (con su disponibilidad semanal de lunes a domingo mostrando las fechas del mes para reflejar turnos rotativos, días libres y permisos) y la agenda de citas, validando automáticamente horarios, servicios asignados, precios y stock mediante transacciones.

### 1.3 Actores
- **Recepcionista / Administrador (actor principal):** opera la aplicación para registrar clientes, administrar servicios, actualizar los horarios rotativos y días libres de cada estilista, agendar citas respetando la preferencia de estilista del cliente, gestionar cambios de estado (confirmada, atendida, cancelada o no asistió) y consultar la agenda.
- **Estilista (actor secundario):** cuenta con una especialidad, un listado editable de servicios asignados y una disponibilidad semanal rotativa (lunes a domingo) que determina en qué días y rangos horarios puede recibir reservas.
- **Cliente (actor indirecto):** solicita horas —muchas veces con su estilista de confianza—, se registra con sus datos de contacto validados (RUT chileno, teléfono con prefijo `+569` y correo) y asiste a las citas agendadas.

### 1.4 Historia de usuario principal (solicitud del cliente)
> **Como** dueña y administradora de **Peluquería Laurita**,  
> **quiero** un sistema de escritorio sencillo que me permita agregar, modificar y eliminar **estilistas** (con sus horarios rotativos, días libres y permisos de lunes a domingo), **clientes** (con sus datos validados y motivo en caso de cancelación o eliminación) y **servicios** (con sus precios, duraciones y estilistas asignados), además de **agendar citas** respetando el estilista elegido por cada cliente,  
> **para** terminar con la mala coordinación de fechas y turnos rotativos, evitar choques de horarios o reservas en días libres, calcular automáticamente tiempos y precios, y llevar un control ordenado del stock de productos.

**Criterios de aceptación acordados con el cliente:**
- Agregar, editar y sacar estilistas, definiendo qué días y horas trabaja cada uno según la semana y qué servicios realiza.
- Agregar, editar y sacar clientes (con RUT válido y teléfono con prefijo `+569`), indicando el motivo al dar de baja (*por cancelación de hora*, *no confirmó hora* o *no se presentó*).
- Agregar, editar y sacar servicios con su categoría, precio en CLP, duración en bloques de 15 minutos y estilistas asignados.
- Agendar citas eligiendo cliente, estilista, fecha/hora y servicios (cargando precio y duración por defecto), bloqueando automáticamente días libres, horas fuera de turno y choques de horario, y descontando stock al marcar la cita como atendida.

---

## 2. Requisitos funcionales

1. **Gestión de servicios (CRUD):** crear, listar, buscar, editar y eliminar servicios del catálogo (nombre, categoría, precio en CLP, duración en múltiplos de 15 minutos, estado activo y estilistas asignados).
2. **Gestión de clientes (CRUD):** crear, listar, buscar por nombre o RUT, editar y eliminar clientes con validación de dígito verificador de RUT chileno, formato de correo y teléfono, solicitando motivo al eliminar.
3. **Gestión de estilistas, horarios y feriados irrenunciables (CRUD):** crear, listar, buscar, editar y eliminar estilistas, configurando su especialidad, los servicios específicos que realiza, su disponibilidad semanal (días y horas de inicio/término, mostrando las fechas de la semana seleccionada) y el bloqueo de días feriados irrenunciables para todo el salón.
4. **Agendamiento, reprogramación y gestión de citas:**
   - Seleccionar cliente, estilista, fecha y hora en bloques de 15 minutos, o abrir la ventana **Ver disponibilidad** para elegir directamente un día y bloque libre del estilista.
   - Agregar uno o más servicios (cargando automáticamente su precio y duración por defecto) y productos opcionales.
   - Validar anticipación mínima de 1 hora, disponibilidad del estilista ese día y rango horario, bloqueo de feriados irrenunciables, horario de colación del salón (`13:00` a `14:00`), servicios asignados al estilista y ausencia de choques con otras citas.
   - **Modificar / reprogramar citas** pendientes o confirmadas abriendo automáticamente la ventana de días y horas disponibles del estilista y guardando los cambios en transacción.
   - Filtrar la agenda por fecha o ver próximas citas.
   - Cambiar estado de la cita (`Confirmada` o `Atendida` descontando stock) y **Cancelar cita** solicitando el motivo (*Por cancelación de hora*, *No confirmó hora* o *No se presentó*), eliminándola de la agenda para liberar el bloque.
5. **Manejo controlado de errores:** mostrar mensajes claros al usuario ante datos inválidos, registros duplicados, falta de stock o caída del servidor MySQL, sin cerrar la aplicación.

---

## 3. Modelo de dominio (Programación Orientada a Objetos)

Todas las entidades tienen sus atributos encapsulados (`private`) y validan sus reglas en constructores y setters mediante `Validaciones` (`IllegalArgumentException`):

- **Herencia y clase abstracta:** `Persona` (abstracta) concentra `id`, `rut`, `nombre`, `apellido`, `telefono`, `correo` y el método abstracto `getRol()`. De ella heredan `Cliente` (agrega `observaciones` y `fechaRegistro`) y `Estilista` (agrega `especialidad` y `activo`).
- **Interfaz:** `Cobrable` define `getId()`, `getNombre()` y `getPrecio()`. La implementan `Servicio` y `Producto`, permitiendo tratar ambos conceptos de forma uniforme en el detalle de una cita.
- **Polimorfismo:** `ItemCita` (abstracta) representa una línea de una cita y declara `getSubtotal()` y `getDuracionMin()`. `CitaServicio` devuelve el precio aplicado y la duración del servicio; `CitaProducto` devuelve `precioAplicado * cantidad` y duración `0` minutos (los productos no consumen tiempo de agenda).
- **Enums con comportamiento:** `CategoriaServicio`, `Especialidad` (con método `puedeAtender(CategoriaServicio)`) y `EstadoCita` (con `ocupaAgenda()`, donde `CANCELADA` y `NO_ASISTIO` liberan el horario).
- **Records:** `HorarioEstilista` (con `cubre(desde, hasta)`), `FeriadoBloqueado` (fecha y motivo del día bloqueado) y `CitaResumen` (proyección para la tabla de agenda).
- **Excepciones personalizadas:** `PersistenciaException`, `HorarioNoDisponibleException` y `StockInsuficienteException`.

---

## 4. Modelo de datos y selección del motor relacional

### 4.1 Por qué se eligió MySQL 8
Se seleccionó **MySQL 8 (motor InnoDB y juego de caracteres `utf8mb4`)** por las siguientes razones:
- Es un motor relacional estándar compatible con **JDBC** (`mysql-connector-j`) y ampliamente soportado en Windows e IntelliJ IDEA.
- A partir de MySQL 8.0.16 aplica restricciones **`CHECK`** (precios mayores a 0, duraciones múltiplos de 15 minutos, `hora_fin > hora_inicio`, estados válidos), reforzando las reglas de negocio directamente en la base de datos.
- Soporta **transacciones ACID** (`setAutoCommit(false)`, `commit`, `rollback` y bloqueo de filas con `FOR UPDATE`), indispensables para evitar citas a medias y para descontar stock de forma segura al marcar una cita como atendida.
- Cumple el requisito del examen al descartar SQLite.

### 4.2 Diagrama entidad-relación (11 tablas)

```mermaid
erDiagram
    CLIENTE ||--o{ CITA : solicita
    ESTILISTA ||--o{ CITA : atiende
    ESTILISTA ||--o{ HORARIO_ESTILISTA : tiene
    ESTILISTA ||--o{ ESTILISTA_SERVICIO : realiza
    SERVICIO ||--o{ ESTILISTA_SERVICIO : asignado_a
    CITA ||--o{ CITA_SERVICIO : incluye
    SERVICIO ||--o{ CITA_SERVICIO : detallado_en
    CITA ||--o{ CITA_PRODUCTO : vende
    PRODUCTO ||--o{ CITA_PRODUCTO : detallado_en
    CITA ||--o{ NOTIFICACION : genera

    CLIENTE {
        int id_cliente PK
        varchar rut UK
        varchar nombre
        varchar apellido
        varchar telefono
        varchar correo
        varchar observaciones
        date fecha_registro
    }
    ESTILISTA {
        int id_estilista PK
        varchar rut UK
        varchar nombre
        varchar apellido
        varchar telefono
        varchar correo
        varchar especialidad
        boolean activo
    }
    HORARIO_ESTILISTA {
        int id_horario PK
        int id_estilista FK
        tinyint dia_semana
        time hora_inicio
        time hora_fin
    }
    SERVICIO {
        int id_servicio PK
        varchar nombre UK
        varchar categoria
        int precio
        int duracion_min
        boolean activo
    }
    ESTILISTA_SERVICIO {
        int id_estilista PK,FK
        int id_servicio PK,FK
    }
    PRODUCTO {
        int id_producto PK
        varchar nombre UK
        varchar marca
        int precio
        int stock
    }
    CITA {
        int id_cita PK
        int id_cliente FK
        int id_estilista FK
        datetime fecha_hora_inicio
        datetime fecha_hora_fin
        varchar estado
        int total
        datetime creada_en
    }
    CITA_SERVICIO {
        int id_cita PK,FK
        int id_servicio PK,FK
        int precio_aplicado
        int duracion_aplicada
    }
    CITA_PRODUCTO {
        int id_cita PK,FK
        int id_producto PK,FK
        int cantidad
        int precio_aplicado
    }
    NOTIFICACION {
        int id_notificacion PK
        int id_cita FK
        varchar tipo
        datetime fecha_programada
        datetime fecha_envio
        varchar estado
        varchar error
    }
    FERIADO_BLOQUEADO {
        date fecha PK
        varchar motivo
    }
```

Los scripts SQL se encuentran en `scripts/mySQL_peluqueria.sql` (script completo ejecutable en un paso) y separados en `01_schema.sql`, `02_datos_prueba.sql` y `03_estilista_servicio.sql`.

---

## 5. Arquitectura por capas

```mermaid
flowchart LR
    V["Vistas FXML\n(view/)"] --> C["Controladores\n(controller/)"]
    C --> S["Servicios de negocio\n(service/)"]
    C --> D["Interfaces DAO\n(dao/)"]
    S --> D
    D --> M["Implementaciones MySQL\n(...DaoMySql)"]
    M --> DB["DatabaseConnection\n(database/)"]
    DB --> SQL[("MySQL 8\npeluqueria_db")]
```

- **Vista (`resources/cl/duoc/peluqueria/view/`):** archivos FXML (`main-view.fxml`, `cita-view.fxml`, `cliente-view.fxml`, `servicio-view.fxml`, `estilista-view.fxml`) sin lógica de negocio ni SQL.
- **Controladores (`controller/`):** reciben eventos de la interfaz, validan entradas y actualizan las tablas tras cada operación. `MainController` sincroniza la recarga automática al cambiar entre pestañas.
- **Capa de servicio (`service/CitaService.java`):** concentra las reglas de agendamiento y reprogramación (bloques de 15 minutos, anticipación mínima de 1 hora, bloqueo de feriados irrenunciables, horario de colación `13:00–14:00`, verificación del horario laboral del estilista y cálculo de días/horas libres).
- **Capa DAO (`dao/`):** define interfaces (`CrudDAO`, `ServicioDAO`, `ClienteDAO`, `EstilistaDAO`, `ProductoDAO`, `HorarioDAO`, `FeriadoDAO`, `CitaDAO`) e implementaciones MySQL que heredan de `BaseDao`. Todas las consultas usan **`PreparedStatement`** con parámetros `?` y **`try-with-resources`** para cerrar conexiones y resultados automáticamente.
- **Conexión (`database/DatabaseConnection.java`):** centraliza la lectura de `config.properties` y entrega conexiones JDBC.

---

## 6. Decisiones relevantes de diseño

1. **Precio y duración aplicados en la cita:** en `cita_servicio` y `cita_producto` se guardan `precio_aplicado` y `duracion_aplicada` del momento en que se agendó la cita, de modo que futuras modificaciones de tarifas no alteren el historial contable de citas pasadas.
2. **Transacciones con `commit` y `rollback`:**
   - Al agendar una cita (`CitaDaoMySql.insertar`), la verificación de solapamiento y las inserciones en `cita`, `cita_servicio` y `cita_producto` ocurren en una sola transacción.
   - Al marcar una cita como `ATENDIDA` (`CitaDaoMySql.cambiarEstado`), se bloquea la fila con `FOR UPDATE` y se descuenta el stock solo si `stock >= cantidad`; si algún producto no tiene stock suficiente, se ejecuta `rollback`.
3. **Configuración segura sin contraseñas en Git:** las credenciales se leen desde `src/main/resources/config.properties` (excluido en `.gitignore`), mientras que en el repositorio solo se versiona la plantilla `config.example.properties` y la guía en `README.md`.
4. **Asignación flexible estilista–servicio (`estilista_servicio`):** durante las pruebas se detectó que limitar a cada estilista a una sola categoría impedía asignar servicios nuevos (como *manicure* o servicios adicionales de *barbería*) a estilistas específicos; se incorporó la tabla `estilista_servicio` editable desde `Catálogo de servicios` y `Estilistas`.
5. **Disponibilidad semanal con fechas del mes y motivos de baja:** se agregó la edición de horarios semanales por estilista mostrando las fechas exactas de cada semana y un selector de motivo (*Por cancelación de hora*, *No confirmó hora*, *No se presentó*) al cancelar citas o eliminar clientes.
6. **Reprogramación de citas, feriados irrenunciables y horario de colación:** para evitar eliminar y recrear citas cuando un cliente pide cambio de hora, se agregó **Modificar cita** con una ventana modal que muestra solo los días y bloques libres del estilista; se incorporó la tabla `feriado_bloqueado` para bloquear días completos por feriados irrenunciables; se bloqueó automáticamente el horario de colación del salón (`13:00` a `14:00`, ocultándolo al agendar); y se unificó la baja en un único botón **Cancelar cita** que solicita motivo y limpia la agenda.

---

## 7. Pruebas realizadas

El detalle completo de los casos de prueba funcionales (CRUD, validaciones de RUT/correo/precio/duración, citas válidas, choque de horarios, fuera de horario, asignación de servicios, stock y manejo de error sin MySQL) y las capturas completas están documentados en **`docs/PRUEBAS.md`** (`docs/capturas/`).

### Evidencias principales de funcionamiento

**Esquema relacional verificado en MySQL (10 tablas):**  
![Tablas MySQL](capturas/00_mysql_tablas.jpg)

**Validación en Catálogo de servicios y diseño visual:**  
![Validación de servicios](capturas/04_validacion_duracion_servicio.jpg)

**Control anti-choque de horarios en Agenda y citas:**  
![Choque de horarios](capturas/09_choque_horarios.jpg)

**Cita marcada como Atendida con producto y descuento de stock:**  
![Cita atendida con stock](capturas/16_cita_atendida_stock.png)

**Manejo controlado con MySQL apagado (sin cierre inesperado):**  
![Error controlado MySQL](capturas/17_error_conexion_mysql_apagado.png)

**Modificación de cita con ventana de disponibilidad del estilista:**  
![Modificar cita](capturas/18_modificar_cita.jpg)

**Bloqueo de días feriados irrenunciables en Estilistas:**  
![Feriado bloqueado](capturas/19_feriado_bloqueado.jpg)

---

## 8. Contribución de cada integrante

La trazabilidad completa de tareas, evidencias y commits se encuentra en **`docs/HISTORY_BOARD.md`** y en el repositorio Git:

- **Jonathan Garrido:** configuración del proyecto Maven/JavaFX (`pom.xml`, `module-info.java`), diseño e implementación de los scripts SQL en MySQL (`01_schema.sql`, `02_datos_prueba.sql`, `03_estilista_servicio.sql`, `mySQL_peluqueria.sql`), `DatabaseConnection`, capa DAO (`BaseDao` y clases `*DaoMySql`), transacciones de citas/horarios, `CitaService`, `README.md` y publicación del repositorio GitHub.
- **Camila Echeverría:** diseño del modelo de dominio (herencia `Persona`, interfaz `Cobrable`, polimorfismo `ItemCita` y enums), validaciones (`Validaciones`, `Entradas`, `Mensajes`) y excepciones personalizadas, diseño de vistas FXML (`servicio-view.fxml`, `cliente-view.fxml`, `estilista-view.fxml`) y sus controladores, revisión funcional y elaboración conjunta del History Board, pruebas e informe.
- **Trabajo conjunto:** levantamiento del caso de uso, definición de reglas de negocio, integración de `Agenda y citas` con recarga automática, resolución de incidencias y preparación de pruebas e informe.

---

## 9. Conclusiones

El desarrollo permitió integrar de manera práctica los contenidos de DSY1102: modelado orientado a objetos con herencia, interfaces y polimorfismo; interfaz gráfica JavaFX con FXML y controladores separados; y persistencia relacional en MySQL mediante JDBC, `PreparedStatement`, patrón DAO y transacciones. El uso de Git y del History Board facilitó ordenar los avances, registrar dificultades reales y verificar la trazabilidad del trabajo en equipo.
