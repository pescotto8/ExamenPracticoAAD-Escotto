# CLAUDE.md — Examen práctico de Acceso a Datos (2º DAM)

Instrucciones permanentes para el agente de IA en este proyecto. Todo lo que se haga
aquí debe seguir **solo** lo visto en los apuntes del módulo (T1, T1.5, T2, T3, T4, T5).
No introducir tecnologías que no estén en los apuntes (nada de Spring Boot, Gradle, etc.).

## Objetivo

Resolver el enunciado del examen práctico con una aplicación Java de consola, bien
diseñada y documentada, maximizando la nota según esta rúbrica:

| Criterio | Peso | Qué se evalúa |
|---|---|---|
| C1. Plan de diseño inicial y arquitectura | 30% | Lista de elementos: clases, responsabilidades, flujo principal, arquitectura y estructura de datos |
| C2. Requisitos funcionales | 30% | Requisitos cumplidos / requisitos totales |
| C3. Buenas prácticas y coherencia con lo visto en clase | 20% | Claridad, buenas prácticas y metodologías de trabajo vistas en clase |
| C4. Organización del repositorio y proyecto | 20% | Organización, README, commits, artefactos de IA, entrega y despliegue |

## Flujo de trabajo obligatorio (Plan → Build, T1.5)

1. **Leer el enunciado entero** y listar los requisitos funcionales numerados (RF1, RF2…).
2. **Modo Plan (sin tocar código)**: escribir `planning.md` y `entities.md` (ver plantillas
   abajo) → esto es el C1 (30%). Primer commit: `docs: plan de diseño inicial`.
3. Revisar el plan con el alumno antes de implementar.
4. **Modo Build**: implementar capa a capa (model → dao/repository → service → presentación),
   con un commit atómico por paso.
5. **Verificar**: ¿compila? ¿pasan los tests? ¿cumple cada RF? ¿sigue las convenciones?
6. Actualizar `planning.md` (estado de cada RF) y `README.md`. Commit final.

Nunca al revés: primero se planifica, luego se construye.

## Stack (solo lo de los apuntes)

- **Java moderno** (JDK instalado: 27). Maven como gestor (`pom.xml`, GAV). Si el proyecto
  es IntelliJ "plano" (`.iml`), convertirlo a Maven al empezar. `mvn` no está en el PATH:
  usar el Maven integrado de IntelliJ o el wrapper.
- **Persistencia según pida el enunciado**:
  - Ficheros (T3): `java.nio.file` (`Path`, `Files`), `BufferedReader/Writer`,
    `Properties`, CSV (Apache Commons CSV / OpenCSV), JSON/XML con Jackson
    (`ObjectMapper`, `XmlMapper`), serialización con `ObjectOutputStream` + `Serializable`.
  - JDBC (T4): `DataSource` + HikariCP, `PreparedStatement`, patrón DAO, H2 para tests.
  - ORM (T5): Hibernate (`hibernate-core`), JPA Jakarta, `hibernate.cfg.xml`,
    `HibernateUtil` singleton, patrón Repository, HQL.
  - BD: MySQL (`mysql-connector-j`) / PostgreSQL / H2.
- **Lombok** (`@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`), scope `provided`.
- **Logging** con `java.util.logging` (`Logger.getLogger(X.class.getName())`), niveles INFO/WARNING/SEVERE.
- **Tests**: JUnit 5 (+ H2 en memoria para DAO; Mockito para servicios).

## Arquitectura (T1): 3 capas + SOLID

Estructura de paquetes por capas (dominio inverso):

```
com.escotto.<app>/
├── Main.java                 # arranque, monta dependencias (DI manual por constructor)
├── model/  (o entity/)       # entidades / POJOs / records
├── dao/  (o repository/)     # interfaces DAO + implementaciones (JDBC/Hibernate/ficheros)
├── service/                  # lógica de negocio y validaciones
├── controller/ o ui/         # presentación: menú de consola, lectura con Scanner
├── exception/                # excepciones propias (p. ej. DatabaseException, NotFoundException)
└── config/  (o util/)        # DatabaseConfig (HikariCP) / HibernateUtil
```

Flujo: Presentación (controlador/menú) → Servicio (reglas) → DAO/Repository (datos) → BD/ficheros.

Reglas:
- **SRP**: cada clase una responsabilidad. El menú no hace SQL; el DAO no valida negocio.
- **OCP / DIP**: los servicios dependen de **interfaces** DAO, no de implementaciones.
- **Inyección de dependencias por constructor** (campos `private final`). Nada de `new` de
  DAOs dentro del servicio.
