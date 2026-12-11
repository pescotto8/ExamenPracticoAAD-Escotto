# Planning — Taller mecánico

## Objetivo
Aplicación Java de consola para que un taller mecánico gestione sus **clientes** y las
**citas** que concierta con ellos. Los datos de partida llegan en `data/clientes.json`.
Usuarios: recepcionista, mecánico y gerente (historias H1–H9).

## Alcance
- Incluye: lectura de JSON y generación de agenda en texto (ficheros), importación y
  consultas con JDBC, y gestión de clientes/citas con Hibernate, sobre MySQL.
- `Main` prueba cada historia en orden partiendo de la BD vacía (recrea el esquema al arrancar).
- Fuera de alcance: menú interactivo, interfaz gráfica, autenticación.

## Requisitos funcionales (historias de usuario)

| RF | Historia | Servicio | Puntos | Estado |
|---|---|---|---|---|
| RF1 | H1 leerClientes: cargar `clientes.json` en memoria | FicherosService | 1,25 | [x] |
| RF2 | H2 generarAgenda: fichero de texto con las citas de un día, ordenadas por nombre de cliente (nombre + motivo); si no hay citas, el fichero lo indica | FicherosService | 1,75 | [x] |
| RF3 | H3 importarClientes: insertar en BD solo clientes inexistentes (mismo nombre + persona de contacto); 2ª ejecución inserta 0 | JdbcService | 1,25 | [x] |
| RF4 | H4 registrarCita: insertar cita de un cliente existente y actualizar su `ultima_cita` en una transacción | JdbcService | 1 | [x] |
| RF5 | H5 facturacionPorCliente: importe total facturado por cada cliente (por id) | JdbcService | 0,75 | [x] |
| RF6 | H6 guardarClienteConCitas: guardar cliente nuevo + sus citas en una sola operación | HibernateService | 1 | [x] |
| RF7 | H7 buscarFichaCompleta: ficha de un cliente con todas sus citas | HibernateService | 0,75 | [x] |
| RF8 | H8 moverCita: pasar una cita (id) a otro cliente (id) conservando fecha, motivo e importe | HibernateService | 1,25 | [x] |
| RF9 | H9 citasCaras: citas con importe > mínimo, con fecha, motivo, importe, nombre y contacto del cliente, de mayor a menor importe | HibernateService | 1 | [x] |

Requisitos no funcionales del enunciado:
- RNF1: tres servicios independientes, **cada uno gestiona su propia conexión**
  (`FicherosService` → `Path`; `JdbcService` → `DataSource` HikariCP; `HibernateService` → `SessionFactory`).
- RNF2: `Main` prueba cada historia en orden con la BD vacía.
- RNF3: commits atómicos, al menos uno por historia + su prueba, mensaje `H<n> <nombreHistoria>`.
- RNF4: clases pedidas: `Main`, modelo `Cliente`, repositorio `ClienteRepo`, y tests.

## Arquitectura
Tres capas con inyección de dependencias por constructor (DI manual en `Main`):

```
Main (presentación: muestra por consola el resultado de cada historia)
  │
  ├── FicherosService ──────────────► data/clientes.json, data/agenda_<fecha>.txt (Jackson + NIO)
  ├── JdbcService(DataSource) ──────► MySQL (PreparedStatement, transacciones)
  └── HibernateService(ClienteRepo, CitaRepo)
                     └── ClienteRepoImpl / CitaRepoImpl(SessionFactory) ──► MySQL (Hibernate, HQL)
```

Paquetes (`com.escotto.taller`):
```
Main.java
model/        Cliente, Cita (entidades JPA + POJOs Jackson), dto/ FacturacionCliente, CitaCaraDTO (records)
repository/   ClienteRepo, CitaRepo (interfaces) + ClienteRepoImpl, CitaRepoImpl (Hibernate)
service/      FicherosService, JdbcService, HibernateService
config/       DatabaseConfig (HikariCP, singleton), HibernateUtil (SessionFactory, singleton)
exception/    DataAccessException, FicheroException, NotFoundException (unchecked)
```

Decisiones:
- El enunciado organiza los servicios **por tecnología**: `JdbcService` contiene el
  acceso JDBC (PreparedStatement + `mapRow` centralizado), porque H4 necesita que la
  inserción de la cita y el UPDATE del cliente compartan la misma `Connection` (transacción).
- En Hibernate se aplica el patrón **Repository** (`ClienteRepo` pedido por el enunciado
  + `CitaRepo` para H8/H9, por SRP). El servicio depende de las interfaces (DIP).
- El esquema lo crea `schema.sql` (ejecutado por JDBC al arrancar `Main`); Hibernate usa
  `hbm2ddl.auto=validate` para no pisarlo.
