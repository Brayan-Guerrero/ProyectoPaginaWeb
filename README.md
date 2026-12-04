# Farmacia POS

POS escolar de farmacia con Java 8, Servlets, JSP/JSTL, Maven y **SQLite**. La aplicación conserva las pantallas del punto de venta y usa el archivo de base local creado desde los scripts SQL.

## Funciones

- Panel con ventas del día, artículos y alertas de existencias bajas.
- Catálogo de productos con código de barras, alta, ajuste de existencias y desactivación segura.
- Venta de varios productos con validación de lotes/caducidad, transacción y descuento automático.
- Historial de tickets con cajero, fecha, partidas y total.
- Lotes, proveedores, categorías, usuarios de demostración y movimientos de inventario.

## Base de datos

<<<<<<< HEAD
Los scripts están en `database/`. Al iniciar, la aplicación crea el esquema y carga los datos ficticios desde `01_crear_tablas.sql` y `02_datos_iniciales.sql`. SQLite JDBC se empaqueta con Maven. Por defecto, el archivo se guarda en `${user.dir}/farmacia-pos/farmacia.sqlite`; puede cambiarse con la propiedad Java `-Dfarmacia.db.path=ruta/archivo.sqlite`.
=======
Los scripts están en `database/`. Al iniciar, la aplicación crea el esquema y carga los datos ficticios desde `01_crear_tablas.sql` y `02_datos_iniciales.sql`. SQLite JDBC se empaqueta con Maven. Por defecto, el archivo se guarda en `${user.home}/farmacia-pos/farmacia.sqlite`; puede cambiarse con la propiedad Java `-Dfarmacia.db.path=ruta/archivo.sqlite`.
>>>>>>> be60157594d2e4b421bbe8e3d7444801f72daed7

La guía [GUIA_IMPLEMENTACION.md](GUIA_IMPLEMENTACION.md) explica cómo abrir esa base desde DB Browser for SQLite o `sqlite3`. [EXPLICACION_BASE_DATOS.md](EXPLICACION_BASE_DATOS.md) documenta las tablas y contiene el diagrama entidad-relación.

## Ejecutar el POS

1. Instala JDK 8 o posterior, Maven y Tomcat 9.
2. En la raíz del proyecto ejecuta `mvn clean package`.
3. Copia `target/farmaciaPOS.war` a `TOMCAT_HOME/webapps/` e inicia Tomcat.
4. Abre `http://localhost:8080/farmaciaPOS/`.

El controlador activa `PRAGMA foreign_keys = ON` en cada conexión. El proyecto es didáctico y no incluye autenticación ni facturación electrónica.
<<<<<<< HEAD


## Organización MVC sencilla

La interfaz actual sigue siendo web (JSP y Servlets). Esta refactorización separa el código existente; no implementa todavía JavaFX ni autenticación.

- `model`: `Producto`, `Venta`, `LineaVenta` y `Resumen`, con datos tipados y getters que también usan las JSP.
- `dao`: `ProductoDao`, `InventarioDao`, `VentaDao` y `ResumenDao` ejecutan SQL mediante JDBC. `JdbcUtil` comparte el registro de movimientos y la lectura del último identificador.
- `service/FarmaciaService`: valida los datos antes de solicitar operaciones a los DAO.
- `controller/FarmaciaServlet`: recibe formularios, llama al servicio y selecciona la vista. Conserva las rutas `/app/*`.
- `config/Conexion`: abre SQLite e inicializa los scripts.
- `config/AppListener`: inicia la base al desplegar, llamando directamente a `Conexion`.

Flujo: **JSP → controlador → servicio → DAO → SQLite**. Los DAO devuelven modelos que el controlador entrega a las JSP.

Los importes se consultan como centavos enteros y los getters de presentación devuelven BigDecimal. Una venta conserva la transacción y FEFO originales: los triggers descuentan cada lote, registran movimientos y actualizan el total. Ante cualquier error, el DAO hace rollback.

El ajuste de existencias modifica solamente unidades no caducadas, coherente con el stock disponible mostrado en pantalla. La desactivación conserva los registros históricos.

## Verificación de esta refactorización

Ejecutar `mvn clean package`. Las pruebas JUnit usan archivos SQLite temporales independientes. Cubren modelos/importes, registro/desactivación, FEFO con varios lotes, rollback, caducados, validaciones y persistencia.

No se ha verificado visualmente el despliegue en Tomcat. Se mantienen las limitaciones previas: usuario de caja fijo, pagos en efectivo y ausencia de autenticación, administración de usuarios y módulos completos de lotes/proveedores.

La propiedad `farmacia.db` tiene prioridad sobre `farmacia.db.path`. Para abrir la base existente de este proyecto, configura una ruta absoluta, por ejemplo `-Dfarmacia.db=C:/ruta/farmaciaPOS/database/farmacia.db`. No se modifica ni se empaqueta ese archivo durante las pruebas.


## Archivos locales y Git

`.gitignore` es un archivo de reglas, no una carpeta de almacenamiento. `privado/` permite guardar notas y configuración privada local; no se empaqueta en el WAR. No pongas contraseñas en código, JSP, SQL versionado ni README.

Se excluyen `target/`, `respaldo*/`, `privado/`, bases SQLite y sus archivos auxiliares, `.env`, claves y configuración local del IDE. Las bases, respaldos y artefactos antes rastreados se retiraron del índice con `git rm --cached`, conservando sus copias locales. Estas exclusiones no cifran los archivos.

Los scripts de esquema y datos ficticios en `database/` sí se versionan: son necesarios para crear la aplicación y ejecutar sus pruebas. Los archivos de la antigua carpeta `.gitignore` se conservaron en `privado/`; los scripts requeridos volvieron a `database/`.

**Historial de GitHub:** dejar de rastrear un archivo no lo borra de commits anteriores. Si una base o un archivo con credenciales ya fue publicado, sus versiones anteriores pueden seguir accesibles; habría que tratar ese historial aparte y cambiar cualquier credencial expuesta. Esta limpieza no reescribe el historial ni publica cambios.

## Limpieza del proyecto

Se retiraron las clases de ejemplo REST, configuración JPA/CDI sin uso, la fachada Database y utilidades no integradas. La dependencia Java EE completa se sustituyó por Servlet API 4.0.1. Se mantuvieron las imágenes utilizadas por las JSP y los datos locales.

La inicialización solo carga datos ficticios cuando no existen usuarios. Se corrigió el cierre de conexión si falla la configuración de SQLite. Las pruebas cubren también que reiniciar no reinserte datos iniciales eliminados.
=======
>>>>>>> be60157594d2e4b421bbe8e3d7444801f72daed7
