# Entidades

## Cliente (tabla `clientes`)

| Atributo | Tipo Java | Columna | Restricciones |
|---|---|---|---|
| id | `Integer` | `id` | PK, AUTO_INCREMENT |
| nombre | `String` | `nombre` | NOT NULL, VARCHAR(100) |
| personaContacto | `String` | `persona_contacto` | NOT NULL, VARCHAR(100) |
| ultimaCita | `LocalDate` | `ultima_cita` | NULL |
| citas | `List<Cita>` | — | `@OneToMany(mappedBy = "cliente", cascade = ALL)` |

Restricción: `UNIQUE (nombre, persona_contacto)` → un cliente "ya existe" si coinciden
nombre y persona de contacto (H3).

## Cita (tabla `citas`)

| Atributo | Tipo Java | Columna | Restricciones |
|---|---|---|---|
| id | `Integer` | `id` | PK, AUTO_INCREMENT |
| fecha | `LocalDate` | `fecha` | NOT NULL |
| motivo | `String` | `motivo` | NOT NULL, VARCHAR(255) |
| importe | `BigDecimal` | `importe` | NOT NULL, DECIMAL(10,2) |
| cliente | `Cliente` | `cliente_id` | FK → `clientes(id)`, `@ManyToOne` |

Relaciones: Cliente 1:N Cita (`mappedBy = "cliente"`, FK `cliente_id`).
`toString()` de `Cita` excluye `cliente` (evita la referencia circular); en JSON el
campo `cliente` se ignora (`@JsonIgnore`).

## DTOs (records, no persistidos)
- `FacturacionCliente(int clienteId, BigDecimal total)` — H5.
- `CitaCaraDTO(LocalDate fecha, String motivo, BigDecimal importe, String nombreCliente, String personaContacto)` — H9.

## Diagrama E-R
```
CLIENTES (id PK, nombre, persona_contacto, ultima_cita)   UNIQUE(nombre, persona_contacto)
    1
    │
    N
CITAS (id PK, fecha, motivo, importe, cliente_id FK → clientes.id)
```

## Script SQL (`src/main/resources/schema.sql`)
```sql
DROP TABLE IF EXISTS citas;
DROP TABLE IF EXISTS clientes;

CREATE TABLE clientes (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    nombre           VARCHAR(100) NOT NULL,
    persona_contacto VARCHAR(100) NOT NULL,
    ultima_cita      DATE NULL,
    CONSTRAINT uq_cliente UNIQUE (nombre, persona_contacto)
);

CREATE TABLE citas (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    fecha      DATE NOT NULL,
    motivo     VARCHAR(255) NOT NULL,
    importe    DECIMAL(10,2) NOT NULL,
    cliente_id INT NOT NULL,
    CONSTRAINT fk_cita_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id)
);
```
