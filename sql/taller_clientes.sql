CREATE DATABASE IF NOT EXISTS taller_clientes;
USE taller_clientes;

CREATE TABLE cliente (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(80) NOT NULL,
  tipo VARCHAR(30) NOT NULL,
  fecha_alta DATE,
  persona_contacto VARCHAR(80) NOT NULL,
  telefono_contacto VARCHAR(20),
  ultima_cita DATE
);

CREATE TABLE cita (
  id INT AUTO_INCREMENT PRIMARY KEY,
  fecha DATE NOT NULL,
  motivo VARCHAR(100),
  importe DECIMAL(8,2) NOT NULL,
  cliente_id INT NOT NULL,
  FOREIGN KEY (cliente_id) REFERENCES cliente(id)
);
