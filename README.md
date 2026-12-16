# Peluquería Laurita — Agenda y gestión (DSY1102)

Aplicación de escritorio desarrollada en **Java 21**, **JavaFX (FXML)**, **Maven** y **MySQL (JDBC)** para **Peluquería Laurita** (atención de lunes a domingo con estilistas en horarios rotativos), como Evaluación Final Transversal de **DSY1102 · Desarrollo Orientado a Objetos**.

**Integrantes:**
- Jonathan Garrido
- Camila Echeverría

---

## Funcionalidades implementadas

- **Agenda y citas (`cita-view.fxml`):** agendamiento de citas seleccionando cliente, estilista, fecha y hora en bloques de 15 minutos, uno o más servicios (cargando precio y duración por defecto) y productos opcionales. Valida horario del estilista, anticipación mínima de 1 hora, servicios asignados al estilista y control anti-choque de horarios mediante transacción SQL. Permite confirmar, marcar atendida (descuenta stock en transacción), cancelar o eliminar indicando motivo.
- **Clientes (`cliente-view.fxml`):** CRUD completo con validación de RUT chileno (dígito verificador), teléfono y correo, buscador y selección de motivo al eliminar.
- **Catálogo de servicios (`servicio-view.fxml`):** CRUD completo de servicios con categoría, precio en CLP, duración en múltiplos de 15 minutos, búsqueda y asignación directa de estilistas que realizan cada servicio.
- **Estilistas (`estilista-view.fxml`):** CRUD completo de estilistas con especialidad, servicios asignados y configuración de disponibilidad semanal visualizando las fechas del mes.

---

## Requisitos previos

- **JDK 21** o superior.
- **MySQL Server 8.0.16** o superior (necesario para aplicar restricciones `CHECK`).
- **IntelliJ IDEA** (o Maven Wrapper incluido: `mvnw.cmd` / `./mvnw`).

---

## Configuración de base de datos (MySQL)

1. Abre **MySQL Workbench** conectado como administrador (`root`).
2. Abre el archivo `scripts/mySQL_peluqueria.sql` (o ejecuta `scripts/01_schema.sql` seguido de `scripts/02_datos_prueba.sql`).
3. En `scripts/mySQL_peluqueria.sql`, reemplaza `'TU_CLAVE_AQUI'` por la contraseña que elijas para el usuario `peluqueria_user`.
4. Ejecuta el script completo. Esto crea la base `peluqueria_db`, las 10 tablas, las restricciones, el usuario `peluqueria_user` y los datos de prueba.

---

## Configuración segura de credenciales (sin subir contraseñas a Git)

El archivo `src/main/resources/config.properties` está excluido en `.gitignore` para no exponer contraseñas en el repositorio.

1. En `src/main/resources/`, copia `config.example.properties` y renómbralo a **`config.properties`**.
2. Completa tu contraseña de MySQL en `config.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/peluqueria_db?useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Santiago&allowPublicKeyRetrieval=true
db.user=peluqueria_user
db.password=TU_CLAVE_AQUI
```

---

## Cómo ejecutar el proyecto

### Desde la terminal (Windows)
```powershell
.\mvnw.cmd javafx:run
```

### Desde IntelliJ IDEA
1. Abre la carpeta `peluqueria` con **File → Open**.
2. Espera a que Maven cargue las dependencias.
3. Ejecuta la clase `cl.duoc.peluqueria.App` o corre `.\mvnw.cmd javafx:run` en la terminal de IntelliJ.

---

## Estructura del proyecto

```text
peluqueria/
├─ pom.xml
├─ README.md
├─ .gitignore
├─ docs/
│  └─ HISTORY_BOARD.md
├─ scripts/
│  ├─ 01_schema.sql
│  ├─ 02_datos_prueba.sql
│  ├─ 03_estilista_servicio.sql
│  └─ mySQL_peluqueria.sql
└─ src/main/
   ├─ java/
   │  ├─ module-info.java
   │  └─ cl/duoc/peluqueria/
   │     ├─ App.java
   │     ├─ model/        (Persona, Cliente, Estilista, Servicio, Producto, Cita, ItemCita, enums)
   │     ├─ exception/    (PersistenciaException, HorarioNoDisponibleException, StockInsuficienteException)
   │     ├─ util/         (Validaciones, Entradas, Mensajes)
   │     ├─ database/     (DatabaseConnection)
   │     ├─ dao/          (Interfaces DAO e implementaciones ...DaoMySql con PreparedStatement)
   │     ├─ service/      (CitaService)
   │     └─ controller/   (MainController, CitaController, ClienteController, ServicioController, EstilistaController)
   └─ resources/
      ├─ config.example.properties
      └─ cl/duoc/peluqueria/view/ (main-view.fxml, cita-view.fxml, cliente-view.fxml, servicio-view.fxml, estilista-view.fxml)
```
