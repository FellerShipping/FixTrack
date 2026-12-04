SET NAMES utf8mb4;
-- ============================================================
-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Servidor: db
-- Versión del servidor: 11.8.9-MariaDB-ubu2404
-- Versión de PHP: 8.3.36

-- ServiPC - Sistema web de tickets de soporte técnico
-- Contenido: 15 tablas, 3 vistas, 50 tickets y datos relacionados.
-- ============================================================

-- Contraseña de todos los usuarios de prueba: Cambiar123 (hash bcrypt, compatible con PHP y con la app Java)
SET @clave_jperez = '$2y$10$73LdpKtstn6y2.9oZNKZPepR1udq9x5/x38OIsXGmD8AhjFDWCxGa';
SET @clave_lalvarado = '$2y$10$CCp67UanN4xUVKsUlmN6z.mI8.sPrj.2M.g4kfcBG7Iy00DCbXgQW';
SET @clave_mgonzalez = '$2y$10$jYuDXUVPEZT4xcUXFqkVcuuI1UXcpJf5IJuFnZaMQGrpwL8rqGhdm';
SET @clave_rmartinez = '$2y$10$uOWgi6QBhGSOrJy.kIwi0OmocjVQDhXrNV2mX/avYmIMUR7U.DMbe';
SET @clave_crodriguez = '$2y$10$a742bckFWKfRrA/lP588JedhSO90HoERegG4MdzddPESD3MNoLNJG';
SET @clave_ogarcia = '$2y$10$4u/vftLSXQscVRkXD28NtO8rffcuFwUJHX/35hi.PwZ5efUBg/He.';
SET @clave_dfuentes = '$2y$10$VFLI.V0oVYG80jjwLuPy6.LM4lplCgcB6BkFm9aM0YVqh6ZikjKo6';

CREATE DATABASE IF NOT EXISTS bd_servipc CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_servipc;

-- ============================================================
-- ESTRUCTURA
-- ============================================================

