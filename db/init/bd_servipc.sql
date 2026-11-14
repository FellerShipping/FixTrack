-- ============================================================
-- FixTrack / ServiPC - Sistema de soporte técnico (aplicación Java)
-- Base de datos: bd_servipc   (MySQL 8.0, InnoDB, utf8mb4)
-- Contiene: 12 tablas, 3 vistas, 7 usuarios, 22 tickets y datos relacionados.
-- Contraseña de todos los usuarios de prueba: Cambiar123
-- (se guarda cifrada con PBKDF2 + sal, nunca en texto plano)
--
-- Docker ejecuta este archivo automáticamente la PRIMERA vez que se crea
-- el contenedor. Para volver a cargarlo desde cero:
--     docker compose down -v
--     docker compose up -d
-- ============================================================

CREATE DATABASE IF NOT EXISTS bd_servipc CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_servipc;

SET FOREIGN_KEY_CHECKS = 0;
DROP VIEW IF EXISTS v_tickets_detalle;
DROP VIEW IF EXISTS v_costo_ticket;
DROP VIEW IF EXISTS v_stock;
DROP TABLE IF EXISTS historial_estados;
DROP TABLE IF EXISTS movimientos_inventario;
DROP TABLE IF EXISTS repuestos_reparacion;
DROP TABLE IF EXISTS repuestos;
DROP TABLE IF EXISTS reparaciones;
DROP TABLE IF EXISTS diagnosticos;
DROP TABLE IF EXISTS tickets;
DROP TABLE IF EXISTS tipos_servicio;
DROP TABLE IF EXISTS equipos;
DROP TABLE IF EXISTS clientes;
DROP TABLE IF EXISTS usuarios;
DROP TABLE IF EXISTS roles;
SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- ESTRUCTURA
-- ============================================================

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

-- ============================================================
-- VISTAS (datos calculados; no se guardan, así no hay incoherencias)
-- ============================================================

CREATE VIEW v_stock AS
SELECT r.id_repuesto, r.codigo, r.nombre, r.stock_minimo,
       COALESCE(SUM(CASE WHEN m.tipo IN ('ENTRADA','AJUSTE_POSITIVO') THEN m.cantidad
                         ELSE -m.cantidad END), 0) AS existencia
FROM repuestos r
LEFT JOIN movimientos_inventario m ON m.id_repuesto = r.id_repuesto
GROUP BY r.id_repuesto, r.codigo, r.nombre, r.stock_minimo;

CREATE VIEW v_costo_ticket AS
SELECT t.id_ticket,
       COALESCE(d.costo_revision, 0) AS costo_revision,
       COALESCE(rp.mano_obra, 0) AS mano_obra,
       COALESCE((SELECT SUM(u.cantidad * u.costo_unitario)
                 FROM repuestos_reparacion u WHERE u.id_ticket = t.id_ticket), 0) AS costo_repuestos,
       COALESCE(d.costo_revision, 0) + COALESCE(rp.mano_obra, 0) +
       COALESCE((SELECT SUM(u.cantidad * u.costo_unitario)
                 FROM repuestos_reparacion u WHERE u.id_ticket = t.id_ticket), 0) AS costo_total
FROM tickets t
LEFT JOIN diagnosticos d ON d.id_ticket = t.id_ticket
LEFT JOIN reparaciones rp ON rp.id_ticket = t.id_ticket;

CREATE VIEW v_tickets_detalle AS
SELECT t.id_ticket, t.estado, t.prioridad, t.fecha_ingreso, t.fecha_finalizacion, t.fecha_entrega,
       t.falla_reportada, t.costo_estimado,
       c.id_cliente, c.nombre_completo AS cliente, c.identificacion, c.telefono,
       e.id_equipo, e.tipo AS tipo_equipo, e.marca, e.modelo, e.numero_serie,
       ts.nombre AS tipo_servicio,
       ur.nombre_completo AS receptor,
       ut.nombre_completo AS tecnico,
       vc.costo_total
