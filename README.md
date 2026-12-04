# FixTrack — Sistema de soporte técnico (ServiPC) · Java Swing

Versión de escritorio con todos los módulos que funcionaban en la versión web, usando la misma base de datos y los mismos datos.

## Cómo ejecutarlo

1. **Base de datos (Docker)** — desde la carpeta del proyecto:
   ```
   docker compose down -v      (borra la base anterior; solo la primera vez con esta versión)
   docker compose up -d
   ```
   El script `db/init/bd_servipc.sql` crea la base `bd_servipc` con 15 tablas, 3 vistas y los datos de prueba.
   phpMyAdmin: http://localhost:8082 (usuario `root`, contraseña `servipc123`).
2. **Aplicación** — en VS Code abrir **la carpeta FixTrack** (File → Open Folder) y ejecutar
   `src/soportetecnico_g7/Main.java`. La conexión se lee de `db.properties` (puerto 3308).

## Usuarios de prueba (contraseña de todos: `Cambiar123`)

Se puede entrar con el usuario o con el correo (`jperez@servipc.hn`).

| Usuario | Nombre | Rol |
|---|---|---|
| jperez | José Pérez | Administrador |
| lalvarado | Laura Alvarado | Gerente |
| mgonzalez | María González | Recepcionista |
| rmartinez | Rosa Martínez | Recepcionista |
| crodriguez | Carlos Rodríguez | Técnico |
| ogarcia | Olman García | Técnico |
| dfuentes | David Fuentes | Técnico |

Las contraseñas se guardan con **bcrypt** (el mismo formato de `password_hash` de PHP). Tras 5 intentos fallidos el ingreso se bloquea 5 minutos.

## Módulos

| Módulo | Qué hace |
|---|---|
| Inicio | Indicadores según el rol, tickets urgentes, tickets por estado, solicitudes de repuestos |
| Clientes / Equipos | Registro, edición, activar / desactivar (no se desactiva si tiene tickets abiertos) |
| Tickets de soporte | Listado con filtros, ingreso de equipo con hoja de ingreso, gestión completa de cada ticket |
| Detalle del ticket | Asignar técnico, diagnóstico, presupuesto (hoja imprimible), respuesta del cliente, solicitudes de repuestos, reparación, costos, entrega con cobro (efectivo, tarjeta, transferencia) y factura, historial |
| Inventario | Existencias, repuestos (código automático REP-001…), movimientos, historial, solicitudes que el administrador autoriza o rechaza |
| Facturación | Historial de facturas con filtros; ver / imprimir cada factura |
| Reportes | Indicadores por periodo y 4 gráficas (se pueden guardar como imagen) |
| Usuarios | Alta, edición, activar / desactivar y restablecer contraseña |
| Mi perfil | Datos de la sesión, permisos del rol y cambio de contraseña |

## Permisos por rol

| Módulo | Administrador | Gerente | Técnico | Recepcionista |
|---|---|---|---|---|
| Clientes / Equipos | Completo | Consulta | Consulta | Completo |
| Tickets | Completo | Consulta | Gestiona sus tickets asignados | Crear, presupuesto, entrega y factura |
| Inventario | Completo y autoriza solicitudes | Consulta | Consulta y solicita repuestos | Sin acceso |
| Facturación | Historial | Historial | Sin acceso | Historial |
| Reportes | Sí | Sí | No | No |
| Usuarios | Completo | Consulta | Sin acceso | Sin acceso |

La matriz está en `src/Util/Permisos.java` y se valida también al guardar (no solo ocultando botones).

## Flujo de un ticket

Recibido → En diagnóstico → En reparación → Reparado / No reparado → Entregado

1. Recepción registra el ingreso y se imprime la hoja de ingreso.
2. El administrador asigna el técnico (pasa a En diagnóstico).
3. El técnico registra el diagnóstico y solicita repuestos; el administrador los autoriza (salen del inventario).
4. Administrador o recepción generan la hoja de presupuesto y registran la respuesta del cliente.
5. Si aprueba, pasa a En reparación; si no, a No reparado y los repuestos regresan al inventario.
6. El técnico registra el trabajo realizado y marca Reparado / No reparado.
7. Recepción o el administrador entrega el equipo, cobra y se emite la factura (ISV 15 % incluido).

## Estructura

- `src/Modelo` — acceso a datos (DAO), reglas del negocio y validaciones.
- `src/Vista` — pantallas Swing; `UI.java` reúne los componentes visuales comunes; `Hoja*.java` y `OrdenIngreso.java` son los documentos imprimibles.
- `src/Util` — conexión, bcrypt, permisos y tamaño de letra (`Letra.EXTRA`).
- `db/init/bd_servipc.sql` — estructura y datos de prueba.
- `respaldo_original/` — copia de las pantallas anteriores (no se compila).
