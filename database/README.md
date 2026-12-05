# Base SQLite de ejemplo

## Base de ejemplo y copia de trabajo

`database/farmacia-ejemplo.db` es una copia consistente de la base ficticia preparada para la evaluacion. Es la unica base versionada y se incluye en el WAR como recurso binario sin filtrado.

Sin configurar opciones adicionales, al primer inicio se copia a:

```text
${user.home}/farmacia-pos/farmacia.sqlite
```

En Windows normalmente corresponde a `C:/Users/TU_USUARIO/farmacia-pos/farmacia.sqlite`. Si Tomcat corre como servicio, se usa la carpeta del usuario de ese servicio. Debe tener permisos de escritura.

La aplicacion trabaja solamente con esta copia. No genera tablas ni datos mediante SQL. Si la copia ya existe, la conserva sin reemplazarla: ventas y ajustes sobreviven a reinicios, compilaciones, despliegues y actualizaciones con Git. Una actualizacion de la plantilla NO cambia una copia local existente.

Para usar otra base existente, configurar en las opciones Java de Tomcat:

```text
-Dfarmacia.db=C:/Entrega/farmacia.db
```

Si la ruta contiene espacios, usar comillas. Una ruta explicita inexistente produce un error: no se copia la plantilla en esa ruta. Si configuraste esta opcion anteriormente y ahora quieres usar la copia automatica, retirala y reinicia Tomcat. Tambien se admite la propiedad anterior `farmacia.db.path`.

Para volver al estado de ejemplo: detener Tomcat, respaldar y renombrar la copia de trabajo y reiniciar. No borrar una base sin respaldo. Para compartir cambios de la plantilla, reemplazarla intencionalmente con una copia consistente de datos ficticios; no usarla directamente como base operativa.


## Ejecutar y verificar

Compilar con `mvn clean package` y desplegar el WAR en Tomcat 9. La primera compilacion puede descargar dependencias. Las pruebas usan carpetas temporales y verifican que la plantilla no cambie al modificar la copia de trabajo. Los scripts SQL son solo para pruebas y no se ejecutan al iniciar.

La plantilla contiene datos ficticios proporcionados por el autor. Sus fechas son fijas; con el tiempo algunos lotes caducaran.