FROM tickets t
JOIN equipos e ON e.id_equipo = t.id_equipo
JOIN clientes c ON c.id_cliente = e.id_cliente
JOIN tipos_servicio ts ON ts.id_tipo_servicio = t.id_tipo_servicio
JOIN usuarios ur ON ur.id_usuario = t.id_receptor
LEFT JOIN usuarios ut ON ut.id_usuario = t.id_tecnico
JOIN v_costo_ticket vc ON vc.id_ticket = t.id_ticket;

-- ============================================================
-- DATOS: catálogos y personal
-- ============================================================

INSERT INTO roles (id_rol, nombre) VALUES
(1, 'ADMINISTRADOR'),
(2, 'GERENTE'),
(3, 'TECNICO'),
(4, 'RECEPCIONISTA');

INSERT INTO tipos_servicio (id_tipo_servicio, nombre) VALUES
(1, 'Mantenimiento preventivo'),
(2, 'Mantenimiento correctivo'),
(3, 'Reparación'),
(4, 'Instalación de software'),
(5, 'Configuración de red');

-- Contraseña de todos: Cambiar123 (hash PBKDF2 con sal propia por usuario)
INSERT INTO usuarios (id_usuario, id_rol, nombre_completo, usuario, clave_hash, activo) VALUES
(1, 1, 'José Pérez', 'jperez', 'OOP3Gm/cpljDanpO64PC6Q==:qU2i+TOL1Xff1kyrzSZlLQL+KBcHxrnK0Ffx+Qi1j+8=', TRUE),
(2, 2, 'Laura Alvarado', 'lalvarado', 'oddSCXT0L2ZEAkY1Z+L/qw==:Syd1V/FKrLY5yow8rm6u/ilZJYeOA4auWp8sY+W834g=', TRUE),
(3, 4, 'María González', 'mgonzalez', 'jhnkVXaSsMsgIxAOQj1sdw==:VWiVEFElyugENZvckmsW6WCY4RUQAqWaL2/sKdC2jvQ=', TRUE),
(4, 4, 'Rosa Martínez', 'rmartinez', 'rAZp5pXJhSRlIb7md8V2Jw==:N4W0qzYjvWHEfLKNqD3NWxq+RyRBhz/yXGLAv6VMh8E=', TRUE),
(5, 3, 'Carlos Rodríguez', 'crodriguez', 'gfNJjs9/I52ApqYBPkbAOw==:aItf3StHDSdBTYuY/+Y0THr7hGWvL9srK7tAbBvshek=', TRUE),
(6, 3, 'Olman García', 'ogarcia', '6FlKsmglGoUxkWtsY0Nhtg==:IPtzQioWthmQtwYAYwEg9oKM8c6MilI8+SzedLfyyWE=', TRUE),
(7, 3, 'David Fuentes', 'dfuentes', 'IBb0Oq58SdQ5PMI0Dk7HEg==:tNdkCwKZZ3dRTzduzyYOTeVHDb6TqA4iNP4EmnsIvKo=', TRUE);

-- ============================================================
-- DATOS: clientes y equipos
-- ============================================================

