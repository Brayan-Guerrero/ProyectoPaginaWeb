# Explicacion academica de la base de datos

## Funcionamiento general

El diseño separa el catálogo, el inventario por lote, las ventas y las personas que operan el POS. Las claves foráneas conectan esas partes y las restricciones rechazan datos inválidos. La base usa SQLite, sin servidor adicional. En Java, el controlador JDBC oficial de Xerial permite acceder al mismo archivo SQLite desde la aplicación.

Los importes se guardan como **centavos enteros de pesos mexicanos**. Por ejemplo, `$32.50` se almacena como `3250`. Los tipos de punto flotante (`REAL`) aproximan algunos decimales y podrían producir diferencias al sumar dinero; los enteros evitan ese problema. La interfaz puede dividir entre 100 al mostrar el importe.

El stock no se guarda en `productos`: se registra una cantidad por cada lote. La vista `vista_inventario` suma esos lotes y calcula existencias totales y disponibles. Un lote caducado no se cuenta como disponible para vender. Los movimientos son el historial de cambios, no una segunda copia del saldo.

Las fechas se almacenan como texto ISO (`AAAA-MM-DD` y `AAAA-MM-DD HH:MM:SS`), que SQLite puede ordenar y comparar. Los nombres de tablas y columnas usan español sencillo, sin espacios ni acentos.

## 1. `categorias`

1. **Objetivo:** mantener la lista de categorías del catálogo.
2. **Necesidad:** permite separar medicamentos, higiene, primeros auxilios y otros artículos sin repetir el nombre de la categoría en cada producto.
3. **Información:** identificador, nombre único y descripción opcional.
4. **Columnas:** `id_categoria` identifica la categoría; `nombre` es obligatorio y único; `descripcion` aclara su uso.
5. **Clave primaria:** `id_categoria`.
6. **Claves foráneas:** no tiene.
7. **Relaciones:** una categoría puede clasificar muchos productos; cada producto pertenece a una categoría.
8. **Ejemplo:** el producto “Alcohol antiséptico” se clasifica en “Primeros auxilios”.
9. **Sin esta tabla:** cada producto repetiría texto de categoría, con variaciones como “Vitaminas”, “vitaminas” y “Vitamina”.

## 2. `proveedores`

1. **Objetivo:** guardar los datos de contacto de quienes suministran productos.
2. **Necesidad:** permite saber a quién solicitar reposición y de quién provino un lote.
3. **Información:** nombre, teléfono y correo opcional.
4. **Columnas:** `id_proveedor` identifica al proveedor; `nombre` y `telefono` describen el contacto; `correo_electronico` puede quedar vacío y, si se captura, no se repite.
5. **Clave primaria:** `id_proveedor`.
6. **Claves foráneas:** no tiene.
7. **Relaciones:** un proveedor puede suministrar muchos lotes; un lote puede no tener proveedor registrado (`NULL`).
8. **Ejemplo:** el lote `PAR-2026-A` fue recibido de “Distribuidora Salud del Centro”.
9. **Sin esta tabla:** habría que escribir los datos del proveedor en cada lote y sería difícil corregirlos o consultarlos juntos.

## 3. `usuarios`

1. **Objetivo:** identificar quién opera y registra movimientos.
2. **Necesidad:** permite saber qué cajero realizó una venta o quién registró una entrada.
3. **Información:** nombre, nombre de usuario único, rol y estado activo.
4. **Columnas:** `nombre_usuario` evita duplicar identificadores; `rol` solo admite `administrador` o `cajero`; `activo` es 1 o 0.
5. **Clave primaria:** `id_usuario`.
6. **Claves foráneas:** no tiene.
7. **Relaciones:** un usuario puede registrar muchas ventas y movimientos.
8. **Ejemplo:** las ventas de caja se relacionan con el usuario `luis.cajero.demo`.
9. **Sin esta tabla:** las operaciones no tendrían responsable identificable.

No se incluye contraseña porque esta etapa no implementa autenticación. Si se incorpora después, nunca se debe guardar la contraseña original: se guarda un hash calculado con un algoritmo especializado para contraseñas, como Argon2id o bcrypt, junto con su sal. El inicio de sesión debe validar ese hash mediante una biblioteca confiable.

## 4. `productos`