- **ISP**: interfaces pequeñas: `DAO<T, ID>` genérico + interfaz específica por entidad.
- **DRY**: mapeo centralizado en `mapRow(ResultSet)`; nada de código copiado.
- **Patrones**: Singleton (`HibernateUtil`/`DatabaseConfig`), Factory si hay varias
  implementaciones, Builder (Lombok `@Builder`), DAO/Repository.
- Bajo acoplamiento, alta cohesión.

## Plantillas del código de clase

### DAO JDBC (T4)
```java
public interface DAO<T, ID> {
    T save(T t);
    Optional<T> findById(ID id);
    List<T> findAll();
    boolean update(T t);
    boolean delete(ID id);
}

public interface UsuarioDAO extends DAO<Usuario, Integer> {
    Optional<Usuario> findByEmail(String email);
}

public class UsuarioDaoImpl implements UsuarioDAO {
    private final DataSource dataSource;
    public UsuarioDaoImpl(DataSource dataSource) { this.dataSource = dataSource; }

    @Override
    public Optional<Usuario> findById(Integer id) {
        String sql = "SELECT * FROM usuarios WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error al buscar usuario por id", e);
        }
    }

    private Usuario mapRow(ResultSet rs) throws SQLException {
        return Usuario.builder()
                .id(rs.getInt("id"))
                .nombre(rs.getString("nombre"))
                .build();
    }
}
```
- Siempre `PreparedStatement` con `?` (nunca concatenar SQL → SQL Injection).
- `try-with-resources` para `Connection`, `PreparedStatement`, `ResultSet`.
- INSERT con `Statement.RETURN_GENERATED_KEYS` para recuperar el id autoincremental.
- UPDATE/DELETE siempre con `WHERE`; `executeUpdate()` devuelve filas afectadas.
- Transacciones: `setAutoCommit(false)` → `commit()` / `rollback()` en el catch.
- No exponer `SQLException` fuera del DAO: envolver en excepción propia (unchecked).
- Capturar excepciones específicas (`SQLIntegrityConstraintViolationException`…) antes que la genérica.
- DDL con `Statement.execute()`.

### DatabaseConfig con HikariCP (T4)
```java
public class DatabaseConfig {
    private static HikariDataSource dataSource;
    static {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(System.getenv("DB_URL"));
        config.setUsername(System.getenv("DB_USER"));
        config.setPassword(System.getenv("DB_PASSWORD"));
        config.setMaximumPoolSize(10);
        dataSource = new HikariDataSource(config);
    }
    public static DataSource getDataSource() { return dataSource; }
    public static void close() { if (dataSource != null && !dataSource.isClosed()) dataSource.close(); }
}
```
**Nunca credenciales en el código ni en el repo**: variables de entorno o
`application.properties` excluido en `.gitignore` (subir un `application.properties.example`).

### Hibernate (T5)
- `pom.xml`: `org.hibernate.orm:hibernate-core`, `com.mysql:mysql-connector-j`, `org.projectlombok:lombok` (provided).
- `src/main/resources/hibernate.cfg.xml`: `connection.url`, `connection.driver_class`,
  `dialect`, `show_sql`, y un `<mapping class="..."/>` por entidad (ni más ni menos).
- `HibernateUtil` singleton:
```java
public class HibernateUtil {
    private static final SessionFactory sessionFactory;
    static {
        sessionFactory = new Configuration().configure()
                .setProperty("hibernate.connection.username", System.getenv("hibernate_username"))
                .setProperty("hibernate.connection.password", System.getenv("hibernate_password"))
                .buildSessionFactory();
    }
    public static SessionFactory getSessionFactory() { return sessionFactory; }
}
```
- Entidad:
```java
@Data @NoArgsConstructor @AllArgsConstructor
@Entity @Table(name = "studio")
public class Studio implements Serializable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(name = "name") private String name;

    @OneToMany(mappedBy = "studio", cascade = CascadeType.PERSIST, fetch = FetchType.EAGER)
    @ToString.Exclude
    private List<Movie> movies = new ArrayList<>();

    public void addMovie(Movie movie) { movie.setStudio(this); movies.add(movie); }
}
// Lado N: @ManyToOne @JoinColumn(name = "studio_id") private Studio studio;
// + toString() sin la referencia circular (evita StackOverflowError)
```
- Operaciones: `persist`, `find`/`get`, `merge`, `remove`; consultas HQL con
  `session.createQuery("from Studio where name = :n", Studio.class).setParameter("n", x).list()`.
- Transacciones con `sessionFactory.inTransaction(session -> ...)` y lecturas con `inSession(...)`.
- Estados: transitorio → persistente (persist) → separado (close/evict) → merge; eliminado (remove).
- `@Transient` para campos calculados no persistidos; LAZY puede dar `LazyInitializationException`.
- Repository: interfaz + implementación con `SessionFactory` inyectada por constructor.