INSERT INTO clientes (id_cliente, nombre_completo, identificacion, telefono, correo, direccion, activo) VALUES
(1,  'María Eugenia López',               '0801-1985-01234', '(504) 9865-6566', 'mlopez@correo.com',         'Col. Kennedy, Tegucigalpa',             TRUE),
(2,  'Carlos Fernández',                  '0801-1990-05678', '(504) 3490-1234', 'cfernandez@correo.com',     'Res. El Pedregal, Tegucigalpa',         TRUE),
(3,  'Ana Martínez',                      '0501-1988-02210', '(504) 9922-1100', 'amartinez@correo.com',      'Barrio Medina, San Pedro Sula',         TRUE),
(4,  'Jorge Ramírez',                     NULL,              '(504) 8811-4520', 'jramirez@correo.com',       NULL,                                    TRUE),
(5,  'Lucía Mendoza',                     '0801-1995-07789', '(504) 9700-3321', 'lmendoza@correo.com',       'Col. Palmira, Tegucigalpa',             TRUE),
(6,  'Distribuidora El Éxito S. de R.L.', '08019999123456',  '(504) 2235-1020', 'compras@elexito.hn',        'Blvd. Morazán, Tegucigalpa',            TRUE),
(7,  'Roberto Chávez',                    '0801-1982-03345', '(504) 3321-8890', NULL,                        'Col. Miraflores, Tegucigalpa',          TRUE),
(8,  'Sofía Hernández',                   '0301-1998-01122', '(504) 9455-6677', 'shernandez@correo.com',     NULL,                                    TRUE),
(9,  'Clínica Dental Sonrisa',            '08019999456789',  '(504) 2240-5566', 'info@clinicasonrisa.hn',    'Col. Lomas del Guijarro, Tegucigalpa',  TRUE),
(10, 'Pedro Castillo',                    '0801-1979-09911', '(504) 8899-0012', NULL,                        NULL,                                    TRUE),
(11, 'Gabriela Núñez',                    '0801-2000-04456', '(504) 3300-4455', 'gnunez@correo.com',         'Col. Las Colinas, Tegucigalpa',         TRUE),
(12, 'Colegio San Miguel',                '08019999789012',  '(504) 2225-7788', 'admin@colegiosanmiguel.hn', 'Col. Alameda, Tegucigalpa',             TRUE);

INSERT INTO equipos (id_equipo, id_cliente, tipo, marca, modelo, numero_serie, activo) VALUES
(1,  1,  'LAPTOP',     'HP',       'Pavilion 15',       'SN-HP-001', TRUE),
(2,  2,  'ESCRITORIO', 'Dell',     'OptiPlex 3020',     'SN-DL-002', TRUE),
(3,  3,  'LAPTOP',     'Lenovo',   'IdeaPad 3',         'SN-LN-003', TRUE),
(4,  4,  'IMPRESORA',  'Epson',    'L3150',             'SN-EP-004', TRUE),
(5,  5,  'ESCRITORIO', 'Asus',     'VivoPC',            'SN-AS-005', TRUE),
(6,  6,  'ESCRITORIO', 'HP',       'ProDesk 400 G7',    'SN-HP-006', TRUE),
(7,  6,  'IMPRESORA',  'Brother',  'HL-L2350DW',        'SN-BR-007', TRUE),
(8,  6,  'RED',        'TP-Link',  'Archer C6',         'SN-TP-008', TRUE),
(9,  7,  'LAPTOP',     'Acer',     'Aspire 5',          'SN-AC-009', TRUE),
(10, 8,  'LAPTOP',     'Apple',    'MacBook Air M1',    NULL,        TRUE),
(11, 9,  'ESCRITORIO', 'Lenovo',   'ThinkCentre M70',   'SN-LN-011', TRUE),
(12, 9,  'IMPRESORA',  'HP',       'LaserJet Pro M404', 'SN-HP-012', TRUE),
(13, 10, 'LAPTOP',     'Dell',     'Inspiron 14',       'SN-DL-013', TRUE),
(14, 11, 'LAPTOP',     'Toshiba',  'Satellite C55',     'SN-TS-014', FALSE),
(15, 12, 'ESCRITORIO', 'Dell',     'Vostro 3888',       'SN-DL-015', TRUE),
(16, 12, 'RED',        'Ubiquiti', 'UniFi AP AC Lite',  'SN-UB-016', TRUE);

-- ============================================================
-- DATOS: tickets (22; entidad principal)
-- ============================================================

INSERT INTO tickets (id_ticket, id_equipo, id_tipo_servicio, id_receptor, id_tecnico, falla_reportada,
                     observaciones_ingreso, prioridad, estado, costo_estimado,
                     fecha_ingreso, fecha_finalizacion, fecha_entrega) VALUES
