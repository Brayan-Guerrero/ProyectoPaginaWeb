-- Catalogo ficticio para practicas. Precios guardados en centavos de MXN.
PRAGMA foreign_keys = ON;
BEGIN IMMEDIATE;

INSERT OR IGNORE INTO categorias(id_categoria, nombre, descripcion) VALUES
(1, 'Medicamentos', 'Medicamentos de venta libre y productos farmaceuticos'),
(2, 'Higiene personal', 'Cuidado e higiene personal'),
(3, 'Primeros auxilios', 'Material basico para curaciones'),
(4, 'Vitaminas y suplementos', 'Vitaminas y suplementos alimenticios'),
(5, 'Otros productos', 'Productos generales de farmacia');

INSERT OR IGNORE INTO proveedores(id_proveedor, nombre, telefono, correo_electronico) VALUES
(1, 'Distribuidora Salud del Centro', '5550101001', 'ventas@saludcentro.example'),
(2, 'Farmaceutica del Valle', '5550101002', 'pedidos@farmavalle.example'),
(3, 'Suministros Medicos del Sur', '5550101003', NULL);

-- No se incluyen contrasenas: para esta etapa los usuarios son identificadores de auditoria, no autenticacion.
INSERT OR IGNORE INTO usuarios(id_usuario, nombre, nombre_usuario, rol, activo) VALUES
(1, 'Ana Torres (administradora demo)', 'ana.admin.demo', 'administrador', 1),
(2, 'Luis Hernandez (cajero demo)', 'luis.cajero.demo', 'cajero', 1);

INSERT OR IGNORE INTO productos(id_producto, codigo_barras, nombre_comercial, descripcion, id_categoria, precio_compra_centavos, precio_venta_centavos, stock_minimo, activo) VALUES
(1, '7501000000011', 'Paracetamol 500 mg caja con 20 tabletas', 'Analgesico y antipiretico; presentacion de ejemplo', 1, 1850, 3250, 10, 1),
(2, '7501000000028', 'Loratadina 10 mg caja con 10 tabletas', 'Antihistaminico; presentacion de ejemplo', 1, 2600, 4500, 8, 1),
(3, '7501000000035', 'Suero oral 500 ml', 'Solucion de rehidratacion oral', 1, 1500, 2800, 6, 1),
(4, '7501000000042', 'Alcohol antiseptico 250 ml', 'Antiseptico de uso externo', 3, 2100, 3900, 5, 1),
(5, '7501000000059', 'Vitamina C 500 mg frasco con 30 tabletas', 'Suplemento alimenticio de ejemplo', 4, 4200, 6900, 5, 1),
(6, '7501000000066', 'Jabon neutro 100 g', 'Producto de higiene personal', 2, 1200, 2200, 4, 1);

-- Lotes de ejemplo: el lote 2 vence pronto y el lote 6 ya esta caducado para probar los reportes.
INSERT OR IGNORE INTO lotes(id_lote, id_producto, id_proveedor, numero_lote, fecha_caducidad, fecha_recepcion, existencias) VALUES
(1, 1, 1, 'PAR-2026-A', date('now', 'localtime', '+400 days'), datetime('now', 'localtime', '-30 days'), 40),
(2, 1, 2, 'PAR-2026-B', date('now', 'localtime', '+25 days'), datetime('now', 'localtime', '-10 days'), 12),
(3, 2, 2, 'LOR-2026-A', date('now', 'localtime', '+200 days'), datetime('now', 'localtime', '-20 days'), 30),
(4, 3, 1, 'SUE-2026-A', date('now', 'localtime', '+150 days'), datetime('now', 'localtime', '-15 days'), 18),
(5, 4, 3, 'ALC-2026-A', date('now', 'localtime', '+500 days'), datetime('now', 'localtime', '-5 days'), 20),
(6, 5, 2, 'VIT-2025-Z', date('now', 'localtime', '-5 days'), datetime('now', 'localtime', '-200 days'), 3),
(7, 6, 3, 'JAB-2026-A', NULL, datetime('now', 'localtime', '-7 days'), 16);

INSERT OR IGNORE INTO movimientos_inventario(id_movimiento, id_lote, tipo, cantidad, fecha_hora, id_usuario, observacion) VALUES
(1, 1, 'entrada', 40, datetime('now', 'localtime', '-30 days'), 1, 'Carga inicial de ejemplo'),
(2, 2, 'entrada', 12, datetime('now', 'localtime', '-10 days'), 1, 'Carga inicial de ejemplo'),
(3, 3, 'entrada', 30, datetime('now', 'localtime', '-20 days'), 1, 'Carga inicial de ejemplo'),
(4, 4, 'entrada', 18, datetime('now', 'localtime', '-15 days'), 1, 'Carga inicial de ejemplo'),
(5, 5, 'entrada', 20, datetime('now', 'localtime', '-5 days'), 1, 'Carga inicial de ejemplo'),
(6, 6, 'entrada', 3, datetime('now', 'localtime', '-200 days'), 1, 'Lote caducado de prueba'),
(7, 7, 'entrada', 16, datetime('now', 'localtime', '-7 days'), 1, 'Carga inicial de ejemplo');

COMMIT;