### Ficheros (T3)
- `Path`/`Files` (NIO) para leer/escribir; `Files.lines` para ficheros grandes.
- `try-with-resources` siempre; tratar `IOException` (y `ClassNotFoundException` al deserializar).
- JSON: `new ObjectMapper().writeValue(file, lista)` / `readValue(file, new TypeReference<List<X>>(){})`.
- Rutas relativas al proyecto (carpeta `data/`), nunca absolutas de mi PC.

### Java moderno y calidad (T2)
- `record` para DTOs/valores inmutables (validación en constructor compacto).
- Lambdas y Stream API para filtrar/ordenar/agrupar; `Optional` en lugar de `null`.
- Colecciones adecuadas: `ArrayList`, `HashMap`, `HashSet` (con `equals/hashCode`).
- Excepciones: checked vs unchecked; excepciones propias con mensaje claro.
- Logging con JUL en vez de `printStackTrace()`; `System.out` solo para la UI de consola.
- **Javadoc** (`/** */` con `@param`, `@return`, `@throws`) en interfaces y métodos públicos.
- Nombres descriptivos, métodos cortos, sin anidamiento profundo (evitar deuda cognitiva).

### Tests (T4/T5)
- JUnit 5 + H2 en memoria para DAO: `@BeforeEach` crea conexión y tabla, `@AfterEach` limpia y cierra.
- Nombre: `metodo_escenario_resultadoEsperado` (p. ej. `insertar_productoValido_seGuardaEnBD`).
- Por método: insertar (normal, id generado), buscarPorId (existe / no existe),
  listarTodos (vacía / con elementos), actualizar, eliminar.
- Servicios con Mockito: `mock`, `when(...).thenReturn(...)`, `verify(...)`, simular excepciones.

## Repositorio y Git (T1.5) — C4

- Ramas: `main` estable; trabajo en `feature/xxx` (GitHub Flow) o commits directos si el
  examen lo pide simple. La rama local actual se llama `master` y la principal es `main`.
- **Conventional Commits**, atómicos, en español:
  `feat: añadir DAO de alumnos`, `fix: ...`, `docs: ...`, `test: ...`, `refactor: ...`, `chore: ...`.
- `.gitignore`: `target/`, `out/`, `.idea/` (salvo lo mínimo), `*.log`, credenciales
  (`.env`, `application.properties` con contraseñas). Nunca subir secretos.
- `README.md`: qué hace, requisitos, cómo configurar (variables de entorno / script SQL),
  cómo compilar y ejecutar (`mvn clean package`, `mvn exec:java` o desde IntelliJ),
  cómo lanzar tests, estructura del proyecto, decisiones de diseño, uso de IA.
- Artefactos de IA versionados: `CLAUDE.md` (este archivo), `planning.md`, `entities.md`.
- Script SQL de creación de la BD en `src/main/resources/schema.sql` (o `sql/`).
- Entrega/despliegue: que compile desde cero con `mvn clean package`; etiqueta final
  `git tag -a v1.0.0 -m "Entrega examen"`; push al remoto que indique el profesor.

## Plantilla `planning.md` (C1)

```
# Planning — <nombre app>
## Objetivo            (qué se construye y para quién)
## Alcance             (qué incluye / qué queda fuera)
## Requisitos funcionales  (RF1..RFn, con estado [ ] / [x])
## Arquitectura        (3 capas + diagrama de paquetes + flujo principal)
## Clases y responsabilidades  (tabla: clase | capa | responsabilidad)
## Flujo principal     (paso a paso desde el menú hasta la BD y vuelta)
## Estructura de datos (colecciones usadas y por qué; formato de persistencia)
## Fases y entregables (fase | tareas | commit asociado)
## Dependencias        (JDK, Maven, BD, librerías)
## Estado              (completado / pendiente)
```

## Plantilla `entities.md` (C1)

```
# Entidades
## <Entidad>
| Atributo | Tipo Java | Columna | Restricciones |
Relaciones: (1:N con X, mappedBy..., FK x_id)
```
+ script SQL / diagrama E-R textual.

## Checklist final antes de entregar

- [ ] Todos los RF del enunciado implementados y marcados en `planning.md`.
- [ ] Compila y los tests pasan.
- [ ] Sin credenciales en el código ni en el historial de git.
- [ ] Sin `Statement` con concatenación, sin recursos sin cerrar, sin `printStackTrace`.
- [ ] Javadoc en interfaces y servicios.
- [ ] README completo; `planning.md`, `entities.md`, `CLAUDE.md` en la raíz.
- [ ] Historial de commits limpio y descriptivo; tag de entrega; push hecho.
- [ ] El alumno entiende todo el código (la IA asiste, no sustituye).