(1,  1,  3, 3, 5,    'El equipo no enciende',                          'Se recibe con cargador. Rayón en la tapa.',     'ALTA',  'ENTREGADO',      1200.00, '2026-09-01 09:15:00', '2026-09-04 16:00:00', '2026-09-05 10:30:00'),
(2,  2,  2, 3, 6,    'Pantalla azul constante',                        'Sin accesorios.',                               'MEDIA', 'ENTREGADO',      1200.00, '2026-09-03 10:00:00', '2026-09-08 15:20:00', '2026-09-09 11:00:00'),
(3,  4,  3, 4, 7,    'No imprime a color',                             'Incluye cartuchos.',                            'BAJA',  'ENTREGADO',       700.00, '2026-09-08 14:30:00', '2026-09-12 12:00:00', '2026-09-13 09:45:00'),
(4,  6,  1, 3, 5,    'Mantenimiento preventivo semestral',             NULL,                                            'BAJA',  'ENTREGADO',       600.00, '2026-09-10 08:45:00', '2026-09-11 14:00:00', '2026-09-11 16:30:00'),
(5,  7,  3, 4, 7,    'Atasco de papel frecuente',                      NULL,                                            'MEDIA', 'ENTREGADO',       650.00, '2026-09-15 11:20:00', '2026-09-18 10:00:00', '2026-09-19 09:00:00'),
(6,  3,  3, 4, 6,    'La batería no carga',                            'Equipo con golpe en una esquina.',              'MEDIA', 'ENTREGADO',      1200.00, '2026-09-17 13:00:00', '2026-09-22 16:40:00', '2026-09-23 10:10:00'),
(7,  5,  4, 3, 5,    'Lentitud al iniciar y requiere instalar Office', NULL,                                            'BAJA',  'ENTREGADO',       400.00, '2026-09-22 09:30:00', '2026-09-23 12:00:00', '2026-09-23 15:00:00'),
(8,  8,  5, 4, 7,    'Sin señal wifi en el segundo piso',              NULL,                                            'MEDIA', 'ENTREGADO',       450.00, '2026-09-24 15:00:00', '2026-09-26 11:30:00', '2026-09-26 14:00:00'),
(9,  9,  3, 3, 6,    'Teclado con líquido derramado',                  'Sin cargador.',                                 'ALTA',  'ENTREGADO',      1100.00, '2026-09-29 10:10:00', '2026-10-06 17:00:00', '2026-10-07 09:30:00'),
(10, 10, 3, 4, 5,    'Pantalla con líneas verticales',                 'Rayones en la carcasa.',                        'ALTA',  'NO_REPARADO',    2400.00, '2026-10-01 11:00:00', '2026-10-09 12:00:00', NULL),
(11, 11, 2, 3, 7,    'El equipo se reinicia solo',                     NULL,                                            'MEDIA', 'REPARADO',       1300.00, '2026-10-05 09:00:00', '2026-10-12 15:00:00', NULL),
(12, 12, 3, 4, 5,    'Mancha negra en las impresiones',                NULL,                                            'MEDIA', 'REPARADO',        550.00, '2026-10-08 14:00:00', '2026-10-14 11:00:00', NULL),
(13, 13, 3, 3, 6,    'Disco duro con ruido extraño',                   'Incluye cargador.',                             'ALTA',  'EN_REPARACION',  1700.00, '2026-10-12 10:30:00', NULL, NULL),
(14, 14, 2, 4, 7,    'Se apaga al minuto de encender',                 'Equipo antiguo, con golpes.',                   'MEDIA', 'NO_REPARADO',     100.00, '2026-10-14 09:20:00', '2026-10-16 14:00:00', NULL),
(15, 15, 1, 3, 5,    'Mantenimiento preventivo del laboratorio',       'Seis equipos del laboratorio de cómputo.',      'BAJA',  'EN_REPARACION',  1800.00, '2026-10-19 08:30:00', NULL, NULL),
(16, 16, 5, 4, 6,    'El access point se desconecta',                  NULL,                                            'MEDIA', 'EN_REPARACION',   350.00, '2026-10-21 13:15:00', NULL, NULL),
(17, 1,  4, 3, 5,    'Formateo e instalación de Windows 11',           NULL,                                            'MEDIA', 'EN_DIAGNOSTICO',  400.00, '2026-10-26 09:50:00', NULL, NULL),
(18, 2,  2, 4, 6,    'No reconoce el disco duro',                      NULL,                                            'MEDIA', 'EN_DIAGNOSTICO',   NULL,  '2026-10-28 11:40:00', NULL, NULL),
(19, 9,  3, 3, 7,    'Bisagra rota',                                   'Sin cargador.',                                 'BAJA',  'EN_DIAGNOSTICO',   NULL,  '2026-11-02 10:00:00', NULL, NULL),
(20, 3,  2, 4, NULL, 'No carga el sistema operativo',                  NULL,                                            'MEDIA', 'RECIBIDO',         NULL,  '2026-11-04 09:05:00', NULL, NULL),
(21, 6,  3, 3, NULL, 'Ruido fuerte en el ventilador',                  NULL,                                            'BAJA',  'RECIBIDO',         NULL,  '2026-11-05 15:30:00', NULL, NULL),
(22, 4,  3, 4, NULL, 'La impresora no enciende',                       'Se recibe con cable de poder.',                 'ALTA',  'RECIBIDO',         NULL,  '2026-11-06 12:10:00', NULL, NULL);

