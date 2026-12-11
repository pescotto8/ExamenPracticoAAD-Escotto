# Taller mecánico — Examen práctico de Acceso a Datos (2º DAM)

Aplicación Java de consola para que un taller mecánico gestione sus **clientes** y las
**citas** que concierta con ellos. Los datos de partida están en `data/clientes.json`.
Resuelve las historias de usuario H1–H9 con tres servicios independientes:

| Servicio | Tecnología | Historias |
|---|---|---|
| `FicherosService` | Jackson (JSON) + NIO (texto) | H1 leerClientes, H2 generarAgenda |
| `JdbcService` | JDBC + HikariCP, `PreparedStatement`, transacciones | H3 importarClientes, H4 registrarCita, H5 facturacionPorCliente |
| `HibernateService` | Hibernate ORM 7 + JPA, patrón Repository, HQL | H6 guardarClienteConCitas, H7 buscarFichaCompleta, H8 moverCita, H9 citasCaras |

Cada servicio gestiona su propia conexión: un `Path` al directorio de datos, un `DataSource`
y una `SessionFactory`, que se inyectan por constructor.

## Requisitos
- JDK 27
- Maven 3.9+ (o el Maven integrado de IntelliJ)
- MySQL 8. Por defecto `localhost:3308`; la base de datos `taller_clientes` se crea sola con `createDatabaseIfNotExist`, o a mano con `sql/taller_clientes.sql`.

## Configuración
Las credenciales **no están en el repositorio**: se leen de variables de entorno.

| Variable | Ejemplo |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3308/taller_clientes?createDatabaseIfNotExist=true` |
| `DB_USER` | `root` |
| `DB_PASSWORD` | la tuya |

En IntelliJ se ponen en *Run → Edit Configurations → Environment variables*. JDBC usa las
tres; Hibernate toma la URL de `hibernate.cfg.xml` y el usuario y la contraseña de `DB_USER`
y `DB_PASSWORD`.

El esquema (`src/main/resources/schema.sql`) lo ejecuta `Main` al arrancar: borra y crea
las tablas `cliente` y `cita`, para que la prueba parta de la base de datos vacía.

## Compilar, ejecutar y probar
```bash
mvn clean package        # compila y pasa los tests
mvn exec:java            # ejecuta Main (prueba H1..H9 en orden)
mvn test                 # solo los tests
```
Desde IntelliJ también se puede ejecutar `com.escotto.taller.Main` directamente. El
directorio de trabajo tiene que ser la raíz del proyecto.

Los tests (JUnit 5) no necesitan MySQL: usan **H2 en memoria**. `JdbcServiceTest` usa un
`DataSource` H2 en modo MySQL y `HibernateServiceTest` una `SessionFactory` H2 con `create-drop`.

## Estructura
```
src/main/java/com/escotto/taller/
├── Main.java                  arranque, DI manual y prueba de H1..H9
├── model/                     Cliente, Cita (entidades JPA + POJOs Jackson)
│   └── dto/                   FacturacionCliente, CitaCaraDTO (records)
├── repository/                ClienteRepo, CitaRepo (interfaces) + *Impl (Hibernate)
├── service/                   FicherosService, JdbcService, HibernateService
├── config/                    DatabaseConfig (HikariCP), HibernateUtil
└── exception/                 DataAccessException, FicheroException, NotFoundException
src/main/resources/            schema.sql, hibernate.cfg.xml
src/test/java/...              FicherosServiceTest, JdbcServiceTest, HibernateServiceTest
data/clientes.json             datos de partida (las agendas generadas no se versionan)
```

## Decisiones de diseño
- **Arquitectura en 3 capas + SOLID**: `Main` (presentación) → servicios (reglas) →
  JDBC / repositorios (datos). Los servicios dependen de interfaces (`ClienteRepo`, `CitaRepo`,
  `DataSource`) recibidas por constructor (DIP), lo que permite probarlos con H2.
- **H2 generarAgenda**: Stream API (`flatMap` → `filter` por fecha → `sorted` por nombre de
  cliente) y escritura con `BufferedWriter`. Si no hay citas, el fichero lo indica.
- **H3 importarClientes**: un cliente existe si coinciden nombre y persona de contacto
  (se comprueba con un SELECT antes de insertar). Se importan también sus citas, y todo va en
  una transacción. La segunda importación inserta 0.
- **H4 registrarCita**: el `UPDATE` de `ultima_cita` y el `INSERT` de la cita comparten conexión
  con `setAutoCommit(false)`, y se hace `commit` o `rollback`.
- **H5**: `LEFT JOIN` + `SUM` + `GROUP BY`, así los clientes sin citas aparecen con 0.
- **H6**: `persist` en cascada (`CascadeType.ALL`) del cliente y sus citas en una transacción.
- **H7**: las citas del cliente son `FetchType.EAGER`, así la ficha sale con todas sus citas sin
  `LazyInitializationException`; el servicio las ordena por fecha.
- **H8**: se busca la cita y el cliente destino, se cambia la relación y se hace `merge`.
  Fecha, motivo e importe no se tocan.
- **H9**: HQL `from Cita where importe > :minimo order by importe desc`; el servicio convierte cada
  cita en un record `CitaCaraDTO` con un stream.
- Excepciones propias unchecked que envuelven `SQLException`, `HibernateException` e `IOException`.
  Logging con `java.util.logging`.

## Uso de IA
He usado Claude Code como asistente, con las reglas de `AGENTS.md`. El plan de diseño se entrega
en papel; la IA redactó un borrador inicial (`planning.md`, ya retirado del repositorio) y
`entities.md`, y escribió la mayor parte del código y de los tests, historia a historia.

Mi parte:
- Escribí el enunciado en el proyecto y aporté `clientes.json`.
- Diseñé el esquema de la base de datos (`sql/taller_clientes.sql`): tablas `cliente` y `cita`,
  tipos y tamaños de columna. Monté MySQL en Docker.
- Revisé el código y pedí cambiar lo que no habíamos visto en clase por lo de los apuntes:
  `createQuery` en vez de `createSelectionQuery`, `FetchType.EAGER` en vez de `join fetch`, sin
  `select new` en HQL, `System.getenv` en un bloque `static`, `UPDATE` simple en H4, sin `@TempDir`
  ni dependencias extra.
- Decidí los nombres de las tablas, quitar comentarios y Javadoc y el formato de los commits.
- Configuré la ejecución en IntelliJ y comprobé que `Main` funciona contra MySQL.

El historial de commits sigue el formato del enunciado: un commit por historia (`H<n> <nombre>`)
con su prueba.
