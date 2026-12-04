# Guia de implementacion SQLite

## 1. Requisitos y archivos

Se necesita SQLite 3 (o DB Browser for SQLite). El proyecto Java actual usa el controlador JDBC Xerial para leer/escribir el mismo archivo. Los scripts están en `database/`:

1. `01_crear_tablas.sql`
2. `02_datos_iniciales.sql`
3. `03_operaciones.sql` (ejemplos; ejecutar cada bloque necesario)
4. `04_pruebas.sql` (consultas de comprobación)

La aplicación empaqueta los dos primeros scripts como recursos y crea la base en `${user.home}/farmacia-pos/farmacia.sqlite` al iniciarse. El usuario puede usar esa misma ruta desde SQLite/DB Browser.

## 2. Crear la base desde la terminal

En Windows, abre PowerShell o CMD en la raíz del proyecto. Si `sqlite3` está en el PATH:

```text
sqlite3 farmacia.sqlite
```

En la consola interactiva de SQLite:

```sql
.read database/01_crear_tablas.sql
.read database/02_datos_iniciales.sql
.tables
```

Para terminar, escribe `.quit`. Si usas una ruta diferente para la base, recuerda que el POS Java utiliza por defecto `${user.home}/farmacia-pos/farmacia.sqlite`; se puede indicar otra ruta con la propiedad Java `-Dfarmacia.db.path=ruta/archivo.sqlite`.

La primera secuencia crea el esquema y luego inserta categorías, proveedores, usuarios demo, productos, lotes y movimientos de muestra. Los scripts iniciales usan `INSERT OR IGNORE`, de modo que volver a ejecutarlos no duplica esos identificadores.

## 3. Crear/abrir usando DB Browser for SQLite

1. Abre DB Browser for SQLite y elige **Nueva base de datos** o **Abrir base de datos**.
2. Guarda/abre `farmacia.sqlite`.
3. Ve a **Ejecutar SQL**.
4. Abre `database/01_crear_tablas.sql`, ejecútalo y guarda cambios.
5. Abre y ejecuta `database/02_datos_iniciales.sql`; guarda cambios.
6. En **Examinar datos**, revisa las tablas `productos`, `lotes`, `ventas` y `detalle_ventas`.
7. Para operaciones o comprobaciones, abre el script correspondiente y ejecuta la consulta/bloque seleccionado.

## 4. Comprobar tablas y relaciones

En SQLite:

```sql
.tables
.schema productos
PRAGMA foreign_keys = ON;
PRAGMA foreign_key_check;
```

`.tables` lista tablas y vistas. `.schema productos` muestra la definición de la tabla (comando propio de la consola `sqlite3`). `PRAGMA foreign_key_check` debe devolver cero filas. En DB Browser, las tablas aparecen en **Examinar datos** y las consultas se escriben en **Ejecutar SQL**.

<<<<<<< HEAD
Las claves foráneas se activan por conexión y no se guardan como una preferencia permanente dentro del archivo. Por eso `PRAGMA foreign_keys = ON` aparece en los scripts y `Conexion.java` lo ejecuta cada vez que abre SQLite.
=======
Las claves foráneas se activan por conexión y no se guardan como una preferencia permanente dentro del archivo. Por eso `PRAGMA foreign_keys = ON` aparece en los scripts y `Database.java` lo ejecuta cada vez que abre SQLite.
>>>>>>> be60157594d2e4b421bbe8e3d7444801f72daed7

## 5. Ejecutar consultas

Abre `database/03_operaciones.sql` y selecciona las consultas que quieras ejecutar. Para una búsqueda por nombre, sustituye el texto `paracetamol`; para código de barras, cambia `7501000000011`. Los importes son centavos: 3250 equivale a $32.50 MXN. Las fechas usan formato ISO, que SQLite compara correctamente.

El bloque de entrada crea un lote y registra su movimiento dentro de una transacción. Puede repetirse solo después de cambiar el identificador único de lote `PAR-ENTRADA-2026-01`.

## 6. Registrar una venta de varios productos

El ejemplo de `03_operaciones.sql` registra el ticket 9001 con dos partidas. En una aplicación Java, el flujo recomendado es:

1. Abrir una conexión, activar `PRAGMA foreign_keys = ON` y llamar `setAutoCommit(false)`.
2. Insertar la cabecera en `ventas`.
3. Insertar una fila de `detalle_ventas` por lote y producto vendido.
4. El trigger valida disponibilidad, descuenta el lote, agrega el movimiento de salida y actualiza el total.
5. Si todos los detalles se guardaron, ejecutar `commit()`; si alguna inserción falla, ejecutar `rollback()`.

No se debe confirmar (`COMMIT`) una venta si hubo error. El trigger rechaza un lote insuficiente/caducado, y la transacción revierte también las partidas previas del mismo ticket.

## 7. Verificar disminución de existencias

Antes y después de registrar una venta, consulta:

```sql
SELECT numero_lote, existencias FROM lotes WHERE id_lote = 1;
SELECT id_venta, id_lote, cantidad FROM detalle_ventas WHERE id_venta = 9001;
SELECT tipo, cantidad, id_venta FROM movimientos_inventario WHERE id_venta = 9001;
SELECT total_centavos FROM ventas WHERE id_venta = 9001;
```

La cantidad del lote debe disminuir por la cantidad vendida; debe existir un detalle y un movimiento `salida`, y el total debe equivaler a la suma de subtotales.

## 8. Ejecutar pruebas de consistencia

Ejecuta consultas de `database/04_pruebas.sql`. `PRAGMA foreign_key_check` y la consulta de totales inconsistentes deben devolver cero filas. La sección de stock negativo contiene una operación que debe ser rechazada por `CHECK`; ejecútala separada y haz `ROLLBACK` después del error esperado.

## 9. Notas para el proyecto Java

El driver SQLite JDBC se declara en `pom.xml`; el código usa JDBC normal. La base se guarda fuera del WAR para que sus datos sobrevivan al redepliegue. Para reiniciar los datos de ejemplo, detén Tomcat y elimina el archivo `.sqlite` indicado en la propiedad `farmacia.db.path`; la aplicación lo creará de nuevo desde los scripts empaquetados.
