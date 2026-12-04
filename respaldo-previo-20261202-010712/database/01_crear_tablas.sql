-- Farmacia POS: esquema SQLite.
-- SQLite valida claves foraneas por conexion; repetir PRAGMA foreign_keys = ON en cada conexion.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS categorias (
    id_categoria INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL UNIQUE,
    descripcion TEXT
);

CREATE TABLE IF NOT EXISTS proveedores (
    id_proveedor INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL,
    telefono TEXT,
    correo_electronico TEXT UNIQUE
);

CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL,
    nombre_usuario TEXT NOT NULL UNIQUE,
    rol TEXT NOT NULL CHECK (rol IN ('administrador', 'cajero')),
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
);

CREATE TABLE IF NOT EXISTS productos (
    id_producto INTEGER PRIMARY KEY,
    codigo_barras TEXT NOT NULL UNIQUE,
    nombre_comercial TEXT NOT NULL,
    descripcion TEXT,
    id_categoria INTEGER NOT NULL,
    precio_compra_centavos INTEGER NOT NULL DEFAULT 0 CHECK (precio_compra_centavos >= 0),
    precio_venta_centavos INTEGER NOT NULL CHECK (precio_venta_centavos > 0),
    stock_minimo INTEGER NOT NULL DEFAULT 0 CHECK (stock_minimo >= 0),
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1)),
    FOREIGN KEY (id_categoria) REFERENCES categorias(id_categoria) ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS lotes (
    id_lote INTEGER PRIMARY KEY,
    id_producto INTEGER NOT NULL,
    id_proveedor INTEGER,
    numero_lote TEXT NOT NULL,
    fecha_caducidad TEXT,
    fecha_recepcion TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%S', 'now', 'localtime')),
    existencias INTEGER NOT NULL DEFAULT 0 CHECK (existencias >= 0),
    UNIQUE (id_producto, numero_lote),
    UNIQUE (id_lote, id_producto),
    CHECK (fecha_caducidad IS NULL OR (date(fecha_caducidad) IS NOT NULL AND date(fecha_caducidad) = fecha_caducidad)),
    CHECK (date(fecha_recepcion) IS NOT NULL),
    FOREIGN KEY (id_producto) REFERENCES productos(id_producto) ON UPDATE CASCADE ON DELETE RESTRICT,
    FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor) ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS ventas (
    id_venta INTEGER PRIMARY KEY,
    fecha_hora TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%S', 'now', 'localtime')),
    id_usuario INTEGER NOT NULL,
    total_centavos INTEGER NOT NULL DEFAULT 0 CHECK (total_centavos >= 0),
    metodo_pago TEXT NOT NULL CHECK (metodo_pago IN ('efectivo', 'tarjeta', 'transferencia', 'otro')),
    CHECK (datetime(fecha_hora) IS NOT NULL),
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario) ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS detalle_ventas (
    id_detalle INTEGER PRIMARY KEY,
    id_venta INTEGER NOT NULL,
    id_producto INTEGER NOT NULL,
    id_lote INTEGER NOT NULL,
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario_centavos INTEGER NOT NULL CHECK (precio_unitario_centavos > 0),
    subtotal_centavos INTEGER NOT NULL CHECK (subtotal_centavos > 0 AND subtotal_centavos = cantidad * precio_unitario_centavos),
    UNIQUE (id_venta, id_lote),
    FOREIGN KEY (id_venta) REFERENCES ventas(id_venta) ON UPDATE CASCADE ON DELETE RESTRICT,
    FOREIGN KEY (id_producto) REFERENCES productos(id_producto) ON UPDATE CASCADE ON DELETE RESTRICT,
    FOREIGN KEY (id_lote, id_producto) REFERENCES lotes(id_lote, id_producto) ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS movimientos_inventario (
    id_movimiento INTEGER PRIMARY KEY,
    id_lote INTEGER NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('entrada', 'salida', 'ajuste')),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    fecha_hora TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%S', 'now', 'localtime')),
    id_usuario INTEGER NOT NULL,
    id_venta INTEGER,
    observacion TEXT,
    FOREIGN KEY (id_lote) REFERENCES lotes(id_lote) ON UPDATE CASCADE ON DELETE RESTRICT,
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario) ON UPDATE CASCADE ON DELETE RESTRICT,
    FOREIGN KEY (id_venta) REFERENCES ventas(id_venta) ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_lotes_producto_caducidad ON lotes(id_producto, fecha_caducidad);