-- Diagnósticos (tickets 1 al 16)
INSERT INTO diagnosticos (id_ticket, id_tecnico, fecha_diagnostico, descripcion, repuestos_requeridos, costo_revision) VALUES
(1,  5, '2026-09-01 14:00:00', 'Fuente de poder dañada; la placa base no presenta daños.',              'Fuente de poder',               150.00),
(2,  6, '2026-09-03 15:00:00', 'Módulo de memoria RAM defectuoso.',                                     'Memoria RAM 8 GB',              100.00),
(3,  7, '2026-09-08 16:30:00', 'Cabezales obstruidos por tinta seca.',                                  'Tinta',                         100.00),
(4,  5, '2026-09-10 11:00:00', 'Ventilador con exceso de polvo y pasta térmica reseca.',                'Ventilador y pasta térmica',     50.00),
(5,  7, '2026-09-15 14:00:00', 'Rodillos de arrastre desgastados.',                                     'Kit de rodillos',               100.00),
(6,  6, '2026-09-17 16:00:00', 'Batería degradada, no retiene la carga.',                               'Batería',                       100.00),
(7,  5, '2026-09-22 11:00:00', 'Sistema operativo dañado y exceso de programas al inicio.',             NULL,                            100.00),
(8,  7, '2026-09-24 16:30:00', 'Interferencia por mala ubicación del router.',                          NULL,                            100.00),
(9,  6, '2026-09-29 12:00:00', 'El líquido derramado dañó el teclado.',                                 'Teclado',                       150.00),
(10, 5, '2026-10-01 14:00:00', 'Panel dañado; posible falla en la placa gráfica.',                      'Pantalla 15.6"',                150.00),
(11, 7, '2026-10-05 11:30:00', 'Memoria RAM con errores y sobrecalentamiento.',                         'Memoria RAM y pasta térmica',   100.00),
(12, 5, '2026-10-08 15:30:00', 'Cabezal sucio y nivel de tinta incorrecto.',                            'Tinta',                         100.00),
(13, 6, '2026-10-12 12:00:00', 'Disco duro con sectores dañados.',                                      'Disco duro 1 TB',               150.00),
(14, 7, '2026-10-14 11:00:00', 'Falla de alimentación en la placa base; la reparación no es rentable.', NULL,                            100.00),
(15, 5, '2026-10-19 09:30:00', 'Equipos con polvo acumulado y ventiladores desgastados.',               'Pasta térmica y ventiladores',  150.00),
(16, 6, '2026-10-21 14:30:00', 'Cable de red dañado y firmware desactualizado.',                        NULL,                            100.00);

