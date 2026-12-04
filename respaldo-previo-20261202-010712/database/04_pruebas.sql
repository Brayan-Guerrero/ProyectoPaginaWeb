-- Comprobaciones de relaciones, ventas, inventario y caducidad.
PRAGMA foreign_keys = ON;

-- A. Debe devolver cero filas: no hay referencias foraneas rotas.
PRAGMA foreign_key_check;

-- B. Productos con su categoria y existencias. Verifica la relacion producto-categoria.
SELECT p.codigo_barras, p.nombre_comercial, c.nombre AS categoria,
       vi.existencias_totales, vi.existencias_disponibles
FROM productos p JOIN categorias c ON c.id_categoria = p.id_categoria
JOIN vista_inventario vi ON vi.id_producto = p.id_producto
ORDER BY p.id_producto;

-- C. Detalle de las ventas y nombre de producto/lote.
SELECT v.id_venta, v.fecha_hora, p.nombre_comercial, l.numero_lote,
       d.cantidad, d.precio_unitario_centavos, d.subtotal_centavos
FROM ventas v JOIN detalle_ventas d ON d.id_venta = v.id_venta
JOIN productos p ON p.id_producto = d.id_producto
JOIN lotes l ON l.id_lote = d.id_lote
ORDER BY v.id_venta, d.id_detalle;

-- D. Comparar existencias actuales por lote con el historial de movimientos.
SELECT p.nombre_comercial, l.numero_lote, l.existencias AS stock_actual,
       (SELECT SUM(CASE WHEN m.tipo = 'entrada' THEN m.cantidad
                        WHEN m.tipo = 'salida' THEN -m.cantidad
                        ELSE 0 END)
          FROM movimientos_inventario m WHERE m.id_lote = l.id_lote) AS entradas_menos_salidas
FROM lotes l JOIN productos p ON p.id_producto = l.id_producto
ORDER BY p.nombre_comercial, l.numero_lote;
-- Las diferencias pueden incluir ajustes manuales; estos se identifican en tipo='ajuste'.

-- E. Una partida de venta debe haber dejado el lote con menos unidades y un movimiento salida.
SELECT v.id_venta, l.numero_lote, d.cantidad AS unidades_vendidas,
       l.existencias AS unidades_restantes,
       (SELECT COUNT(*) FROM movimientos_inventario m
         WHERE m.id_venta = v.id_venta AND m.id_lote = l.id_lote AND m.tipo = 'salida') AS movimientos_salida
FROM ventas v JOIN detalle_ventas d ON d.id_venta = v.id_venta
JOIN lotes l ON l.id_lote = d.id_lote;

-- F. La restriccion CHECK evita existencias negativas; esta consulta debe devolver cero.
SELECT COUNT(*) AS lotes_con_stock_negativo FROM lotes WHERE existencias < 0;
-- Prueba de rechazo (ejecutar APARTE y esperar error CHECK; luego ROLLBACK):
-- BEGIN;
-- UPDATE lotes SET existencias = -1 WHERE id_lote = 1;
-- ROLLBACK;

-- G. Identificar lotes caducados y proximos a caducar.
SELECT codigo_barras, nombre_comercial, numero_lote, fecha_caducidad, existencias, caducado
FROM vista_existencias_lotes
WHERE fecha_caducidad IS NOT NULL
ORDER BY fecha_caducidad;

-- H. Ventas con totales que no coinciden con sus detalles. Debe devolver cero filas.
SELECT v.id_venta, v.total_centavos, COALESCE(SUM(d.subtotal_centavos), 0) AS suma_detalles
FROM ventas v LEFT JOIN detalle_ventas d ON d.id_venta = v.id_venta
GROUP BY v.id_venta
HAVING v.total_centavos <> COALESCE(SUM(d.subtotal_centavos), 0);