CREATE INDEX IF NOT EXISTS idx_ventas_fecha ON ventas(fecha_hora);
CREATE INDEX IF NOT EXISTS idx_detalle_producto ON detalle_ventas(id_producto);
CREATE INDEX IF NOT EXISTS idx_movimientos_lote_fecha ON movimientos_inventario(id_lote, fecha_hora);

-- Existencias disponibles excluyen lotes caducados. existencias_totales permite auditar todo lo que queda fisicamente.
CREATE VIEW IF NOT EXISTS vista_inventario AS
SELECT p.id_producto,
       p.codigo_barras,
       p.nombre_comercial,
       p.descripcion,
       p.id_categoria,
       c.nombre AS categoria,
       p.precio_compra_centavos,
       p.precio_venta_centavos,
       p.stock_minimo,
       p.activo,
       COALESCE(SUM(l.existencias), 0) AS existencias_totales,
       COALESCE(SUM(CASE WHEN l.fecha_caducidad IS NULL OR l.fecha_caducidad >= date('now', 'localtime') THEN l.existencias ELSE 0 END), 0) AS existencias_disponibles
FROM productos p
JOIN categorias c ON c.id_categoria = p.id_categoria
LEFT JOIN lotes l ON l.id_producto = p.id_producto
GROUP BY p.id_producto;

CREATE VIEW IF NOT EXISTS vista_existencias_lotes AS
SELECT l.id_lote, l.id_producto, p.codigo_barras, p.nombre_comercial,
       l.numero_lote, l.fecha_caducidad, l.existencias,
       CASE WHEN l.fecha_caducidad IS NOT NULL AND l.fecha_caducidad < date('now', 'localtime') THEN 1 ELSE 0 END AS caducado
FROM lotes l JOIN productos p ON p.id_producto = l.id_producto;

-- Rechaza un lote caducado, inactivo o con stock insuficiente antes de registrar una partida.
CREATE TRIGGER IF NOT EXISTS trg_detalle_validar_lote
BEFORE INSERT ON detalle_ventas
WHEN NOT EXISTS (
    SELECT 1 FROM lotes l JOIN productos p ON p.id_producto = l.id_producto
    WHERE l.id_lote = NEW.id_lote
      AND l.id_producto = NEW.id_producto
      AND l.existencias >= NEW.cantidad
      AND p.activo = 1
      AND (l.fecha_caducidad IS NULL OR l.fecha_caducidad >= date('now', 'localtime'))
)
BEGIN
    SELECT RAISE(ABORT, 'Lote caducado, inactivo o con existencias insuficientes');
END;

-- Cada detalle de venta descuenta ese lote y deja un movimiento de salida en la misma transaccion.
CREATE TRIGGER IF NOT EXISTS trg_detalle_descontar_lote
AFTER INSERT ON detalle_ventas
BEGIN
    UPDATE lotes SET existencias = existencias - NEW.cantidad WHERE id_lote = NEW.id_lote;
    INSERT INTO movimientos_inventario(id_lote, tipo, cantidad, id_usuario, id_venta, observacion)
    SELECT NEW.id_lote, 'salida', NEW.cantidad, v.id_usuario, NEW.id_venta, 'Venta POS'
    FROM ventas v WHERE v.id_venta = NEW.id_venta;
    UPDATE ventas
       SET total_centavos = (SELECT COALESCE(SUM(subtotal_centavos), 0) FROM detalle_ventas WHERE id_venta = NEW.id_venta)
     WHERE id_venta = NEW.id_venta;
END;

-- Las partidas son historicas: no se borran para conservar el registro de venta.
CREATE TRIGGER IF NOT EXISTS trg_detalle_no_borrar
BEFORE DELETE ON detalle_ventas
BEGIN
    SELECT RAISE(ABORT, 'No se pueden borrar partidas del historial de ventas');
END;
