# AGENTS.md — Examen práctico de Acceso a Datos (2º DAM)

Instrucciones para el asistente de IA en este proyecto. Solo se puede usar lo visto en los
apuntes del módulo (T1–T5). Nada de Spring Boot, Gradle ni otras tecnologías.

## Forma de trabajar
1. Leer el enunciado y numerar las historias de usuario (H1…H9).
2. Planificar antes de programar: `planning.md` (requisitos, clases, flujo y fases) y
   `entities.md` (tablas y relaciones). El alumno revisa el plan.
3. Implementar historia a historia, con su test y un commit cada una.
4. Verificar que compila, que pasan los tests y que `Main` funciona contra MySQL.

## Stack
- Java 27 + Maven. Lombok (`@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`).
- Ficheros: Jackson (`ObjectMapper` + `JavaTimeModule`) y `java.nio.file`.
- JDBC: HikariCP, `PreparedStatement`, transacciones con `setAutoCommit(false)`/`commit`/`rollback`.
- Hibernate: `hibernate.cfg.xml`, `HibernateUtil` singleton, patrón Repository, HQL con `createQuery`.
- MySQL en Docker (puerto 3308, BD `taller_clientes`). Tests con JUnit 5 y H2 en memoria.
- Logging con `java.util.logging`.

## Reglas de código
- Tres capas: `Main` → servicios → JDBC / repositorios. Dependencias por constructor.
- Los servicios dependen de interfaces (`ClienteRepo`, `CitaRepo`, `DataSource`).
- Siempre `PreparedStatement` con `?` y `try-with-resources`.
- `SQLException`, `HibernateException` e `IOException` se envuelven en excepciones propias.
- Credenciales solo por variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`), nunca en el repo.
- Código sin comentarios ni Javadoc, con nombres claros y métodos cortos.
- Usar lo de las plantillas de clase: `createQuery`, `inTransaction`, `FetchType.EAGER`,
  `System.getenv` en bloque `static`. Evitar alternativas más avanzadas que no se hayan visto.

## Commits
- Un commit por historia con el formato del enunciado: `H1 leerClientes`, `H2 generarAgenda`…
- El resto de commits, atómicos y con mensaje descriptivo en español.
- Sin línea `Co-Authored-By`.