- Credenciales por variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`), nunca en el repo.

## Clases y responsabilidades

| Clase | Capa | Responsabilidad |
|---|---|---|
| `Main` | Presentación | Monta dependencias, recrea el esquema y ejecuta H1–H9 en orden mostrando resultados |
| `Cliente` | Modelo | Entidad cliente (nombre, persona de contacto, última cita) con lista de citas (1:N) |
| `Cita` | Modelo | Entidad cita (fecha, motivo, importe) perteneciente a un cliente (N:1) |
| `FacturacionCliente` | Modelo (DTO record) | Resultado de H5: id de cliente + total facturado |
| `CitaCaraDTO` | Modelo (DTO record) | Resultado de H9: fecha, motivo, importe, nombre cliente, contacto |
| `FicherosService` | Servicio | H1 leer JSON (Jackson + JavaTimeModule), H2 escribir agenda (NIO) |
| `JdbcService` | Servicio/Datos | H3 importar, H4 registrar cita (transacción), H5 facturación; crear esquema |
| `HibernateService` | Servicio | H6–H9: reglas y validaciones (cliente/cita existen) usando los repos |
| `ClienteRepo` / `ClienteRepoImpl` | Repositorio | persist, find con citas (JOIN FETCH), merge de clientes |
| `CitaRepo` / `CitaRepoImpl` | Repositorio | find de cita, consulta HQL de citas caras |
| `DatabaseConfig` | Config | Singleton `HikariDataSource` a partir de variables de entorno |
| `HibernateUtil` | Config | Singleton `SessionFactory` (`hibernate.cfg.xml` + credenciales de entorno) |
| `DataAccessException`, `FicheroException`, `NotFoundException` | Excepción | Envolver `SQLException`/`IOException`; recurso inexistente |

## Flujo principal
1. `Main` crea `FicherosService(Path data/)`, `JdbcService(DatabaseConfig.getDataSource())`,
   `HibernateService(new ClienteRepoImpl(sf), new CitaRepoImpl(sf))`.
2. `jdbcService.crearEsquema()` → ejecuta `schema.sql` (DROP + CREATE) → BD vacía.
3. H1 `leerClientes()` → `List<Cliente>` en memoria → se muestran.
4. H2 `generarAgenda(clientes, fecha)` → `data/agenda_<fecha>.txt` (y una fecha sin citas).
5. H3 `importarClientes(clientes)` dos veces → muestra N insertados y luego 0.
6. H4 `registrarCita(idCliente, cita)` → INSERT cita + UPDATE `ultima_cita` (commit/rollback).
7. H5 `facturacionPorCliente()` → lista de `FacturacionCliente`.
8. H6 `guardarClienteConCitas(cliente)` → `persist` en cascada.
9. H7 `buscarFichaCompleta(id)` → cliente con citas (`Optional`).
10. H8 `moverCita(idCita, idClienteDestino)` → cambia la FK en una transacción.
11. H9 `citasCaras(importeMinimo)` → HQL con JOIN, `order by importe desc`.

## Estructura de datos
- `List<Cliente>` (`ArrayList`) para los datos leídos del JSON; cada `Cliente` tiene `List<Cita>`.
- Stream API para H2: `flatMap` de clientes → citas, `filter` por fecha, `sorted` por nombre de cliente.
- `LocalDate` para fechas (Jackson + `JavaTimeModule`, formato `yyyy-MM-dd`); `BigDecimal` para importes.
- Persistencia: JSON (entrada), texto plano (agenda), MySQL (tablas `clientes` y `citas`, ver `entities.md`).

## Fases y entregables

| Fase | Tareas | Commit |
|---|---|---|
| 0 | pom.xml, .gitignore, estructura de paquetes | `Estructura inicial del proyecto Maven y .gitignore` |
| 0 | planning.md, entities.md, CLAUDE.md | `Plan de diseño inicial` |
| 1 | Modelo `Cliente`/`Cita`, `clientes.json` | `Modelo Cliente y Cita` |
| 1 | H1 + test | `H1 leerClientes` |
| 1 | H2 + test | `H2 generarAgenda` |
| 2 | DatabaseConfig, schema.sql | `Configuración de la conexión JDBC` |
| 2 | H3 / H4 / H5 + tests | `H3 importarClientes`, `H4 registrarCita`, `H5 facturacionPorCliente` |
| 3 | HibernateUtil, hibernate.cfg.xml | `Configuración de Hibernate` |
| 3 | H6 / H7 / H8 / H9 + tests | `H6 guardarClienteConCitas` … `H9 citasCaras` |
| 4 | Main completo, README, estado del plan | `Main con todas las historias`, `README` |

## Dependencias
JDK 27, Maven, MySQL 8 (localhost:3308), Jackson databind + jsr310, mysql-connector-j,
HikariCP, Hibernate ORM 7, Lombok; tests: JUnit 5, H2 en memoria.

## Estado
- [x] Enunciado analizado y plan redactado
- [x] Implementación H1–H9, cada una con su commit y sus tests (30 tests JUnit 5, H2 en memoria)
- [x] README
- [x] Ejecución de `Main` contra MySQL real (H1–H9 en orden con la BD vacía) y etiqueta de entrega `v1.0.0`

Cambios respecto al plan inicial:
- `clientes.json` trae además `tipo`, `fechaAlta` y `telefonoContacto`: se añadieron al modelo y a la tabla.
- Credenciales por variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`), como en las plantillas de clase.
- Tablas en singular (`cliente`, `cita`) en la BD `taller_clientes`, según el script SQL del alumno.
- H4: `ultima_cita` toma la fecha más reciente (`GREATEST`), para no retroceder si se registra una cita antigua.
- H6: `ultima_cita` del cliente nuevo se calcula a partir de su cita más reciente.
- Anexo C no disponible: formato de agenda propio (cabecera con la fecha + `cliente - motivo` por línea).
