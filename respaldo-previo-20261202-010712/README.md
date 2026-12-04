# Farmacia POS

POS escolar de farmacia con Java 8, Servlets, JSP/JSTL, Maven y **SQLite**. La aplicación conserva las pantallas del punto de venta y usa el archivo de base local creado desde los scripts SQL.

## Funciones

- Panel con ventas del día, artículos y alertas de existencias bajas.
- Catálogo de productos con código de barras, alta, ajuste de existencias y desactivación segura.
- Venta de varios productos con validación de lotes/caducidad, transacción y descuento automático.
- Historial de tickets con cajero, fecha, partidas y total.
- Lotes, proveedores, categorías, usuarios de demostración y movimientos de inventario.

## Base de datos

Los scripts están en `database/`. Al iniciar, la aplicación crea el esquema y carga los datos ficticios desde `01_crear_tablas.sql` y `02_datos_iniciales.sql`. SQLite JDBC se empaqueta con Maven. Por defecto, el archivo se guarda en `${user.home}/farmacia-pos/farmacia.sqlite`; puede cambiarse con la propiedad Java `-Dfarmacia.db.path=ruta/archivo.sqlite`.

La guía [GUIA_IMPLEMENTACION.md](GUIA_IMPLEMENTACION.md) explica cómo abrir esa base desde DB Browser for SQLite o `sqlite3`. [EXPLICACION_BASE_DATOS.md](EXPLICACION_BASE_DATOS.md) documenta las tablas y contiene el diagrama entidad-relación.

## Ejecutar el POS

1. Instala JDK 8 o posterior, Maven y Tomcat 9.
2. En la raíz del proyecto ejecuta `mvn clean package`.
3. Copia `target/farmaciaPOS.war` a `TOMCAT_HOME/webapps/` e inicia Tomcat.
4. Abre `http://localhost:8080/farmaciaPOS/`.

El controlador activa `PRAGMA foreign_keys = ON` en cada conexión. El proyecto es didáctico y no incluye autenticación ni facturación electrónica.