-- Catálogo de perfiles de acceso
CREATE TABLE roles (
  id_rol INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(25) NOT NULL,
  PRIMARY KEY (id_rol),
  UNIQUE KEY uq_rol_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Personal que entra al panel administrativo
CREATE TABLE usuarios (
  id_usuario INT NOT NULL AUTO_INCREMENT,
  id_rol INT NOT NULL,
  nombre VARCHAR(100) NOT NULL,
  usuario VARCHAR(50) NOT NULL,
  correo VARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  fecha_creacion TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_usuario),
  UNIQUE KEY uq_usuario_usuario (usuario),
  UNIQUE KEY uq_usuario_correo (correo),
  KEY fk_usuario_rol (id_rol),
  CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES roles (id_rol)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Personas y empresas que traen equipos
CREATE TABLE clientes (
  id_cliente INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(120) NOT NULL,
  identificacion VARCHAR(30) DEFAULT NULL,
  telefono VARCHAR(25) NOT NULL,
  correo VARCHAR(120) DEFAULT NULL,
  direccion VARCHAR(250) DEFAULT NULL,
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (id_cliente),
  UNIQUE KEY uq_cliente_identificacion (identificacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Equipos que pertenecen a un cliente
CREATE TABLE equipos (
  id_equipo INT NOT NULL AUTO_INCREMENT,
  id_cliente INT NOT NULL,
  tipo ENUM('LAPTOP','ESCRITORIO','IMPRESORA','RED','OTRO') NOT NULL,
  marca VARCHAR(60) NOT NULL,
  modelo VARCHAR(80) NOT NULL,
  numero_serie VARCHAR(80) DEFAULT NULL,
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (id_equipo),
  KEY fk_equipo_cliente (id_cliente),
  CONSTRAINT fk_equipo_cliente FOREIGN KEY (id_cliente) REFERENCES clientes (id_cliente)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Catálogo para clasificar los tickets
CREATE TABLE tipos_servicio (
  id_tipo_servicio INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(60) NOT NULL,
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (id_tipo_servicio),
  UNIQUE KEY uq_tipo_servicio_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Entidad principal: recepción de un equipo y su seguimiento hasta la entrega
CREATE TABLE tickets (
  id_ticket INT NOT NULL AUTO_INCREMENT,
  id_equipo INT NOT NULL,
  id_tipo_servicio INT NOT NULL,
  id_receptor INT NOT NULL,
  id_tecnico INT DEFAULT NULL,
  falla_reportada TEXT NOT NULL,
  observaciones_ingreso TEXT DEFAULT NULL,
  prioridad ENUM('BAJA','MEDIA','ALTA') NOT NULL DEFAULT 'MEDIA',
  estado ENUM('RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION','REPARADO','NO_REPARADO','ENTREGADO') NOT NULL DEFAULT 'RECIBIDO',
  costo_estimado DECIMAL(10,2) DEFAULT NULL CHECK (costo_estimado IS NULL OR costo_estimado >= 0),
  fecha_ingreso DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_finalizacion DATETIME DEFAULT NULL,
  fecha_entrega DATETIME DEFAULT NULL,
  PRIMARY KEY (id_ticket),
  KEY idx_ticket_estado (estado),
  KEY idx_ticket_fecha (fecha_ingreso),
  KEY fk_ticket_equipo (id_equipo),
  KEY fk_ticket_tipo_servicio (id_tipo_servicio),
  KEY fk_ticket_receptor (id_receptor),
  KEY fk_ticket_tecnico (id_tecnico),
  CONSTRAINT fk_ticket_equipo FOREIGN KEY (id_equipo) REFERENCES equipos (id_equipo),
  CONSTRAINT fk_ticket_tipo_servicio FOREIGN KEY (id_tipo_servicio) REFERENCES tipos_servicio (id_tipo_servicio),
  CONSTRAINT fk_ticket_receptor FOREIGN KEY (id_receptor) REFERENCES usuarios (id_usuario),
  CONSTRAINT fk_ticket_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Diagnóstico del ticket (como máximo uno por ticket)
CREATE TABLE diagnosticos (
  id_ticket INT NOT NULL,
  id_tecnico INT NOT NULL,
  fecha_diagnostico DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  descripcion TEXT NOT NULL,
  repuestos_requeridos TEXT DEFAULT NULL,
  costo_revision DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (costo_revision >= 0),
  PRIMARY KEY (id_ticket),
  KEY fk_diagnostico_tecnico (id_tecnico),
  CONSTRAINT fk_diagnostico_ticket FOREIGN KEY (id_ticket) REFERENCES tickets (id_ticket),
  CONSTRAINT fk_diagnostico_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Trabajo realizado (como máximo una reparación por ticket)
CREATE TABLE reparaciones (
  id_ticket INT NOT NULL,
  id_tecnico INT NOT NULL,
  fecha_inicio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  trabajo_realizado TEXT NOT NULL,
  mano_obra DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (mano_obra >= 0),
  PRIMARY KEY (id_ticket),
  KEY fk_reparacion_tecnico (id_tecnico),
  CONSTRAINT fk_reparacion_ticket FOREIGN KEY (id_ticket) REFERENCES tickets (id_ticket),
  CONSTRAINT fk_reparacion_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Catálogo de piezas
CREATE TABLE repuestos (
  id_repuesto INT NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(30) NOT NULL,
  nombre VARCHAR(100) NOT NULL,
  costo_referencia DECIMAL(10,2) NOT NULL CHECK (costo_referencia >= 0),
  stock_minimo INT NOT NULL DEFAULT 0 CHECK (stock_minimo >= 0),
  estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (id_repuesto),
  UNIQUE KEY uq_repuesto_codigo (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Piezas usadas en cada reparación, con el precio de ese momento
CREATE TABLE repuestos_reparacion (
  id_uso INT NOT NULL AUTO_INCREMENT,
  id_ticket INT NOT NULL,
  id_repuesto INT NOT NULL,
  cantidad INT NOT NULL CHECK (cantidad > 0),
  costo_unitario DECIMAL(10,2) NOT NULL CHECK (costo_unitario >= 0),
  PRIMARY KEY (id_uso),
  UNIQUE KEY uq_uso_ticket_repuesto (id_ticket, id_repuesto),
  KEY fk_uso_repuesto (id_repuesto),
  CONSTRAINT fk_uso_reparacion FOREIGN KEY (id_ticket) REFERENCES reparaciones (id_ticket),
  CONSTRAINT fk_uso_repuesto FOREIGN KEY (id_repuesto) REFERENCES repuestos (id_repuesto)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Entradas, salidas y ajustes (de aquí se calcula la existencia)
CREATE TABLE movimientos_inventario (
  id_movimiento INT NOT NULL AUTO_INCREMENT,
  id_repuesto INT NOT NULL,
  id_usuario INT NOT NULL,
  id_uso INT DEFAULT NULL,
  tipo ENUM('ENTRADA','SALIDA','AJUSTE_POSITIVO','AJUSTE_NEGATIVO') NOT NULL,
  cantidad INT NOT NULL CHECK (cantidad > 0),
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  observacion VARCHAR(250) DEFAULT NULL,
  PRIMARY KEY (id_movimiento),
  UNIQUE KEY uq_movimiento_uso (id_uso),
  KEY fk_movimiento_repuesto (id_repuesto),
  KEY fk_movimiento_usuario (id_usuario),
  CONSTRAINT fk_movimiento_repuesto FOREIGN KEY (id_repuesto) REFERENCES repuestos (id_repuesto),
  CONSTRAINT fk_movimiento_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario),
  CONSTRAINT fk_movimiento_uso FOREIGN KEY (id_uso) REFERENCES repuestos_reparacion (id_uso)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Recorrido completo de estados de cada ticket
CREATE TABLE historial_estados (
  id_historial INT NOT NULL AUTO_INCREMENT,
  id_ticket INT NOT NULL,
  id_usuario INT NOT NULL,
  estado ENUM('RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION','REPARADO','NO_REPARADO','ENTREGADO') NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  observacion VARCHAR(250) DEFAULT NULL,
  PRIMARY KEY (id_historial),
  KEY fk_historial_ticket (id_ticket),
  KEY fk_historial_usuario (id_usuario),
  CONSTRAINT fk_historial_ticket FOREIGN KEY (id_ticket) REFERENCES tickets (id_ticket),
  CONSTRAINT fk_historial_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- VISTAS (datos calculados; no se guardan, así no hay incoherencias)
-- ============================================================

-- Existencia actual de cada repuesto
CREATE VIEW v_stock AS
SELECT r.id_repuesto, r.codigo, r.nombre, r.stock_minimo,
       COALESCE(SUM(CASE WHEN m.tipo IN ('ENTRADA','AJUSTE_POSITIVO') THEN m.cantidad
                         ELSE -m.cantidad END), 0) AS existencia
FROM repuestos r
LEFT JOIN movimientos_inventario m ON m.id_repuesto = r.id_repuesto
GROUP BY r.id_repuesto, r.codigo, r.nombre, r.stock_minimo;

-- Costo total real de cada ticket: revisión + mano de obra + repuestos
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

-- Ticket con sus datos legibles para listados, panel y consultas internas
CREATE VIEW v_tickets_detalle AS
SELECT t.id_ticket, t.estado, t.prioridad, t.fecha_ingreso, t.fecha_finalizacion, t.fecha_entrega,
       t.falla_reportada, t.costo_estimado,
       c.id_cliente, c.nombre AS cliente, c.identificacion, c.telefono,
       e.id_equipo, e.tipo AS tipo_equipo, e.marca, e.modelo, e.numero_serie,
       ts.nombre AS tipo_servicio,
       ur.nombre AS receptor,
       ut.nombre AS tecnico,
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

INSERT INTO usuarios (id_usuario, id_rol, nombre, usuario, correo, password_hash, estado) VALUES
(1, 1, 'José Pérez',       'jperez',     'jperez@servipc.hn',     @clave_jperez, 'ACTIVO'),
(2, 2, 'Laura Alvarado',   'lalvarado',  'lalvarado@servipc.hn',  @clave_lalvarado, 'ACTIVO'),
(3, 4, 'María González',   'mgonzalez',  'mgonzalez@servipc.hn',  @clave_mgonzalez, 'ACTIVO'),
(4, 4, 'Rosa Martínez',    'rmartinez',  'rmartinez@servipc.hn',  @clave_rmartinez, 'ACTIVO'),
(5, 3, 'Carlos Rodríguez', 'crodriguez', 'crodriguez@servipc.hn', @clave_crodriguez, 'ACTIVO'),
(6, 3, 'Olman García',     'ogarcia',    'ogarcia@servipc.hn',    @clave_ogarcia, 'ACTIVO'),
(7, 3, 'David Fuentes',    'dfuentes',   'dfuentes@servipc.hn',   @clave_dfuentes, 'ACTIVO');

-- ============================================================
-- DATOS: clientes y equipos
-- ============================================================

INSERT INTO clientes (id_cliente, nombre, identificacion, telefono, correo, direccion, estado) VALUES
(1,  'María Eugenia López',               '0801-1985-01234', '(504) 9865-6566', 'mlopez@correo.com',         'Col. Kennedy, Tegucigalpa',             'ACTIVO'),
(2,  'Carlos Fernández',                  '0801-1990-05678', '(504) 3490-1234', 'cfernandez@correo.com',     'Res. El Pedregal, Tegucigalpa',         'ACTIVO'),
(3,  'Ana Martínez',                      '0501-1988-02210', '(504) 9922-1100', 'amartinez@correo.com',      'Barrio Medina, San Pedro Sula',         'ACTIVO'),
(4,  'Jorge Ramírez',                     NULL,              '(504) 8811-4520', 'jramirez@correo.com',       NULL,                                    'ACTIVO'),
(5,  'Lucía Mendoza',                     '0801-1995-07789', '(504) 9700-3321', 'lmendoza@correo.com',       'Col. Palmira, Tegucigalpa',             'ACTIVO'),
(6,  'Distribuidora El Éxito S. de R.L.', '08019999123456',  '(504) 2235-1020', 'compras@elexito.hn',        'Blvd. Morazán, Tegucigalpa',            'ACTIVO'),
(7,  'Roberto Chávez',                    '0801-1982-03345', '(504) 3321-8890', NULL,                        'Col. Miraflores, Tegucigalpa',          'ACTIVO'),
(8,  'Sofía Hernández',                   '0301-1998-01122', '(504) 9455-6677', 'shernandez@correo.com',     NULL,                                    'ACTIVO'),
(9,  'Clínica Dental Sonrisa',            '08019999456789',  '(504) 2240-5566', 'info@clinicasonrisa.hn',    'Col. Lomas del Guijarro, Tegucigalpa',  'ACTIVO'),
(10, 'Pedro Castillo',                    '0801-1979-09911', '(504) 8899-0012', NULL,                        NULL,                                    'ACTIVO'),
(11, 'Gabriela Núñez',                    '0801-2000-04456', '(504) 3300-4455', 'gnunez@correo.com',         'Col. Las Colinas, Tegucigalpa',         'ACTIVO'),
(12, 'Colegio San Miguel',                '08019999789012',  '(504) 2225-7788', 'admin@colegiosanmiguel.hn', 'Col. Alameda, Tegucigalpa',             'ACTIVO'),
(13, 'Ricardo Zelaya',                    '0801-1987-06621', '(504) 9812-3340', 'rzelaya@correo.com',        'Col. Hato de Enmedio, Tegucigalpa',     'ACTIVO'),
(14, 'Farmacia San José',                 '08019999234567',  '(504) 2232-4410', 'farmaciasanjose@correo.hn', 'Barrio Abajo, Comayagüela',             'ACTIVO'),
(15, 'Daniela Rivera',                    '0501-1996-03310', '(504) 3355-7821', 'drivera@correo.com',        'Col. Rivera Hernández, San Pedro Sula', 'ACTIVO'),
(16, 'Ferretería Los Pinos',              '08019999345678',  '(504) 2239-6671', 'ventas@ferrelospinos.hn',   'Carretera a Olancho, Tegucigalpa',      'ACTIVO'),
(17, 'Kevin Aguilar',                     '0801-2001-08812', '(504) 8734-2210', NULL,                        NULL,                                    'ACTIVO'),
(18, 'Bufete Zelaya & Asociados',         '08019999567890',  '(504) 2221-3090', 'info@bufetezelaya.hn',      'Col. Palmira, Tegucigalpa',             'ACTIVO'),
(19, 'Wendy Cruz',                        '0301-1992-02245', '(504) 9677-1188', 'wcruz@correo.com',          'Col. Los Laureles, Tegucigalpa',        'ACTIVO'),
(20, 'Panadería La Espiga',               '08019999678901',  '(504) 2245-8830', NULL,                        'Barrio La Granja, Tegucigalpa',         'ACTIVO'),
(21, 'Héctor Bonilla',                    '0801-1975-05567', '(504) 3188-9042', 'hbonilla@correo.com',       'Res. Lomas de Toncontín, Tegucigalpa',  'ACTIVO'),
(22, 'Instituto Técnico Honduras',        '08019999890123',  '(504) 2290-1450', 'it@itecnico.hn',            'Blvd. Suyapa, Tegucigalpa',             'ACTIVO'),
(23, 'Karla Paz',                         '0501-1999-04478', '(504) 9540-6613', 'kpaz@correo.com',           NULL,                                    'ACTIVO'),
(24, 'Marvin Lagos',                      '0801-1984-00912', '(504) 8820-4471', NULL,                        'Col. 21 de Octubre, Tegucigalpa',       'ACTIVO');

INSERT INTO equipos (id_equipo, id_cliente, tipo, marca, modelo, numero_serie, estado) VALUES
(1,  1,  'LAPTOP',     'HP',       'Pavilion 15',       'SN-HP-001', 'ACTIVO'),
(2,  2,  'ESCRITORIO', 'Dell',     'OptiPlex 3020',     'SN-DL-002', 'ACTIVO'),
(3,  3,  'LAPTOP',     'Lenovo',   'IdeaPad 3',         'SN-LN-003', 'ACTIVO'),
(4,  4,  'IMPRESORA',  'Epson',    'L3150',             'SN-EP-004', 'ACTIVO'),
(5,  5,  'ESCRITORIO', 'Asus',     'VivoPC',            'SN-AS-005', 'ACTIVO'),
(6,  6,  'ESCRITORIO', 'HP',       'ProDesk 400 G7',    'SN-HP-006', 'ACTIVO'),
(7,  6,  'IMPRESORA',  'Brother',  'HL-L2350DW',        'SN-BR-007', 'ACTIVO'),
(8,  6,  'RED',        'TP-Link',  'Archer C6',         'SN-TP-008', 'ACTIVO'),
(9,  7,  'LAPTOP',     'Acer',     'Aspire 5',          'SN-AC-009', 'ACTIVO'),
(10, 8,  'LAPTOP',     'Apple',    'MacBook Air M1',    NULL,        'ACTIVO'),
(11, 9,  'ESCRITORIO', 'Lenovo',   'ThinkCentre M70',   'SN-LN-011', 'ACTIVO'),
(12, 9,  'IMPRESORA',  'HP',       'LaserJet Pro M404', 'SN-HP-012', 'ACTIVO'),
(13, 10, 'LAPTOP',     'Dell',     'Inspiron 14',       'SN-DL-013', 'ACTIVO'),
(14, 11, 'LAPTOP',     'Toshiba',  'Satellite C55',     'SN-TS-014', 'INACTIVO'),
(15, 12, 'ESCRITORIO', 'Dell',     'Vostro 3888',       'SN-DL-015', 'ACTIVO'),
(16, 12, 'RED',        'Ubiquiti', 'UniFi AP AC Lite',  'SN-UB-016', 'ACTIVO'),
(17, 13, 'LAPTOP',     'HP',       'Pavilion 14',       'SN-HP-017', 'ACTIVO'),
(18, 13, 'ESCRITORIO', 'Lenovo',   'IdeaCentre 3',      'SN-LN-018', 'ACTIVO'),
(19, 14, 'ESCRITORIO', 'Dell',     'OptiPlex 3040',     'SN-DL-019', 'ACTIVO'),
(20, 14, 'IMPRESORA',  'Epson',    'TM-T20III',         'SN-EP-020', 'ACTIVO'),
(21, 15, 'LAPTOP',     'Acer',     'Aspire 3',          'SN-AC-021', 'ACTIVO'),
(22, 16, 'ESCRITORIO', 'HP',       'ProDesk 400 G4',    'SN-HP-022', 'ACTIVO'),
(23, 16, 'RED',        'MikroTik', 'hAP ac2',           'SN-MK-023', 'ACTIVO'),
(24, 17, 'LAPTOP',     'Lenovo',   'ThinkPad T440',     'SN-LN-024', 'ACTIVO'),
(25, 18, 'ESCRITORIO', 'Dell',     'OptiPlex 7010',     'SN-DL-025', 'ACTIVO'),
(26, 18, 'IMPRESORA',  'Brother',  'MFC-L2750DW',       'SN-BR-026', 'ACTIVO'),
(27, 19, 'LAPTOP',     'Asus',     'VivoBook 15',       'SN-AS-027', 'ACTIVO'),
(28, 20, 'ESCRITORIO', 'HP',       'Compaq 6200 Pro',   'SN-HP-028', 'ACTIVO'),
(29, 21, 'LAPTOP',     'Dell',     'Latitude E5470',    'SN-DL-029', 'ACTIVO'),
(30, 22, 'ESCRITORIO', 'Lenovo',   'ThinkCentre M720',  'SN-LN-030', 'ACTIVO'),
(31, 22, 'RED',        'Cisco',    'SG350-28',          'SN-CS-031', 'ACTIVO'),
(32, 23, 'LAPTOP',     'HP',       '250 G8',            'SN-HP-032', 'ACTIVO'),
(33, 24, 'OTRO',       'Epson',    'PowerLite X49',     'SN-EP-033', 'ACTIVO'),
(34, 4,  'IMPRESORA',  'Canon',    'PIXMA G3110',       'SN-CN-034', 'ACTIVO'),
(35, 2,  'LAPTOP',     'Lenovo',   'ThinkPad E14',      'SN-LN-035', 'ACTIVO');

-- ============================================================
-- DATOS: tickets (50; entidad principal)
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
(11, 11, 2, 3, 7,    'El equipo se reinicia solo',                     NULL,                                            'MEDIA', 'ENTREGADO',      1300.00, '2026-10-05 09:00:00', '2026-10-12 15:00:00', '2026-10-13 10:00:00'),
(12, 12, 3, 4, 5,    'Mancha negra en las impresiones',                NULL,                                            'MEDIA', 'ENTREGADO',       550.00, '2026-10-08 14:00:00', '2026-10-14 11:00:00', '2026-10-15 09:30:00'),
(13, 13, 3, 3, 6,    'Disco duro con ruido extraño',                   'Incluye cargador.',                             'ALTA',  'ENTREGADO',      1700.00, '2026-10-12 10:30:00', '2026-10-16 16:00:00', '2026-10-19 10:00:00'),
(14, 14, 2, 4, 7,    'Se apaga al minuto de encender',                 'Equipo antiguo, con golpes.',                   'MEDIA', 'ENTREGADO',       100.00, '2026-10-14 09:20:00', '2026-10-16 14:00:00', '2026-10-20 10:00:00'),
(15, 15, 1, 3, 5,    'Mantenimiento preventivo del laboratorio',       'Seis equipos del laboratorio de cómputo.',      'BAJA',  'ENTREGADO',      2000.00, '2026-10-19 08:30:00', '2026-10-23 16:00:00', '2026-10-24 10:00:00'),
(16, 16, 5, 4, 6,    'El access point se desconecta',                  NULL,                                            'MEDIA', 'ENTREGADO',       650.00, '2026-10-21 13:15:00', '2026-10-23 12:00:00', '2026-10-23 15:00:00'),
(17, 1,  4, 3, 5,    'Formateo e instalación de Windows 11',           NULL,                                            'MEDIA', 'ENTREGADO',       400.00, '2026-10-26 09:50:00', '2026-10-27 12:00:00', '2026-10-27 15:30:00'),
(18, 2,  2, 4, 6,    'No reconoce el disco duro',                      NULL,                                            'MEDIA', 'ENTREGADO',      1500.00, '2026-10-28 11:40:00', '2026-10-30 11:00:00', '2026-10-30 14:30:00'),
(19, 9,  3, 3, 7,    'Bisagra rota',                                   'Sin cargador.',                                 'BAJA',  'ENTREGADO',       700.00, '2026-11-02 10:00:00', '2026-11-04 12:00:00', '2026-11-05 10:00:00'),
(20, 3,  2, 4, 6,    'No carga el sistema operativo',                  NULL,                                            'MEDIA', 'ENTREGADO',      1100.00, '2026-11-04 09:05:00', '2026-11-06 16:00:00', '2026-11-07 10:00:00'),
(21, 6,  3, 3, 5,    'Ruido fuerte en el ventilador',                  NULL,                                            'BAJA',  'ENTREGADO',       450.00, '2026-11-05 15:30:00', '2026-11-06 14:00:00', '2026-11-06 16:00:00'),
(22, 4,  3, 4, 7,    'La impresora no enciende',                       'Se recibe con cable de poder.',                 'ALTA',  'ENTREGADO',       600.00, '2026-11-06 12:10:00', '2026-11-07 12:00:00', '2026-11-09 09:30:00'),
(23, 17, 2, 3, 5,    'Laptop muy lenta, se congela',                   'Incluye cargador.',                             'MEDIA', 'ENTREGADO',      1900.00, '2026-11-09 09:40:00', '2026-11-11 15:00:00', '2026-11-12 10:00:00'),
(24, 19, 2, 4, 6,    'El sistema de caja se congela',                  'Equipo de punto de venta; atender con urgencia.', 'ALTA', 'ENTREGADO',      900.00, '2026-11-09 14:10:00', '2026-11-10 12:00:00', '2026-11-10 14:00:00'),
(25, 20, 3, 3, 7,    'No corta el papel',                              NULL,                                            'MEDIA', 'ENTREGADO',       350.00, '2026-11-10 10:20:00', '2026-11-11 11:30:00', '2026-11-11 15:00:00'),
(26, 21, 3, 4, 5,    'Pantalla rota por caída',                        'Golpe visible en la esquina superior.',         'ALTA',  'ENTREGADO',      2400.00, '2026-11-11 11:00:00', '2026-11-13 12:00:00', '2026-11-14 10:30:00'),
(27, 22, 2, 3, 6,    'No arranca, pitidos al encender',                NULL,                                            'ALTA',  'ENTREGADO',       800.00, '2026-11-12 08:50:00', '2026-11-12 17:00:00', '2026-11-13 09:15:00'),
(28, 23, 5, 4, 7,    'Se reinicia y pierde la configuración',          NULL,                                            'MEDIA', 'ENTREGADO',       400.00, '2026-11-13 15:20:00', '2026-11-14 15:00:00', '2026-11-16 10:00:00'),
(29, 24, 3, 3, 5,    'La batería dura solo minutos',                   'Incluye cargador.',                             'BAJA',  'ENTREGADO',      1200.00, '2026-11-14 10:10:00', '2026-11-16 12:30:00', '2026-11-17 10:00:00'),
(30, 25, 1, 4, 6,    'Mantenimiento preventivo de equipo de oficina',  NULL,                                            'BAJA',  'ENTREGADO',       450.00, '2026-11-16 08:30:00', '2026-11-16 16:00:00', '2026-11-17 09:30:00'),
(31, 26, 3, 3, 7,    'Imprime con rayas verticales',                   NULL,                                            'MEDIA', 'REPARADO',       1200.00, '2026-11-17 09:20:00', '2026-11-18 12:00:00', NULL),
(32, 27, 3, 4, 5,    'Teclado no responde varias teclas',              'Sin cargador.',                                 'MEDIA', 'REPARADO',        800.00, '2026-11-18 10:40:00', '2026-11-19 12:00:00', NULL),
(33, 28, 2, 3, 6,    'No enciende, posible placa dañada',              'Equipo antiguo, con polvo acumulado.',          'MEDIA', 'NO_REPARADO',     300.00, '2026-11-18 15:00:00', '2026-11-19 10:00:00', NULL),
(34, 29, 3, 4, 7,    'No carga la batería, el adaptador falla',        NULL,                                            'MEDIA', 'EN_REPARACION',  1900.00, '2026-11-20 09:30:00', NULL, NULL),
(35, 30, 1, 3, 5,    'Mantenimiento de laboratorio de cómputo',        'Ocho equipos del laboratorio.',                 'BAJA',  'EN_REPARACION',  4000.00, '2026-11-23 08:00:00', NULL, NULL),
(36, 31, 5, 4, 6,    'Puertos sin enlace en el laboratorio',           NULL,                                            'ALTA',  'EN_REPARACION',  1500.00, '2026-11-24 14:20:00', NULL, NULL),
(37, 32, 2, 3, 7,    'Se apaga sola y se calienta mucho',              'Incluye cargador.',                             'MEDIA', 'EN_DIAGNOSTICO',   NULL,  '2026-11-25 10:30:00', NULL, NULL),
(38, 33, 3, 4, 5,    'Imagen con manchas y sin brillo',                'Incluye control remoto y cable HDMI.',          'MEDIA', 'EN_DIAGNOSTICO', 3200.00, '2026-11-26 11:15:00', NULL, NULL),
(39, 34, 3, 3, NULL, 'Impresiones con colores incorrectos',            NULL,                                            'BAJA',  'RECIBIDO',         NULL,  '2026-11-27 16:10:00', NULL, NULL),
(40, 35, 3, 4, NULL, 'Se derramó líquido y no enciende',               'Sin cargador. Humedad visible.',                'ALTA',  'RECIBIDO',         NULL,  '2026-11-28 10:20:00', NULL, NULL),
(41, 18, 3, 3, 6,    'No da video al encender',                        NULL,                                            'ALTA',  'ENTREGADO',       800.00, '2026-11-19 09:10:00', '2026-11-20 12:00:00', '2026-11-20 15:00:00'),
(42, 8,  5, 4, 7,    'Wifi intermitente en toda la oficina',           NULL,                                            'MEDIA', 'ENTREGADO',       450.00, '2026-11-19 13:30:00', '2026-11-20 12:00:00', '2026-11-20 16:00:00'),
(43, 13, 3, 3, 5,    'Pantalla parpadea y se apaga',                   'Incluye cargador.',                             'MEDIA', 'ENTREGADO',      2300.00, '2026-11-20 10:00:00', '2026-11-23 12:00:00', '2026-11-23 15:00:00'),
(44, 12, 3, 4, 7,    'Imprime muy tenue, tóner agotado',               NULL,                                            'BAJA',  'ENTREGADO',      1600.00, '2026-11-21 11:20:00', '2026-11-23 11:00:00', '2026-11-23 14:00:00'),
(45, 11, 2, 3, 5,    'Disco lleno y el equipo muy lento',              NULL,                                            'MEDIA', 'REPARADO',       1600.00, '2026-11-23 09:30:00', '2026-11-25 12:00:00', NULL),
(46, 5,  2, 4, 6,    'Equipo lento, necesita más memoria',             NULL,                                            'BAJA',  'ENTREGADO',      1000.00, '2026-11-24 10:00:00', '2026-11-24 17:00:00', '2026-11-25 10:00:00'),
(47, 1,  3, 3, 7,    'No detecta el cargador',                         'Se recibe con cargador dañado.',                'MEDIA', 'EN_REPARACION',   800.00, '2026-11-25 15:10:00', NULL, NULL),
(48, 16, 5, 4, 6,    'No inicia, luz naranja fija',                    NULL,                                            'ALTA',  'EN_DIAGNOSTICO',  500.00, '2026-11-26 12:00:00', NULL, NULL),
(49, 7,  3, 3, 7,    'Atasco de papel constante',                      NULL,                                            'MEDIA', 'EN_REPARACION',   600.00, '2026-11-27 09:45:00', NULL, NULL),
(50, 10, 4, 4, NULL, 'No enciende tras actualizar el sistema',         'Sin cargador.',                                 'MEDIA', 'RECIBIDO',         NULL,  '2026-11-30 16:30:00', NULL, NULL);

-- Diagnósticos
INSERT INTO diagnosticos (id_ticket, id_tecnico, fecha_diagnostico, descripcion, repuestos_requeridos, costo_revision) VALUES
(1,  5, '2026-09-01 14:00:00', 'Fuente de poder dañada; la placa base no presenta daños.',              'Fuente de poder',               150.00),
(2,  6, '2026-09-03 15:00:00', 'Módulo de memoria RAM defectuoso.',                                     'Memoria RAM 8 GB DDR3',         100.00),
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
(13, 6, '2026-10-12 12:00:00', 'Disco duro con sectores dañados.',                                      'Disco duro 1 TB 2.5"',          150.00),
(14, 7, '2026-10-14 11:00:00', 'Falla de alimentación en la placa base; la reparación no es rentable.', NULL,                            100.00),
(15, 5, '2026-10-19 09:30:00', 'Equipos con polvo acumulado y ventiladores desgastados.',               'Pasta térmica y ventiladores',  150.00),
(16, 6, '2026-10-21 14:30:00', 'Cable de red dañado y firmware desactualizado.',                        'Cable UTP y conectores RJ45',   100.00),
(17, 5, '2026-10-26 11:30:00', 'Sistema operativo corrupto; se requiere formateo.',                     NULL,                             50.00),
(18, 6, '2026-10-28 14:00:00', 'Disco duro con fallo de lectura; se recomienda migrar a SSD.',          'SSD 480 GB y cable SATA',       100.00),
(19, 7, '2026-11-02 12:30:00', 'Bisagra izquierda fracturada y tapa desalineada.',                      'Kit de bisagras',               100.00),
(20, 6, '2026-11-04 11:00:00', 'Disco con sectores defectuosos y sistema corrupto.',                    'SSD 240 GB',                    100.00),
(21, 5, '2026-11-06 09:00:00', 'Ventilador de CPU con rodamiento desgastado.',                          'Ventilador de CPU',              50.00),
(22, 7, '2026-11-06 14:30:00', 'Adaptador de poder de la impresora en corto.',                          'Adaptador de poder',            100.00),
(23, 5, '2026-11-09 11:30:00', 'Disco HDD con desgaste y RAM insuficiente (4 GB).',                     'SSD 240 GB y RAM 8 GB DDR4 SO-DIMM', 100.00),
(24, 6, '2026-11-09 16:00:00', 'Módulo de memoria RAM defectuoso.',                                     'Memoria RAM 8 GB DDR3',         100.00),
(25, 7, '2026-11-10 12:00:00', 'Cortadora atascada con residuos de papel.',                             NULL,                            100.00),
(26, 5, '2026-11-11 13:30:00', 'Panel LCD roto; el resto del equipo funciona.',                         'Pantalla 15.6"',                150.00),
(27, 6, '2026-11-12 10:30:00', 'Módulo de RAM mal asentado y defectuoso.',                              'Memoria RAM 4 GB DDR4',         100.00),
(28, 7, '2026-11-14 09:00:00', 'Firmware corrupto y configuración sin respaldo.',                       NULL,                            100.00),
(29, 5, '2026-11-14 12:00:00', 'Batería agotada; el cargador está en buen estado.',                     'Batería',                       100.00),
(30, 6, '2026-11-16 10:00:00', 'Polvo acumulado y pasta térmica reseca.',                               'Pasta térmica',                  50.00),
(31, 7, '2026-11-17 11:30:00', 'Tóner agotado y tambor sucio.',                                         'Tóner Brother TN-660',          100.00),
(32, 5, '2026-11-18 13:00:00', 'Teclado dañado por desgaste.',                                          'Teclado para laptop',           100.00),
(33, 6, '2026-11-19 09:30:00', 'Placa base con condensadores inflados; reparación no rentable.',        NULL,                            100.00),
(34, 7, '2026-11-20 11:45:00', 'Cargador defectuoso y batería degradada.',                              'Cargador Dell 65W y batería Dell', 100.00),
(35, 5, '2026-11-23 10:00:00', 'Equipos con polvo y pasta térmica reseca en la mayoría.',               'Pasta térmica, ventiladores y SSD 240 GB', 200.00),
(36, 6, '2026-11-24 16:30:00', 'Cableado deteriorado y conectores en mal estado.',                      'Cable UTP Cat6 y conectores RJ45', 100.00),
(38, 5, '2026-11-27 10:00:00', 'Lámpara del proyector agotada.',                                        'Lámpara de proyector',          150.00),
(41, 6, '2026-11-19 11:00:00', 'Módulo de RAM mal asentado y defectuoso.',                              'Memoria RAM 4 GB DDR4',         100.00),
(42, 7, '2026-11-20 09:00:00', 'Canal saturado y firmware desactualizado.',                             NULL,                            100.00),
(43, 5, '2026-11-20 12:00:00', 'Panel con falla de retroiluminación.',                                  'Pantalla 14"',                  150.00),
(44, 7, '2026-11-21 13:00:00', 'Tóner agotado.',                                                        'Tóner HP 58A',                  100.00),
(45, 5, '2026-11-23 11:30:00', 'Disco HDD con sectores lentos y sin espacio libre.',                    'SSD 480 GB y cable SATA',       100.00),
(46, 6, '2026-11-24 11:30:00', 'Solo 4 GB de RAM para las tareas del usuario.',                         'Memoria RAM 8 GB DDR3',         100.00),
(47, 7, '2026-11-26 09:30:00', 'Cargador original dañado; el puerto de carga está bien.',               'Cargador universal 65W',        100.00),
(49, 7, '2026-11-27 11:00:00', 'Rodillo de arrastre desgastado.',                                       'Kit de rodillos',               100.00);

-- Reparaciones (todas menos 14 y 33, que se descartaron en el diagnóstico)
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
(13, 6, '2026-10-14 14:00:00', 'Cambio de disco duro y migración de datos.',                                      300.00),
(15, 5, '2026-10-20 08:00:00', 'Mantenimiento preventivo de los seis equipos del laboratorio.',                   600.00),
(16, 6, '2026-10-22 10:00:00', 'Reemplazo de cable, conectores y actualización de firmware.',                     250.00),
(17, 5, '2026-10-26 13:00:00', 'Respaldo de datos, formateo e instalación de Windows 11 con controladores.',      250.00),
(18, 6, '2026-10-29 09:00:00', 'Instalación de SSD 480 GB, clonación del sistema y ajuste de arranque.',          300.00),
(19, 7, '2026-11-03 09:00:00', 'Cambio de bisagras y ajuste de la tapa.',                                         250.00),
(20, 6, '2026-11-05 09:30:00', 'Cambio por SSD 240 GB, instalación de Windows y controladores.',                  350.00),
(21, 5, '2026-11-06 10:00:00', 'Cambio de ventilador de CPU y limpieza interna.',                                 150.00),
(22, 7, '2026-11-07 09:00:00', 'Cambio de adaptador de poder y prueba de impresión.',                             150.00),
(23, 5, '2026-11-10 09:00:00', 'Instalación de SSD 240 GB, ampliación de RAM y reinstalación de Windows.',        350.00),
(24, 6, '2026-11-10 08:30:00', 'Cambio de memoria RAM y limpieza del sistema.',                                   250.00),
(25, 7, '2026-11-11 09:00:00', 'Limpieza y lubricación del mecanismo de corte.',                                  200.00),
(26, 5, '2026-11-12 09:30:00', 'Cambio de pantalla y prueba de imagen.',                                          300.00),
(27, 6, '2026-11-12 14:00:00', 'Reemplazo de memoria RAM y limpieza de contactos.',                               150.00),
(28, 7, '2026-11-14 10:00:00', 'Restauración de firmware, configuración de VLAN y respaldo.',                     300.00),
(29, 5, '2026-11-16 09:00:00', 'Cambio de batería y calibración.',                                                150.00),
(30, 6, '2026-11-16 11:00:00', 'Limpieza interna, pasta térmica nueva y limpieza lógica.',                        200.00),
(31, 7, '2026-11-18 09:00:00', 'Cambio de tóner y limpieza del tambor.',                                          150.00),
(32, 5, '2026-11-19 09:00:00', 'Cambio de teclado y prueba de teclas.',                                           200.00),
(34, 7, '2026-11-23 09:00:00', 'Cambio de cargador y batería (en proceso).',                                      200.00),
(35, 5, '2026-11-24 08:00:00', 'Mantenimiento preventivo de los ocho equipos del laboratorio (en proceso).',      800.00),
(36, 6, '2026-11-25 09:00:00', 'Recableado y certificación de puntos de red (en proceso).',                       450.00),
(41, 6, '2026-11-19 14:00:00', 'Reemplazo de memoria RAM y limpieza de contactos.',                               150.00),
(42, 7, '2026-11-20 10:00:00', 'Actualización de firmware y cambio de canal.',                                    200.00),
(43, 5, '2026-11-21 09:00:00', 'Cambio de pantalla de 14" y prueba de imagen.',                                   300.00),
(44, 7, '2026-11-23 09:30:00', 'Cambio de tóner y limpieza del equipo.',                                          150.00),
(45, 5, '2026-11-24 09:00:00', 'Instalación de SSD 480 GB y clonación del sistema.',                              300.00),
(46, 6, '2026-11-24 14:00:00', 'Ampliación de RAM y optimización del sistema.',                                   200.00),
(47, 7, '2026-11-27 09:00:00', 'Cambio de cargador y pruebas de carga (en proceso).',                             150.00),
(49, 7, '2026-11-30 09:00:00', 'Cambio de rodillos de arrastre (en proceso).',                                    180.00);

-- ============================================================
-- DATOS: repuestos e inventario
-- ============================================================

INSERT INTO repuestos (id_repuesto, codigo, nombre, costo_referencia, stock_minimo, estado) VALUES
(1,  'FUE-500',  'Fuente de poder ATX 500W',                 780.00,  3,   'ACTIVO'),
(2,  'BAT-UNI',  'Batería universal para laptop',            950.00,  2,   'ACTIVO'),
(3,  'TEC-LAP',  'Teclado para laptop',                      520.00,  3,   'ACTIVO'),
(4,  'DD-1TB',   'Disco duro 1 TB SATA',                    1250.00,  2,   'ACTIVO'),
(5,  'SSD-480',  'Unidad SSD 480 GB',                       1100.00,  3,   'ACTIVO'),
(6,  'RAM-8D4',  'Memoria RAM 8 GB DDR4',                    850.00,  4,   'ACTIVO'),
(7,  'PAS-TER',  'Pasta térmica',                             60.00,  10,  'ACTIVO'),
(8,  'ROD-ARR',  'Kit de rodillos de arrastre',              380.00,  2,   'ACTIVO'),
(9,  'TIN-EPS',  'Botella de tinta para Epson',              250.00,  6,   'ACTIVO'),
(10, 'PAN-156',  'Pantalla LED 15.6 pulgadas',              2100.00,  2,   'ACTIVO'),
(11, 'VEN-PC',   'Ventilador de CPU',                        320.00,  3,   'ACTIVO'),
(12, 'RAM-4D3',  'Memoria RAM 4 GB DDR3',                    420.00,  4,   'ACTIVO'),
(13, 'RAM-8D3',  'Memoria RAM 8 GB DDR3',                    650.00,  4,   'ACTIVO'),
(14, 'RAM-4D4',  'Memoria RAM 4 GB DDR4',                    520.00,  4,   'ACTIVO'),
(15, 'RAM-16D4', 'Memoria RAM 16 GB DDR4',                  1450.00,  3,   'ACTIVO'),
(16, 'RAM-4S3',  'Memoria RAM 4 GB DDR3 SO-DIMM (laptop)',   450.00,  3,   'ACTIVO'),
(17, 'RAM-8S3',  'Memoria RAM 8 GB DDR3 SO-DIMM (laptop)',   700.00,  3,   'ACTIVO'),
(18, 'RAM-8S4',  'Memoria RAM 8 GB DDR4 SO-DIMM (laptop)',   900.00,  4,   'ACTIVO'),
(19, 'RAM-16S4', 'Memoria RAM 16 GB DDR4 SO-DIMM (laptop)', 1500.00,  3,   'ACTIVO'),
(20, 'SSD-240',  'Unidad SSD 240 GB',                        700.00,  3,   'ACTIVO'),
(21, 'SSD-960',  'Unidad SSD 960 GB',                       1900.00,  2,   'ACTIVO'),
(22, 'SSD-N256', 'Unidad SSD NVMe M.2 256 GB',               950.00,  2,   'ACTIVO'),
(23, 'SSD-N512', 'Unidad SSD NVMe M.2 512 GB',              1300.00,  2,   'ACTIVO'),
(24, 'DD-500',   'Disco duro 500 GB SATA 3.5"',              850.00,  2,   'ACTIVO'),
(25, 'DD-2TB',   'Disco duro 2 TB SATA 3.5"',               1650.00,  2,   'ACTIVO'),
(26, 'DDL-500',  'Disco duro 500 GB SATA 2.5" (laptop)',     900.00,  2,   'ACTIVO'),
(27, 'DDL-1TB',  'Disco duro 1 TB SATA 2.5" (laptop)',      1300.00,  2,   'ACTIVO'),
(28, 'BAT-HP',   'Batería para laptop HP',                  1100.00,  2,   'ACTIVO'),
(29, 'BAT-DEL',  'Batería para laptop Dell',                1050.00,  2,   'ACTIVO'),
(30, 'CAR-65W',  'Cargador universal para laptop 65W',       550.00,  3,   'ACTIVO'),
(31, 'CAR-DEL',  'Cargador Dell 65W original',               620.00,  2,   'ACTIVO'),
(32, 'PAN-140',  'Pantalla LED 14 pulgadas',                1900.00,  2,   'ACTIVO'),
(33, 'FUE-650',  'Fuente de poder ATX 650W',                 950.00,  2,   'ACTIVO'),
(34, 'TON-58A',  'Tóner HP 58A',                            1350.00,  3,   'ACTIVO'),
(35, 'TON-660',  'Tóner Brother TN-660',                     900.00,  3,   'ACTIVO'),
(36, 'CAB-EPS',  'Cabezal de impresión Epson L3150',        1400.00,  1,   'ACTIVO'),
(37, 'CAB-UTP',  'Cable UTP Cat6 (por metro)',                15.00,  100, 'ACTIVO'),
(38, 'CON-RJ',   'Conectores RJ45 (bolsa de 100)',           180.00,  2,   'ACTIVO'),
(39, 'BIS-LAP',  'Kit de bisagras para laptop',              380.00,  2,   'ACTIVO'),
(40, 'PIL-CMOS', 'Pila CR2032 (CMOS)',                        25.00,  20,  'ACTIVO'),
(41, 'CAB-SATA', 'Cable SATA de datos',                       40.00,  10,  'ACTIVO'),
(42, 'LIC-W11',  'Licencia Windows 11 Pro',                 1800.00,  2,   'ACTIVO'),
(43, 'LIC-OFF',  'Licencia Office Hogar y Empresas',        2500.00,  1,   'ACTIVO'),
(44, 'PLA-MAT',  'Placa base micro-ATX',                    1800.00,  1,   'ACTIVO'),
(45, 'FUE-IMP',  'Adaptador de poder para impresora',        450.00,  2,   'ACTIVO'),
(46, 'TIN-CAN',  'Botella de tinta para Canon GI-190',       280.00,  4,   'ACTIVO'),
(47, 'RAM-2D3',  'Memoria RAM 2 GB DDR3 (descontinuada)',    250.00,  0,   'INACTIVO'),
(48, 'ALC-ISO',  'Alcohol isopropílico 1 L',                 120.00,  5,   'ACTIVO');

-- Piezas usadas en las reparaciones (con el precio del momento)
INSERT INTO repuestos_reparacion (id_ticket, id_repuesto, cantidad, costo_unitario) VALUES
(1,  1,  1,  780.00),
(2,  13, 1,  650.00),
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
(13, 27, 1, 1300.00),
(15, 7,  6,   60.00),
(15, 11, 2,  320.00),
(15, 48, 2,  120.00),
(16, 37, 10,  15.00),
(16, 38, 1,  180.00),
(18, 5,  1, 1100.00),
(18, 41, 1,   40.00),
(19, 39, 1,  380.00),
(20, 20, 1,  700.00),
(21, 11, 1,  320.00),
(22, 45, 1,  450.00),
(23, 20, 1,  700.00),
(23, 18, 1,  900.00),
(24, 13, 1,  650.00),
(26, 10, 1, 2100.00),
(27, 14, 1,  520.00),
(29, 2,  1,  950.00),
(30, 7,  1,   60.00),
(30, 48, 1,  120.00),
(31, 35, 1,  900.00),
(32, 3,  1,  520.00),
(34, 31, 1,  620.00),
(34, 29, 1, 1050.00),
(35, 7,  8,   60.00),
(35, 11, 3,  320.00),
(35, 48, 2,  120.00),
(35, 20, 2,  700.00),
(36, 37, 60,  15.00),
(36, 38, 1,  180.00),
(41, 14, 1,  520.00),
(43, 32, 1, 1900.00),
(44, 34, 1, 1350.00),
(45, 5,  1, 1100.00),
(45, 41, 1,   40.00),
(46, 13, 1,  650.00),
(47, 30, 1,  550.00),
(49, 8,  1,  380.00);

-- Entradas iniciales de inventario
INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, fecha, observacion) VALUES
(1,  1, NULL, 'ENTRADA',  10, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0001'),
(2,  1, NULL, 'ENTRADA',   6, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0001'),
(3,  1, NULL, 'ENTRADA',   8, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0001'),
(4,  1, NULL, 'ENTRADA',   5, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0002'),
(5,  1, NULL, 'ENTRADA',   3, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0002'),
(6,  1, NULL, 'ENTRADA',  12, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0002'),
(7,  1, NULL, 'ENTRADA',  40, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0003'),
(8,  1, NULL, 'ENTRADA',   5, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0003'),
(9,  1, NULL, 'ENTRADA',  20, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0003'),
(10, 1, NULL, 'ENTRADA',   2, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0004'),
(11, 1, NULL, 'ENTRADA',   8, '2026-08-25 09:00:00', 'Compra inicial. Factura F-0004'),
(12, 1, NULL, 'ENTRADA',  10, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(13, 1, NULL, 'ENTRADA',  10, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(14, 1, NULL, 'ENTRADA',   8, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(15, 1, NULL, 'ENTRADA',   6, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(16, 1, NULL, 'ENTRADA',   8, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(17, 1, NULL, 'ENTRADA',   8, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(18, 1, NULL, 'ENTRADA',   8, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(19, 1, NULL, 'ENTRADA',   6, '2026-08-25 09:30:00', 'Compra inicial. Factura F-0005'),
(20, 1, NULL, 'ENTRADA',   6, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(21, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(22, 1, NULL, 'ENTRADA',   6, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(23, 1, NULL, 'ENTRADA',   6, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(24, 1, NULL, 'ENTRADA',   6, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(25, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(26, 1, NULL, 'ENTRADA',   6, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(27, 1, NULL, 'ENTRADA',   6, '2026-08-25 10:00:00', 'Compra inicial. Factura F-0006'),
(28, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:30:00', 'Compra inicial. Factura F-0007'),
(29, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:30:00', 'Compra inicial. Factura F-0007'),
(30, 1, NULL, 'ENTRADA',   8, '2026-08-25 10:30:00', 'Compra inicial. Factura F-0007'),
(31, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:30:00', 'Compra inicial. Factura F-0007'),
(32, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:30:00', 'Compra inicial. Factura F-0007'),
(33, 1, NULL, 'ENTRADA',   4, '2026-08-25 10:30:00', 'Compra inicial. Factura F-0007'),
(34, 1, NULL, 'ENTRADA',   5, '2026-08-25 11:00:00', 'Compra inicial. Factura F-0008'),
(35, 1, NULL, 'ENTRADA',   5, '2026-08-25 11:00:00', 'Compra inicial. Factura F-0008'),
(36, 1, NULL, 'ENTRADA',   3, '2026-08-25 11:00:00', 'Compra inicial. Factura F-0008'),
(37, 1, NULL, 'ENTRADA', 300, '2026-08-25 11:30:00', 'Compra inicial. Factura F-0009 (metros)'),
(38, 1, NULL, 'ENTRADA',   8, '2026-08-25 11:30:00', 'Compra inicial. Factura F-0009'),
(39, 1, NULL, 'ENTRADA',   6, '2026-08-25 11:30:00', 'Compra inicial. Factura F-0009'),
(40, 1, NULL, 'ENTRADA',  40, '2026-08-25 11:30:00', 'Compra inicial. Factura F-0009'),
(41, 1, NULL, 'ENTRADA',  30, '2026-08-25 11:30:00', 'Compra inicial. Factura F-0009'),
(42, 1, NULL, 'ENTRADA',   5, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010'),
(43, 1, NULL, 'ENTRADA',   4, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010'),
(44, 1, NULL, 'ENTRADA',   3, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010'),
(45, 1, NULL, 'ENTRADA',   4, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010'),
(46, 1, NULL, 'ENTRADA',  12, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010'),
(47, 1, NULL, 'ENTRADA',   6, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010 (lote descontinuado)'),
(48, 1, NULL, 'ENTRADA',  15, '2026-08-25 12:00:00', 'Compra inicial. Factura F-0010');

-- Reabastecimientos posteriores
INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, fecha, observacion) VALUES
(16, 1, NULL, 'ENTRADA',   4, '2026-09-15 09:00:00', 'Reposición. Factura F-0011'),
(24, 1, NULL, 'ENTRADA',   3, '2026-09-15 09:00:00', 'Reposición. Factura F-0011'),
(26, 1, NULL, 'ENTRADA',   3, '2026-09-15 09:00:00', 'Reposición. Factura F-0011'),
(46, 1, NULL, 'ENTRADA',   6, '2026-09-15 09:00:00', 'Reposición. Factura F-0011'),
(6,  1, NULL, 'ENTRADA',   6, '2026-09-30 09:00:00', 'Reposición. Factura F-0012'),
(9,  1, NULL, 'ENTRADA',  10, '2026-09-30 09:00:00', 'Reposición. Factura F-0012'),
(12, 1, NULL, 'ENTRADA',   4, '2026-09-30 09:00:00', 'Reposición. Factura F-0012'),
(13, 1, NULL, 'ENTRADA',   4, '2026-09-30 09:00:00', 'Reposición. Factura F-0012'),
(7,  2, NULL, 'ENTRADA',  20, '2026-10-20 09:30:00', 'Reposición. Factura F-0013'),
(15, 2, NULL, 'ENTRADA',   3, '2026-10-20 09:30:00', 'Reposición. Factura F-0013'),
(23, 2, NULL, 'ENTRADA',   2, '2026-10-20 09:30:00', 'Reposición. Factura F-0013'),
(30, 2, NULL, 'ENTRADA',   4, '2026-10-20 09:30:00', 'Reposición. Factura F-0013'),
(5,  1, NULL, 'ENTRADA',   4, '2026-11-16 09:00:00', 'Reposición. Factura F-0014'),
(14, 1, NULL, 'ENTRADA',   4, '2026-11-16 09:00:00', 'Reposición. Factura F-0014'),
(18, 1, NULL, 'ENTRADA',   4, '2026-11-16 09:00:00', 'Reposición. Factura F-0014'),
(29, 1, NULL, 'ENTRADA',   2, '2026-11-16 09:00:00', 'Reposición. Factura F-0014'),
(10, 2, NULL, 'ENTRADA',   1, '2026-11-18 10:00:00', 'Pedido urgente. Factura F-0015'),
(37, 1, NULL, 'ENTRADA', 100, '2026-11-25 09:00:00', 'Reposición de cable (metros). Factura F-0016'),
(22, 1, NULL, 'ENTRADA',   2, '2026-11-25 09:00:00', 'Reposición. Factura F-0016');

-- Ajustes de inventario
INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, fecha, observacion) VALUES
(5,  1, NULL, 'AJUSTE_NEGATIVO', 1, '2026-10-15 10:00:00', 'Unidad dañada en bodega'),
(9,  1, NULL, 'AJUSTE_NEGATIVO', 1, '2026-10-15 10:05:00', 'Botella derramada'),
(12, 2, NULL, 'AJUSTE_POSITIVO', 1, '2026-10-31 16:00:00', 'Inventario físico: sobrante'),
(40, 2, NULL, 'AJUSTE_NEGATIVO', 2, '2026-10-31 16:05:00', 'Pilas vencidas'),
(16, 1, NULL, 'AJUSTE_NEGATIVO', 1, '2026-11-05 10:30:00', 'Módulo con falla de fábrica'),
(30, 1, NULL, 'AJUSTE_NEGATIVO', 1, '2026-11-10 11:00:00', 'Defecto de fábrica; se devuelve al proveedor');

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

-- 4) Reparado (incluye los ya entregados que pasaron por reparación)
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_tecnico, 'REPARADO', t.fecha_finalizacion, 'Reparación finalizada'
FROM tickets t
WHERE t.estado IN ('REPARADO','ENTREGADO')
  AND EXISTS (SELECT 1 FROM reparaciones rp WHERE rp.id_ticket = t.id_ticket);

-- 5) No reparado (incluye los devueltos al cliente sin reparación)
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_tecnico, 'NO_REPARADO', t.fecha_finalizacion, 'No es posible reparar el equipo'
FROM tickets t
WHERE t.estado = 'NO_REPARADO'
   OR (t.estado = 'ENTREGADO'
       AND NOT EXISTS (SELECT 1 FROM reparaciones rp WHERE rp.id_ticket = t.id_ticket));

-- 6) Entregado
INSERT INTO historial_estados (id_ticket, id_usuario, estado, fecha, observacion)
SELECT t.id_ticket, t.id_receptor, 'ENTREGADO', t.fecha_entrega, 'Equipo entregado al cliente'
FROM tickets t
WHERE t.estado = 'ENTREGADO';

USE bd_servipc;

-- Solicitudes de repuestos: el técnico pide, el administrador autoriza o rechaza
CREATE TABLE solicitudes_repuesto (
  id_solicitud INT NOT NULL AUTO_INCREMENT,
  id_ticket INT NOT NULL,
  id_repuesto INT NOT NULL,
  id_solicitante INT NOT NULL,
  cantidad INT NOT NULL CHECK (cantidad > 0),
  motivo VARCHAR(250) DEFAULT NULL,
  estado ENUM('PENDIENTE','AUTORIZADA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  fecha_solicitud DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  id_autorizador INT DEFAULT NULL,
  fecha_resolucion DATETIME DEFAULT NULL,
  observacion_resolucion VARCHAR(250) DEFAULT NULL,
  id_movimiento INT DEFAULT NULL,
  PRIMARY KEY (id_solicitud),
  KEY idx_solicitud_estado (estado),
  KEY fk_solicitud_ticket (id_ticket),
  KEY fk_solicitud_repuesto (id_repuesto),
  KEY fk_solicitud_solicitante (id_solicitante),
  KEY fk_solicitud_autorizador (id_autorizador),
  KEY fk_solicitud_movimiento (id_movimiento),
  CONSTRAINT fk_solicitud_ticket FOREIGN KEY (id_ticket) REFERENCES tickets (id_ticket),
  CONSTRAINT fk_solicitud_repuesto FOREIGN KEY (id_repuesto) REFERENCES repuestos (id_repuesto),
  CONSTRAINT fk_solicitud_solicitante FOREIGN KEY (id_solicitante) REFERENCES usuarios (id_usuario),
  CONSTRAINT fk_solicitud_autorizador FOREIGN KEY (id_autorizador) REFERENCES usuarios (id_usuario),
  CONSTRAINT fk_solicitud_movimiento FOREIGN KEY (id_movimiento) REFERENCES movimientos_inventario (id_movimiento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

USE bd_servipc;

ALTER TABLE diagnosticos
  ADD COLUMN mano_obra_estimada DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (mano_obra_estimada >= 0),
  ADD COLUMN fecha_presupuesto DATETIME DEFAULT NULL,
  ADD COLUMN aprobacion ENUM('PENDIENTE','APROBADO','RECHAZADO') NOT NULL DEFAULT 'PENDIENTE',
  ADD COLUMN fecha_aprobacion DATETIME DEFAULT NULL,
  ADD COLUMN medio_aprobacion VARCHAR(30) DEFAULT NULL,
  ADD COLUMN observacion_aprobacion VARCHAR(250) DEFAULT NULL,
  ADD COLUMN id_usuario_aprobacion INT DEFAULT NULL,
  ADD CONSTRAINT fk_diagnostico_aprobador FOREIGN KEY (id_usuario_aprobacion) REFERENCES usuarios (id_usuario);

-- Los tickets que ya tenían reparación se consideran con presupuesto aprobado
UPDATE diagnosticos d
JOIN reparaciones r ON r.id_ticket = d.id_ticket
SET d.mano_obra_estimada = r.mano_obra,
    d.fecha_presupuesto = d.fecha_diagnostico,
    d.aprobacion = 'APROBADO',
    d.fecha_aprobacion = d.fecha_diagnostico,
    d.medio_aprobacion = 'Histórico';

USE bd_servipc;

CREATE TABLE facturas (
  id_factura INT NOT NULL AUTO_INCREMENT,
  id_ticket INT NOT NULL,
  id_usuario INT NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  cliente_nombre VARCHAR(120) NOT NULL,
  cliente_identificacion VARCHAR(30) DEFAULT NULL,
  forma_pago ENUM('EFECTIVO','TARJETA','TRANSFERENCIA') NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL CHECK (subtotal >= 0),
  isv DECIMAL(10,2) NOT NULL CHECK (isv >= 0),
  total DECIMAL(10,2) NOT NULL CHECK (total >= 0),
  PRIMARY KEY (id_factura),
  UNIQUE KEY uq_factura_ticket (id_ticket),
  KEY fk_factura_usuario (id_usuario),
  CONSTRAINT fk_factura_ticket FOREIGN KEY (id_ticket) REFERENCES tickets (id_ticket),
  CONSTRAINT fk_factura_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE factura_detalle (
  id_detalle INT NOT NULL AUTO_INCREMENT,
  id_factura INT NOT NULL,
  concepto VARCHAR(150) NOT NULL,
  cantidad INT NOT NULL CHECK (cantidad > 0),
  precio_unitario DECIMAL(10,2) NOT NULL CHECK (precio_unitario >= 0),
  total DECIMAL(10,2) NOT NULL CHECK (total >= 0),
  PRIMARY KEY (id_detalle),
  KEY fk_detalle_factura (id_factura),
  CONSTRAINT fk_detalle_factura FOREIGN KEY (id_factura) REFERENCES facturas (id_factura)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

USE bd_servipc;

-- Usuarios: número de identidad y teléfono
ALTER TABLE usuarios
  ADD COLUMN identidad VARCHAR(15) DEFAULT NULL,
  ADD COLUMN telefono VARCHAR(25) DEFAULT NULL,
  ADD UNIQUE KEY uq_usuario_identidad (identidad);

USE bd_servipc;

ALTER TABLE facturas
  ADD COLUMN monto_recibido DECIMAL(10,2) DEFAULT NULL,
  ADD COLUMN cambio DECIMAL(10,2) DEFAULT NULL,
  ADD COLUMN tarjeta_tipo ENUM('DEBITO','CREDITO') DEFAULT NULL,
  ADD COLUMN tarjeta_marca VARCHAR(20) DEFAULT NULL,
  ADD COLUMN tarjeta_ultimos4 CHAR(4) DEFAULT NULL,
  ADD COLUMN autorizacion VARCHAR(12) DEFAULT NULL,
  ADD COLUMN banco VARCHAR(40) DEFAULT NULL,
  ADD COLUMN referencia VARCHAR(20) DEFAULT NULL,
  ADD UNIQUE KEY uq_factura_transferencia (banco, referencia);

-- ============================================================
-- DATOS POSTERIORES (se cargan al final porque dependen de las
-- tablas y columnas creadas arriba; no cambian la estructura)
-- ============================================================

USE bd_servipc;

-- Usuarios: identidad y teléfono
UPDATE usuarios
SET identidad = ELT(id_usuario, '0801-1978-02345', '0801-1984-03456', '0801-1992-04567', '0501-1990-05678',
                                '0801-1988-06789', '0801-1985-07890', '0801-1993-08901'),
    telefono = CONCAT('(504) 9900-100', id_usuario);

-- Presupuestos aprobados: medio de aprobación variado, una hora después del diagnóstico
UPDATE diagnosticos d
JOIN tickets t ON t.id_ticket = d.id_ticket
SET d.fecha_aprobacion = DATE_ADD(d.fecha_diagnostico, INTERVAL 1 HOUR),
    d.medio_aprobacion = ELT(MOD(d.id_ticket, 4) + 1, 'Presencial', 'Teléfono', 'WhatsApp', 'Correo'),
    d.observacion_aprobacion = 'Cliente aprobó el presupuesto',
    d.id_usuario_aprobacion = t.id_receptor
WHERE d.aprobacion = 'APROBADO';

-- Presupuestos rechazados (el equipo se devuelve sin reparar)
UPDATE diagnosticos
SET mano_obra_estimada = 600.00, fecha_presupuesto = fecha_diagnostico,
    aprobacion = 'RECHAZADO', fecha_aprobacion = DATE_ADD(fecha_diagnostico, INTERVAL 2 HOUR),
    medio_aprobacion = 'Teléfono', observacion_aprobacion = 'El costo supera el valor del equipo',
    id_usuario_aprobacion = 4
WHERE id_ticket = 14;

UPDATE diagnosticos
SET mano_obra_estimada = 400.00, fecha_presupuesto = fecha_diagnostico,
    aprobacion = 'RECHAZADO', fecha_aprobacion = DATE_ADD(fecha_diagnostico, INTERVAL 1 HOUR),
    medio_aprobacion = 'Presencial', observacion_aprobacion = 'Equipo obsoleto; el cliente prefiere comprar uno nuevo',
    id_usuario_aprobacion = 3
WHERE id_ticket = 33;

-- Presupuesto pendiente de respuesta del cliente
UPDATE diagnosticos
SET mano_obra_estimada = 300.00, fecha_presupuesto = '2026-11-27 11:00:00'
WHERE id_ticket = 38;

-- Solicitudes de repuestos autorizadas: una por cada pieza usada, enlazada con su salida de inventario
INSERT INTO solicitudes_repuesto (id_ticket, id_repuesto, id_solicitante, cantidad, motivo, estado,
                                  fecha_solicitud, id_autorizador, fecha_resolucion,
                                  observacion_resolucion, id_movimiento)
SELECT u.id_ticket, u.id_repuesto, rp.id_tecnico, u.cantidad, 'Requerido para la reparación', 'AUTORIZADA',
       DATE_ADD(d.fecha_diagnostico, INTERVAL 15 MINUTE), 1, DATE_ADD(d.fecha_diagnostico, INTERVAL 40 MINUTE),
       'Autorizada con existencia en bodega', m.id_movimiento
FROM repuestos_reparacion u
JOIN reparaciones rp ON rp.id_ticket = u.id_ticket
JOIN diagnosticos d ON d.id_ticket = u.id_ticket
JOIN movimientos_inventario m ON m.id_uso = u.id_uso
ORDER BY d.fecha_diagnostico, u.id_uso;

-- Solicitudes rechazadas
INSERT INTO solicitudes_repuesto (id_ticket, id_repuesto, id_solicitante, cantidad, motivo, estado,
                                  fecha_solicitud, id_autorizador, fecha_resolucion, observacion_resolucion) VALUES
(14, 44, 7, 1, 'Se evalúa cambio de placa base',  'RECHAZADA', '2026-10-14 11:15:00', 2, '2026-10-14 11:40:00', 'La reparación no es rentable'),
(20, 22, 6, 1, 'Se propone SSD NVMe',             'RECHAZADA', '2026-11-04 11:10:00', 1, '2026-11-04 11:40:00', 'El equipo usa SATA; se autoriza SSD de 240 GB'),
(33, 44, 6, 1, 'Se evalúa cambio de placa base',  'RECHAZADA', '2026-11-19 09:35:00', 2, '2026-11-19 09:50:00', 'Equipo obsoleto; el costo supera su valor');

-- Solicitudes pendientes de autorización
INSERT INTO solicitudes_repuesto (id_ticket, id_repuesto, id_solicitante, cantidad, motivo, estado, fecha_solicitud) VALUES
(36, 37, 6, 20, 'Faltan 20 m de cable para completar los puntos de red', 'PENDIENTE', '2026-11-27 10:30:00'),
(37, 11, 7, 1,  'Posible falla de ventilación; se solicita ventilador de CPU', 'PENDIENTE', '2026-11-26 10:00:00'),
(48, 37, 6, 3,  'Prueba con cable nuevo para descartar falla de alimentación', 'PENDIENTE', '2026-11-27 09:00:00');

-- Facturas de los tickets entregados (ISV 15 %; forma de pago rotativa)
INSERT INTO facturas (id_ticket, id_usuario, fecha, cliente_nombre, cliente_identificacion, forma_pago,
                      subtotal, isv, total, monto_recibido, cambio, tarjeta_tipo, tarjeta_marca,
                      tarjeta_ultimos4, autorizacion, banco, referencia)
SELECT x.id_ticket, x.id_receptor, x.fecha_entrega, x.cliente, x.identificacion, x.forma,
       x.subtotal, x.isv, x.total,
       CASE WHEN x.forma = 'EFECTIVO' THEN CEILING(x.total / 100) * 100 END,
       CASE WHEN x.forma = 'EFECTIVO' THEN CEILING(x.total / 100) * 100 - x.total END,
       CASE WHEN x.forma = 'TARJETA' THEN IF(MOD(x.id_ticket, 2) = 0, 'CREDITO', 'DEBITO') END,
       CASE WHEN x.forma = 'TARJETA' THEN IF(MOD(x.id_ticket, 4) < 2, 'VISA', 'MASTERCARD') END,
       CASE WHEN x.forma = 'TARJETA' THEN LPAD(MOD(x.id_ticket * 7919, 10000), 4, '0') END,
       CASE WHEN x.forma = 'TARJETA' THEN LPAD(MOD(x.id_ticket * 104729, 1000000), 6, '0') END,
       CASE WHEN x.forma = 'TRANSFERENCIA' THEN ELT(MOD(x.id_ticket, 3) + 1, 'BAC', 'Banpaís', 'Ficohsa') END,
       CASE WHEN x.forma = 'TRANSFERENCIA' THEN CONCAT('TRF', LPAD(MOD(x.id_ticket * 48611, 1000000), 6, '0')) END
FROM (
  SELECT t.id_ticket, t.id_receptor, t.fecha_entrega, c.nombre AS cliente, c.identificacion,
         ELT(MOD(t.id_ticket, 3) + 1, 'EFECTIVO', 'TARJETA', 'TRANSFERENCIA') AS forma,
         vc.costo_total AS subtotal,
         ROUND(vc.costo_total * 0.15, 2) AS isv,
         vc.costo_total + ROUND(vc.costo_total * 0.15, 2) AS total
  FROM tickets t
  JOIN equipos e ON e.id_equipo = t.id_equipo
  JOIN clientes c ON c.id_cliente = e.id_cliente
  JOIN v_costo_ticket vc ON vc.id_ticket = t.id_ticket
  WHERE t.estado = 'ENTREGADO'
) x
ORDER BY x.fecha_entrega, x.id_ticket;

-- Detalle de cada factura: revisión, mano de obra y repuestos
INSERT INTO factura_detalle (id_factura, concepto, cantidad, precio_unitario, total)
SELECT f.id_factura, 'Revisión y diagnóstico', 1, d.costo_revision, d.costo_revision
FROM facturas f
JOIN diagnosticos d ON d.id_ticket = f.id_ticket
WHERE d.costo_revision > 0
UNION ALL
SELECT f.id_factura, 'Mano de obra', 1, rp.mano_obra, rp.mano_obra
FROM facturas f
JOIN reparaciones rp ON rp.id_ticket = f.id_ticket
WHERE rp.mano_obra > 0
UNION ALL
SELECT f.id_factura, r.nombre, u.cantidad, u.costo_unitario, u.cantidad * u.costo_unitario
FROM facturas f
JOIN repuestos_reparacion u ON u.id_ticket = f.id_ticket
JOIN repuestos r ON r.id_repuesto = u.id_repuesto;

-- ============================================================
-- Formatos de Honduras en los datos de prueba
--   Teléfono:  (+504) 9999-9999
--   Identidad: 0801-1990-01234   ·   RTN: 0801-1999-123456
-- ============================================================
UPDATE clientes
SET telefono = CONCAT('(+504) ', SUBSTRING(RIGHT(REGEXP_REPLACE(telefono, '[^0-9]', ''), 8), 1, 4), '-',
                      SUBSTRING(RIGHT(REGEXP_REPLACE(telefono, '[^0-9]', ''), 8), 5, 4));

UPDATE usuarios
SET telefono = CONCAT('(+504) ', SUBSTRING(RIGHT(REGEXP_REPLACE(telefono, '[^0-9]', ''), 8), 1, 4), '-',
                      SUBSTRING(RIGHT(REGEXP_REPLACE(telefono, '[^0-9]', ''), 8), 5, 4))
WHERE telefono IS NOT NULL;

UPDATE clientes
SET identificacion = CONCAT(SUBSTRING(identificacion, 1, 4), '-', SUBSTRING(identificacion, 5, 4), '-', SUBSTRING(identificacion, 9))
WHERE identificacion REGEXP '^[0-9]{13,14}$';

UPDATE facturas
SET cliente_identificacion = CONCAT(SUBSTRING(cliente_identificacion, 1, 4), '-', SUBSTRING(cliente_identificacion, 5, 4), '-',
                                    SUBSTRING(cliente_identificacion, 9))
WHERE cliente_identificacion REGEXP '^[0-9]{13,14}$';
