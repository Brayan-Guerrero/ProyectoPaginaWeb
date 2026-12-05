-- Operaciones de ejemplo para SQLite. Abrir una conexion con PRAGMA foreign_keys = ON.
-- Para venta, ejecutar BEGIN IMMEDIATE y hacer ROLLBACK si cualquier INSERT/trigger falla.

-- 1. Registrar un producto ficticio (no duplica el codigo si se vuelve a ejecutar).
INSERT OR IGNORE INTO productos(codigo_barras, nombre_comercial, descripcion, id_categoria, precio_compra_centavos, precio_venta_centavos, stock_minimo, activo)
VALUES ('7501000000097', 'Venda elastica 5 cm', 'Material de primeros auxilios', 3, 1800, 3200, 4, 1);

-- 2. Buscar por coincidencia de nombre comercial.
SELECT id_producto, codigo_barras, nombre_comercial, precio_venta_centavos
FROM productos WHERE nombre_comercial LIKE '%' || 'paracetamol' || '%' AND activo = 1;

-- 3. Buscar exactamente por codigo de barras.
SELECT id_producto, nombre_comercial, precio_venta_centavos
FROM productos WHERE codigo_barras = '7501000000011' AND activo = 1;

-- 4. Consultar existencias totales y disponibles por producto.
SELECT codigo_barras, nombre_comercial, existencias_totales, existencias_disponibles, stock_minimo
FROM vista_inventario WHERE activo = 1 ORDER BY nombre_comercial;

-- 5. Registrar una entrada: crear lote y movimiento juntos.
BEGIN IMMEDIATE;
INSERT INTO lotes(id_producto, id_proveedor, numero_lote, fecha_caducidad, existencias)
SELECT id_producto, 1, 'PAR-ENTRADA-2026-01', date('now', 'localtime', '+700 days'), 24
FROM productos WHERE codigo_barras = '7501000000011';
INSERT INTO movimientos_inventario(id_lote, tipo, cantidad, id_usuario, observacion)
SELECT id_lote, 'entrada', 24, 1, 'Recepcion de pedido para demostracion'
FROM lotes WHERE id_producto = (SELECT id_producto FROM productos WHERE codigo_barras = '7501000000011')
  AND numero_lote = 'PAR-ENTRADA-2026-01';
COMMIT;

-- 6 y 7. Registrar una venta de varios productos y descontar lotes.
-- Los triggers descuentan las existencias y registran movimientos al insertar cada partida.
-- Si una partida falla por lote caducado o stock insuficiente, la aplicacion debe ejecutar ROLLBACK.
-- Este ejemplo usa el id 9001; cambiarlo si ya existe.
BEGIN IMMEDIATE;
INSERT INTO ventas(id_venta, id_usuario, total_centavos, metodo_pago)
VALUES (9001, 2, 0, 'efectivo');
INSERT INTO detalle_ventas(id_venta, id_producto, id_lote, cantidad, precio_unitario_centavos, subtotal_centavos)
VALUES (9001, 1, 1, 2, 3250, 6500);
INSERT INTO detalle_ventas(id_venta, id_producto, id_lote, cantidad, precio_unitario_centavos, subtotal_centavos)
VALUES (9001, 2, 3, 1, 4500, 4500);
-- El total de venta se actualiza automaticamente por trigger (11000 centavos en este ejemplo).
COMMIT;

-- 8. Historial de ventas, mas reciente primero.
SELECT v.id_venta, v.fecha_hora, u.nombre AS usuario, v.metodo_pago,
       v.total_centavos, COUNT(d.id_detalle) AS partidas
FROM ventas v JOIN usuarios u ON u.id_usuario = v.id_usuario
LEFT JOIN detalle_ventas d ON d.id_venta = v.id_venta
GROUP BY v.id_venta ORDER BY v.fecha_hora DESC;

-- 9. Total vendido durante el dia local actual (usar formato ISO YYYY-MM-DD).
SELECT date(fecha_hora) AS dia, SUM(total_centavos) AS total_centavos, COUNT(*) AS numero_ventas
FROM ventas WHERE date(fecha_hora) = date('now', 'localtime') GROUP BY date(fecha_hora);

-- 10. Lotes con caducidad dentro de los siguientes 90 dias y con unidades.
SELECT codigo_barras, nombre_comercial, numero_lote, fecha_caducidad, existencias
FROM vista_existencias_lotes
WHERE existencias > 0 AND fecha_caducidad >= date('now', 'localtime')
  AND fecha_caducidad <= date('now', 'localtime', '+90 days')
ORDER BY fecha_caducidad;

-- 11. Productos que llegaron al minimo o estan por debajo.
SELECT codigo_barras, nombre_comercial, existencias_disponibles, stock_minimo
FROM vista_inventario
WHERE activo = 1 AND existencias_disponibles <= stock_minimo
ORDER BY existencias_disponibles;

-- 12. Productos mas vendidos por unidades e importe historico.
SELECT p.codigo_barras, p.nombre_comercial, SUM(d.cantidad) AS unidades_vendidas,
       SUM(d.subtotal_centavos) AS importe_centavos
FROM detalle_ventas d JOIN productos p ON p.id_producto = d.id_producto
GROUP BY p.id_producto ORDER BY unidades_vendidas DESC LIMIT 10;