1. **Objetivo:** guardar los datos generales de cada artículo que se vende.
2. **Necesidad:** concentra el nombre, código, categoría y precios vigentes sin mezclarlos con una venta específica.
3. **Información:** código de barras, nombre comercial, descripción, categoría, precios de compra/venta en centavos, stock mínimo y estado.
4. **Columnas:** `codigo_barras` es único; `id_categoria` clasifica el artículo; `precio_compra_centavos` y `precio_venta_centavos` son enteros no negativos/positivos; `activo` permite ocultarlo sin borrarlo del historial.
5. **Clave primaria:** `id_producto`.
6. **Clave foránea:** `id_categoria` referencia `categorias`.
7. **Relaciones:** una categoría tiene muchos productos; un producto puede tener lotes y aparecer en muchas partidas de venta.
8. **Ejemplo:** el código `7501000000011` identifica una presentación de paracetamol, sin importar cuántos lotes existan.
9. **Sin esta tabla:** el sistema no tendría catálogo ni una entidad estable a la cual enlazar lotes y ventas.

Los productos históricos no se borran: se marcan inactivos. La clave foránea además impide eliminar un producto que todavía esté relacionado con lotes o partidas.

## 5. `lotes`

1. **Objetivo:** controlar la cantidad disponible de cada lote recibido.
2. **Necesidad:** dos cajas del mismo medicamento pueden provenir de lotes distintos y vencer en fechas diferentes. El POS debe saber cuál vender primero y cuál retirar.
3. **Información:** producto, proveedor opcional, número de lote, fecha de caducidad opcional, recepción y existencia actual.
4. **Columnas:** `numero_lote` se identifica dentro de un producto; `fecha_caducidad` acepta `NULL` para artículos sin caducidad conocida/aplicable; `existencias` no puede ser negativa.
5. **Clave primaria:** `id_lote`.
6. **Claves foráneas:** `id_producto` referencia `productos`; `id_proveedor` referencia `proveedores`.
7. **Relaciones:** un producto y un proveedor pueden relacionarse con muchos lotes; las ventas y movimientos apuntan al lote concreto.
8. **Ejemplo:** paracetamol puede tener lote A con 40 piezas y lote B con 12 piezas que vence en 25 días.
9. **Sin esta tabla:** solo existiría una suma general; no se podrían detectar caducidades ni vender/retirar el lote correcto.

La vista `vista_inventario` suma las existencias. No se duplica un saldo total en `productos`, que podría quedar distinto de la suma real. Los lotes caducados se muestran en el total físico, pero se excluyen del saldo disponible para venta.

## 6. `ventas`

1. **Objetivo:** registrar la cabecera de cada operación de caja.
2. **Necesidad:** agrupa fecha, cajero, método de pago y total de una compra completa.
3. **Información:** fecha/hora, usuario, total en centavos y método de pago.
4. **Columnas:** `fecha_hora` usa formato ISO; `total_centavos` no puede ser negativo; `metodo_pago` se limita a efectivo, tarjeta, transferencia u otro.
5. **Clave primaria:** `id_venta`.
6. **Clave foránea:** `id_usuario` referencia al cajero/administrador que registró la venta.
7. **Relaciones:** una venta tiene una o varias filas en `detalle_ventas`; también puede originar movimientos de salida.
8. **Ejemplo:** ticket 9001 agrupa dos productos y guarda el pago en efectivo.
9. **Sin esta tabla:** no habría un ticket que agrupe los productos ni se podría consultar la venta por fecha o cajero.

## 7. `detalle_ventas`

1. **Objetivo:** guardar cada producto y lote que forma parte de una venta.
2. **Necesidad:** una venta contiene varios productos y un producto aparece en muchas ventas; esta tabla resuelve esa relación muchos a muchos.
3. **Información:** venta, producto, lote, cantidad, precio unitario aplicado y subtotal.
4. **Columnas:** `precio_unitario_centavos` es una fotografía del precio al vender; `cantidad` debe ser mayor que cero; `subtotal_centavos` debe coincidir con cantidad por precio.
5. **Clave primaria:** `id_detalle`.
6. **Claves foráneas:** `id_venta`, `id_producto` y el par (`id_lote`, `id_producto`) apuntan a la venta, producto y lote correspondiente.
7. **Relaciones:** una venta tiene varias partidas; un producto/lote puede figurar en muchas partidas.
8. **Ejemplo:** un ticket puede guardar 2 cajas de paracetamol a 3250 centavos cada una y 1 caja de loratadina a 4500 centavos.
9. **Sin esta tabla:** no se sabría qué artículos integran una venta. Guardar varios productos en una sola columna dificultaría búsquedas, sumas y control de stock.

Se conserva el precio aplicado en la partida, aunque el precio actual del producto cambie. Un trigger impide vender un lote caducado o con existencia insuficiente, descuenta el lote y registra el movimiento al insertar la partida. La aplicación debe hacer `ROLLBACK` de toda la transacción si cualquier partida falla.

## 8. `movimientos_inventario`

