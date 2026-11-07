DROP DATABASE IF EXISTS bd_servipc;
CREATE DATABASE bd_servipc CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_servipc;

CREATE TABLE roles (
  id_rol INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(25) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE usuarios (
  id_usuario INT AUTO_INCREMENT PRIMARY KEY,
  id_rol INT NOT NULL,
  nombre_completo VARCHAR(120) NOT NULL,
  usuario VARCHAR(50) NOT NULL UNIQUE,
  clave_hash VARCHAR(255) NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT chk_usr_nombre CHECK (TRIM(nombre_completo) <> ''),
  CONSTRAINT fk_usr_rol FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
) ENGINE=InnoDB;

CREATE TABLE clientes (
  id_cliente INT AUTO_INCREMENT PRIMARY KEY,
  nombre_completo VARCHAR(120) NOT NULL,
  identificacion VARCHAR(30) NULL UNIQUE,
  telefono VARCHAR(25) NOT NULL,
  correo VARCHAR(150) NULL,
  direccion VARCHAR(250) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT chk_cli_nombre CHECK (TRIM(nombre_completo) <> '')
) ENGINE=InnoDB;

CREATE TABLE equipos (
  id_equipo INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente INT NOT NULL,
  tipo VARCHAR(40) NOT NULL,
  marca VARCHAR(60) NOT NULL,
  modelo VARCHAR(80) NOT NULL,
  numero_serie VARCHAR(80) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT chk_eq_tipo CHECK (tipo IN ('LAPTOP','ESCRITORIO','IMPRESORA','RED','OTRO')),
  CONSTRAINT fk_eq_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id_cliente)
) ENGINE=InnoDB;

CREATE TABLE tipos_servicio (
  id_tipo_servicio INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(60) NOT NULL UNIQUE,
  activo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE tickets (
  id_ticket INT AUTO_INCREMENT PRIMARY KEY,
  id_equipo INT NOT NULL,
  id_tipo_servicio INT NOT NULL,
  id_receptor INT NOT NULL,
  id_tecnico INT NULL,
  falla_reportada TEXT NOT NULL,
  observaciones_ingreso TEXT NULL,
  prioridad VARCHAR(10) NOT NULL DEFAULT 'MEDIA',
  estado VARCHAR(20) NOT NULL DEFAULT 'RECIBIDO',
  costo_estimado DECIMAL(10,2) NULL,
  fecha_ingreso DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_finalizacion DATETIME NULL,
  fecha_entrega DATETIME NULL,
  CONSTRAINT chk_tk_prioridad CHECK (prioridad IN ('BAJA','MEDIA','ALTA')),
  CONSTRAINT chk_tk_estado CHECK (estado IN ('RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION','REPARADO','NO_REPARADO','ENTREGADO')),
  CONSTRAINT chk_tk_costo CHECK (costo_estimado IS NULL OR costo_estimado >= 0),
  CONSTRAINT chk_tk_falla CHECK (TRIM(falla_reportada) <> ''),
  CONSTRAINT fk_tk_equipo FOREIGN KEY (id_equipo) REFERENCES equipos(id_equipo),
  CONSTRAINT fk_tk_tipo FOREIGN KEY (id_tipo_servicio) REFERENCES tipos_servicio(id_tipo_servicio),
  CONSTRAINT fk_tk_receptor FOREIGN KEY (id_receptor) REFERENCES usuarios(id_usuario),
  CONSTRAINT fk_tk_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuarios(id_usuario),
  INDEX idx_tk_estado (estado),
  INDEX idx_tk_fecha (fecha_ingreso),
  INDEX idx_tk_tecnico (id_tecnico)
) ENGINE=InnoDB;

CREATE TABLE diagnosticos (
  id_ticket INT PRIMARY KEY,
  id_tecnico INT NOT NULL,
  fecha_diagnostico DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  descripcion TEXT NOT NULL,
  repuestos_requeridos TEXT NULL,
  costo_revision DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  CONSTRAINT chk_dg_costo CHECK (costo_revision >= 0),
  CONSTRAINT fk_dg_ticket FOREIGN KEY (id_ticket) REFERENCES tickets(id_ticket),
  CONSTRAINT fk_dg_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuarios(id_usuario)
) ENGINE=InnoDB;

CREATE TABLE reparaciones (
  id_ticket INT PRIMARY KEY,
  id_tecnico INT NOT NULL,
  fecha_inicio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  trabajo_realizado TEXT NOT NULL,
  mano_obra DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  CONSTRAINT chk_rp_mano CHECK (mano_obra >= 0),
  CONSTRAINT fk_rp_ticket FOREIGN KEY (id_ticket) REFERENCES tickets(id_ticket),
  CONSTRAINT fk_rp_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuarios(id_usuario)
) ENGINE=InnoDB;

CREATE TABLE repuestos (
  id_repuesto INT AUTO_INCREMENT PRIMARY KEY,
  codigo VARCHAR(30) NOT NULL UNIQUE,
  nombre VARCHAR(100) NOT NULL,
  costo_referencia DECIMAL(10,2) NOT NULL,
  stock_minimo INT NOT NULL DEFAULT 0,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT chk_rs_costo CHECK (costo_referencia >= 0),
  CONSTRAINT chk_rs_min CHECK (stock_minimo >= 0)
) ENGINE=InnoDB;

CREATE TABLE repuestos_reparacion (
  id_uso INT AUTO_INCREMENT PRIMARY KEY,
  id_ticket INT NOT NULL,
  id_repuesto INT NOT NULL,
  cantidad INT NOT NULL,
  costo_unitario DECIMAL(10,2) NOT NULL,
  CONSTRAINT chk_rr_cant CHECK (cantidad > 0),
  CONSTRAINT chk_rr_costo CHECK (costo_unitario >= 0),
  CONSTRAINT uq_rr_ticket_repuesto UNIQUE (id_ticket, id_repuesto),
  CONSTRAINT fk_rr_reparacion FOREIGN KEY (id_ticket) REFERENCES reparaciones(id_ticket),
  CONSTRAINT fk_rr_repuesto FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto)
) ENGINE=InnoDB;