-- Reparaciones (todas menos el 14, que se descartó en el diagnóstico)
INSERT INTO reparaciones (id_ticket, id_tecnico, fecha_inicio, trabajo_realizado, mano_obra) VALUES
(1,  5, '2026-09-02 09:00:00', 'Reemplazo de la fuente de poder y prueba de carga.',                              300.00),
(2,  6, '2026-09-04 10:00:00', 'Reemplazo de memoria RAM y análisis del sistema.',                                250.00),
(3,  7, '2026-09-10 09:30:00', 'Limpieza de cabezales y reposición de tinta.',                                    150.00),
(4,  5, '2026-09-11 08:00:00', 'Limpieza interna, cambio de ventilador y de pasta térmica.',                      200.00),
(5,  7, '2026-09-16 10:00:00', 'Cambio del kit de rodillos y calibración del papel.',                             180.00),
(6,  6, '2026-09-19 09:00:00', 'Cambio de batería y prueba de carga.',                                            200.00),
(7,  5, '2026-09-23 08:30:00', 'Formateo, instalación de Windows y Office.',                                      300.00),
(8,  7, '2026-09-25 09:00:00', 'Reubicación del router y configuración de repetidor.',                            350.00),
(9,  6, '2026-10-02 10:00:00', 'Cambio de teclado y limpieza de la placa por el líquido.',                        400.00),
(10, 5, '2026-10-06 09:30:00', 'Intento de cambio de pantalla; la falla persiste por daño en la placa gráfica.',  350.00),
(11, 7, '2026-10-09 10:00:00', 'Reemplazo de memoria RAM y aplicación de pasta térmica.',                         250.00),
(12, 5, '2026-10-10 09:00:00', 'Cambio de tinta y limpieza del cabezal.',                                         200.00),
(13, 6, '2026-10-14 14:00:00', 'Cambio de disco duro y migración de datos (en proceso).',                         300.00),
(15, 5, '2026-10-20 08:00:00', 'Mantenimiento preventivo de los seis equipos del laboratorio (en proceso).',      600.00),
(16, 6, '2026-10-22 10:00:00', 'Reemplazo de cable y actualización de firmware (en proceso).',                    250.00);

-- ============================================================
-- DATOS: repuestos e inventario
-- ============================================================

INSERT INTO repuestos (id_repuesto, codigo, nombre, costo_referencia, stock_minimo, activo) VALUES
(1,  'FUE-500', 'Fuente de poder ATX 500W',      780.00, 3,  TRUE),
(2,  'BAT-UNI', 'Batería universal para laptop', 950.00, 2,  TRUE),
(3,  'TEC-LAP', 'Teclado para laptop',           520.00, 3,  TRUE),
(4,  'DD-1TB',  'Disco duro 1 TB SATA',         1250.00, 2,  TRUE),
(5,  'SSD-480', 'Unidad SSD 480 GB',            1100.00, 3,  TRUE),
(6,  'RAM-8D4', 'Memoria RAM 8 GB DDR4',         850.00, 4,  TRUE),
(7,  'PAS-TER', 'Pasta térmica',                  60.00, 10, TRUE),
(8,  'ROD-ARR', 'Kit de rodillos de arrastre',   380.00, 2,  TRUE),
(9,  'TIN-EPS', 'Botella de tinta para Epson',   250.00, 6,  TRUE),
(10, 'PAN-156', 'Pantalla LED 15.6 pulgadas',   2100.00, 2,  TRUE),
(11, 'VEN-PC',  'Ventilador de CPU',             320.00, 3,  TRUE);

-- Piezas usadas en las reparaciones (con el precio del momento)
INSERT INTO repuestos_reparacion (id_ticket, id_repuesto, cantidad, costo_unitario) VALUES
(1,  1,  1,  780.00),
(2,  6,  1,  850.00),
(3,  9,  2,  250.00),
(4,  7,  1,   60.00),
(4,  11, 1,  320.00),
(5,  8,  1,  380.00),
(6,  2,  1,  950.00),
(9,  3,  1,  520.00),
(10, 10, 1, 2100.00),
(11, 6,  1,  850.00),
(11, 7,  1,   60.00),
(12, 9,  1,  250.00),
(13, 4,  1, 1250.00),
(15, 7,  6,   60.00),
(15, 11, 2,  320.00);

