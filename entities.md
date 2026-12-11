# Entidades

Base de datos `taller_clientes` (script en `sql/taller_clientes.sql`).

## Cliente (tabla `cliente`)

| Atributo | Tipo Java | Columna | Restricciones |
|---|---|---|---|
| id | `Integer` | `id` | PK, AUTO_INCREMENT |
| nombre | `String` | `nombre` | NOT NULL, VARCHAR(80) |
| tipo | `String` | `tipo` | NOT NULL, VARCHAR(30) ("Empresa" / "Particular") |
| fechaAlta | `LocalDate` | `fecha_alta` | DATE |
| personaContacto | `String` | `persona_contacto` | NOT NULL, VARCHAR(80) |
| telefonoContacto | `String` | `telefono_contacto` | VARCHAR(20) |
| ultimaCita | `LocalDate` | `ultima_cita` | DATE |
| citas | `List<Cita>` | — | `@OneToMany(mappedBy = "cliente", cascade = ALL)` |

Un cliente "ya existe" si coinciden nombre y persona de contacto (H3). Se comprueba
en `JdbcService` con un SELECT antes de insertar.

## Cita (tabla `cita`)

| Atributo | Tipo Java | Columna | Restricciones |
|---|---|---|---|
| id | `Integer` | `id` | PK, AUTO_INCREMENT |
| fecha | `LocalDate` | `fecha` | NOT NULL |
| motivo | `String` | `motivo` | VARCHAR(100) |
| importe | `BigDecimal` | `importe` | NOT NULL, DECIMAL(8,2) |
| cliente | `Cliente` | `cliente_id` | NOT NULL, FK → `cliente(id)`, `@ManyToOne` |

Relaciones: Cliente 1:N Cita (`mappedBy = "cliente"`, FK `cliente_id`).
El `toString()` de `Cita` excluye `cliente` para evitar la referencia circular. En JSON, el
campo `cliente` se ignora (`@JsonIgnore`).

## DTOs (records, no persistidos)
- `FacturacionCliente(int clienteId, BigDecimal total)`: resultado de H5.
- `CitaCaraDTO(LocalDate fecha, String motivo, BigDecimal importe, String nombreCliente, String personaContacto)`: resultado de H9.

## Diagrama E-R
```
CLIENTE (id PK, nombre, tipo, fecha_alta, persona_contacto, telefono_contacto, ultima_cita)
    1
    │
    N
CITA (id PK, fecha, motivo, importe, cliente_id FK → cliente.id)
```

## Scripts SQL
- `sql/taller_clientes.sql`: crea la base de datos y las tablas, para hacerlo a mano.
- `src/main/resources/schema.sql`: las mismas tablas, con `DROP TABLE IF EXISTS` delante.
  `Main` lo ejecuta al arrancar para partir de la base de datos vacía.

Los `id` que trae `clientes.json` no se reutilizan al importar: la base de datos genera los
suyos (AUTO_INCREMENT).