CREATE TABLE movimientos_inventario (
  id_movimiento INT AUTO_INCREMENT PRIMARY KEY,
  id_repuesto INT NOT NULL,
  id_usuario INT NOT NULL,
  id_uso INT NULL UNIQUE,
  tipo VARCHAR(20) NOT NULL,
  cantidad INT NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  observacion VARCHAR(250) NULL,
  CONSTRAINT chk_mv_tipo CHECK (tipo IN ('ENTRADA','SALIDA','AJUSTE_POSITIVO','AJUSTE_NEGATIVO')),
  CONSTRAINT chk_mv_cant CHECK (cantidad > 0),
  CONSTRAINT fk_mv_repuesto FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto),
  CONSTRAINT fk_mv_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario),
  CONSTRAINT fk_mv_uso FOREIGN KEY (id_uso) REFERENCES repuestos_reparacion(id_uso),
  INDEX idx_mv_repuesto (id_repuesto)
) ENGINE=InnoDB;

CREATE TABLE historial_estados (
  id_historial INT AUTO_INCREMENT PRIMARY KEY,
  id_ticket INT NOT NULL,
  id_usuario INT NOT NULL,
  estado VARCHAR(20) NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  observacion VARCHAR(250) NULL,
  CONSTRAINT chk_hs_estado CHECK (estado IN ('RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION','REPARADO','NO_REPARADO','ENTREGADO')),
  CONSTRAINT fk_hs_ticket FOREIGN KEY (id_ticket) REFERENCES tickets(id_ticket),
  CONSTRAINT fk_hs_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario),
  INDEX idx_hs_ticket (id_ticket)
) ENGINE=InnoDB;

-- ===== Vistas (datos calculados, nunca guardados) =====
CREATE VIEW v_stock AS
SELECT r.id_repuesto, r.codigo, r.nombre, r.stock_minimo,
       COALESCE(SUM(CASE WHEN m.tipo IN ('ENTRADA','AJUSTE_POSITIVO') THEN m.cantidad
                         ELSE -m.cantidad END), 0) AS existencia
FROM repuestos r LEFT JOIN movimientos_inventario m ON m.id_repuesto = r.id_repuesto
GROUP BY r.id_repuesto, r.codigo, r.nombre, r.stock_minimo;

CREATE VIEW v_costo_ticket AS
SELECT t.id_ticket,
       COALESCE(d.costo_revision, 0) AS costo_revision,
       COALESCE(rp.mano_obra, 0) AS mano_obra,
       COALESCE((SELECT SUM(rr.cantidad * rr.costo_unitario)
                 FROM repuestos_reparacion rr WHERE rr.id_ticket = t.id_ticket), 0) AS costo_repuestos,
       COALESCE(d.costo_revision, 0) + COALESCE(rp.mano_obra, 0) +
       COALESCE((SELECT SUM(rr.cantidad * rr.costo_unitario)
                 FROM repuestos_reparacion rr WHERE rr.id_ticket = t.id_ticket), 0) AS costo_total
FROM tickets t
LEFT JOIN diagnosticos d ON d.id_ticket = t.id_ticket
LEFT JOIN reparaciones rp ON rp.id_ticket = t.id_ticket;

-- ===== Catálogos iniciales =====
INSERT INTO roles (nombre) VALUES ('ADMINISTRADOR'),('GERENTE'),('TECNICO'),('RECEPCIONISTA');
INSERT INTO tipos_servicio (nombre) VALUES
 ('Mantenimiento preventivo'),('Mantenimiento correctivo'),('Reparación'),('Instalación de software');