-- Entradas iniciales de inventario
INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, fecha, observacion) VALUES
(1,  1, NULL, 'ENTRADA', 10, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0001'),
(2,  1, NULL, 'ENTRADA',  6, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0001'),
(3,  1, NULL, 'ENTRADA',  8, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0001'),
(4,  1, NULL, 'ENTRADA',  5, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0002'),
(5,  1, NULL, 'ENTRADA',  3, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0002'),
(6,  1, NULL, 'ENTRADA', 12, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0002'),
(7,  1, NULL, 'ENTRADA', 40, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0003'),
(8,  1, NULL, 'ENTRADA',  5, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0003'),
(9,  1, NULL, 'ENTRADA', 20, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0003'),
(10, 1, NULL, 'ENTRADA',  2, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0004'),
(11, 1, NULL, 'ENTRADA',  8, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0004');

-- Ajustes de inventario
INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, fecha, observacion) VALUES
(5, 1, NULL, 'AJUSTE_NEGATIVO', 1, '2026-10-15 10:00:00', 'Unidad dañada en bodega'),
(9, 1, NULL, 'AJUSTE_NEGATIVO', 1, '2026-10-15 10:05:00', 'Botella derramada');

-- Una SALIDA por cada pieza usada (enlazada con id_uso; fecha = inicio del trabajo)
INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, fecha, observacion)
SELECT u.id_repuesto, rp.id_tecnico, u.id_uso, 'SALIDA', u.cantidad, rp.fecha_inicio,
       CONCAT('Consumo en el ticket #', u.id_ticket)
FROM repuestos_reparacion u
JOIN reparaciones rp ON rp.id_ticket = u.id_ticket;

-- ============================================================
-- DATOS: historial de estados (derivado de los tickets, para que sea coherente)
-- ============================================================

-- 1) Todo ticket nace RECIBIDO
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_receptor, 'RECIBIDO', t.fecha_ingreso, 'Equipo recibido en mostrador'
FROM tickets t;

-- 2) Pasa a diagnóstico cuando tiene técnico asignado
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_tecnico, 'EN_DIAGNOSTICO', DATE_ADD(t.fecha_ingreso, INTERVAL 2 HOUR), 'Técnico asignado'
FROM tickets t
WHERE t.id_tecnico IS NOT NULL;

-- 3) Pasa a reparación cuando existe el registro de reparación
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT rp.id_ticket, rp.id_tecnico, 'EN_REPARACION', rp.fecha_inicio, 'Inicio del trabajo'
FROM reparaciones rp;

-- 4) Reparado (incluye los ya entregados)
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_tecnico, 'REPARADO', t.fecha_finalizacion, 'Reparación finalizada'
FROM tickets t
WHERE t.estado IN ('REPARADO','ENTREGADO');

-- 5) No reparado
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_tecnico, 'NO_REPARADO', t.fecha_finalizacion, 'No es posible reparar el equipo'
FROM tickets t
WHERE t.estado = 'NO_REPARADO';

-- 6) Entregado
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_receptor, 'ENTREGADO', t.fecha_entrega, 'Equipo entregado al cliente'
FROM tickets t
WHERE t.estado = 'ENTREGADO';

-- ============================================================
-- Comprobaciones rápidas (opcionales)
-- ============================================================
-- SELECT COUNT(*) FROM tickets;                           -- 22
-- SELECT estado, COUNT(*) FROM tickets GROUP BY estado;   -- gráfica por estado
-- SELECT * FROM v_stock WHERE existencia < stock_minimo;  -- stock bajo
-- SELECT * FROM v_tickets_detalle ORDER BY fecha_ingreso DESC;