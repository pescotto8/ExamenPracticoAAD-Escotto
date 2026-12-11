# Entidades

## Cliente (tabla `clientes`)

| Atributo | Tipo Java | Columna | Restricciones |
|---|---|---|---|
| id | `Integer` | `id` | PK, AUTO_INCREMENT |
| nombre | `String` | `nombre` | NOT NULL, VARCHAR(100) |
| tipo | `String` | `tipo` | VARCHAR(20) ("Empresa" / "Particular") |
| fechaAlta | `LocalDate` | `fecha_alta` | DATE |
| personaContacto | `String` | `persona_contacto` | NOT NULL, VARCHAR(100) |
| telefonoContacto | `String` | `telefono_contacto` | VARCHAR(20) |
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
CLIENTES (id PK, nombre, tipo, fecha_alta, persona_contacto, telefono_contacto, ultima_cita)   UNIQUE(nombre, persona_contacto)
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
    nombre            VARCHAR(100) NOT NULL,
    tipo              VARCHAR(20),
    fecha_alta        DATE,
    persona_contacto  VARCHAR(100) NOT NULL,
    telefono_contacto VARCHAR(20),
    ultima_cita       DATE NULL,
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

Nota: los `id` que trae `clientes.json` no se reutilizan al importar; la BD genera los suyos
(AUTO_INCREMENT). Por eso H3 identifica a un cliente por nombre + persona de contacto.