1. **Objetivo:** conservar la bitácora de entradas, salidas y ajustes de existencias.
2. **Necesidad:** permite explicar por qué cambió el saldo de un lote y auditar quién registró el cambio.
3. **Información:** lote, tipo, cantidad positiva, fecha, usuario, venta opcional y observación.
4. **Columnas:** `tipo` admite `entrada`, `salida` o `ajuste`; `cantidad` siempre es positiva; `id_venta` solo se completa en salidas de venta.
5. **Clave primaria:** `id_movimiento`.
6. **Claves foráneas:** `id_lote`, `id_usuario` y `id_venta` apuntan al lote, responsable y venta (venta puede ser `NULL` en entradas/ajustes).
7. **Relaciones:** un lote acumula movimientos; un usuario registra muchos movimientos; una venta puede generar muchas salidas.
8. **Ejemplo:** recibir 24 unidades crea un movimiento `entrada`; vender dos unidades crea automáticamente un movimiento `salida`.
9. **Sin esta tabla:** se conocería el saldo actual, pero no cómo se obtuvo ni quién lo modificó.

El saldo operativo está en cada lote; los movimientos son el historial de eventos. Esta separación evita tener un segundo total general editable y permite revisar diferencias. Los ajustes quedan identificados como eventos.

## Diagrama entidad-relacion

```mermaid
erDiagram
    CATEGORIAS ||--o{ PRODUCTOS : clasifica
    PRODUCTOS ||--o{ LOTES : tiene
    PROVEEDORES o|--o{ LOTES : suministra
    USUARIOS ||--o{ VENTAS : registra
    VENTAS ||--|{ DETALLE_VENTAS : contiene
    PRODUCTOS ||--o{ DETALLE_VENTAS : vendido
    LOTES ||--o{ DETALLE_VENTAS : despachado
    LOTES ||--o{ MOVIMIENTOS_INVENTARIO : genera
    USUARIOS ||--o{ MOVIMIENTOS_INVENTARIO : registra
    VENTAS o|--o{ MOVIMIENTOS_INVENTARIO : origina

    CATEGORIAS {
        INTEGER id_categoria PK
        TEXT nombre UK
        TEXT descripcion
    }
    PROVEEDORES {
        INTEGER id_proveedor PK
        TEXT nombre
        TEXT telefono
        TEXT correo_electronico UK
    }
    USUARIOS {
        INTEGER id_usuario PK
        TEXT nombre
        TEXT nombre_usuario UK
        TEXT rol
        INTEGER activo
    }
    PRODUCTOS {
        INTEGER id_producto PK
        TEXT codigo_barras UK
        TEXT nombre_comercial
        INTEGER id_categoria FK
        INTEGER precio_compra_centavos
        INTEGER precio_venta_centavos
        INTEGER stock_minimo
        INTEGER activo
    }
    LOTES {
        INTEGER id_lote PK
        INTEGER id_producto FK
        INTEGER id_proveedor FK
        TEXT numero_lote
        TEXT fecha_caducidad
        INTEGER existencias
    }
    VENTAS {
        INTEGER id_venta PK
        TEXT fecha_hora
        INTEGER id_usuario FK
        INTEGER total_centavos
        TEXT metodo_pago
    }
    DETALLE_VENTAS {
        INTEGER id_detalle PK
        INTEGER id_venta FK
        INTEGER id_producto FK
        INTEGER id_lote FK
        INTEGER cantidad
        INTEGER precio_unitario_centavos
        INTEGER subtotal_centavos
    }
    MOVIMIENTOS_INVENTARIO {
        INTEGER id_movimiento PK
        INTEGER id_lote FK
        INTEGER id_usuario FK
        INTEGER id_venta FK
        TEXT tipo
        INTEGER cantidad
        TEXT fecha_hora
    }
```

Una línea uno-a-muchos significa que un registro padre puede tener varios registros hijos. Por ejemplo, un producto puede tener varios lotes; cada lote pertenece a un solo producto. Las tablas de detalle y movimientos preservan qué artículo/lote estuvo involucrado.

## Vistas y reglas automáticas

- `vista_inventario` calcula stock total y disponible por producto.
- `vista_existencias_lotes` marca lotes caducados.
- `trg_detalle_validar_lote` rechaza productos inactivos, lotes caducados o ventas mayores al stock del lote.
- `trg_detalle_descontar_lote` descuenta existencias, registra la salida y recalcula el total del ticket.
- `trg_detalle_no_borrar` protege el historial.

<<<<<<< HEAD
SQLite aplica claves foráneas solo si se ejecuta `PRAGMA foreign_keys = ON` en cada conexión. `Conexion.java` del POS lo activa al abrir cada conexión.
=======
SQLite aplica claves foráneas solo si se ejecuta `PRAGMA foreign_keys = ON` en cada conexión. `Database.java` del POS lo activa al abrir cada conexión.
>>>>>>> be60157594d2e4b421bbe8e3d7444801f72daed7
