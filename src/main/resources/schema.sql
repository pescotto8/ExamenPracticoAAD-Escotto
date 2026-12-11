-- Esquema de la BD del taller. Main lo ejecuta al arrancar para partir de la BD vacía.
DROP TABLE IF EXISTS citas;
DROP TABLE IF EXISTS clientes;

CREATE TABLE clientes (
    id                INT AUTO_INCREMENT PRIMARY KEY,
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
