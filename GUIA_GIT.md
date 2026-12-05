# Guía de Git para farmaciaPOS

## Diagnóstico del 4 de diciembre de 2026

El proyecto local y `https://github.com/Brayan-Guerrero/ProyectoPaginaWeb.git` comparten historial. El nombre distinto no es un error. Se trabaja en `master`, que sigue a `origin/master`; la referencia predeterminada remota apunta a `main`, pero no se cambió de rama.

No había merge pendiente ni conflictos. Había un cambio preparado en ventas.jsp y su copia generada en target: quitar un punto del texto. Se conservó el cambio del código fuente en un commit.

Antes de fetch, la referencia local origin/master parecía actualizada. Después de `git fetch origin`, aparecieron nueve commits nuevos, desde f8b79b8 hasta a0f0f10, que eliminan src, pom.xml, database, target y otros archivos; el remoto queda con README.md. Esta es la causa actual del rechazo de un push normal. No se integraron esas eliminaciones ni se publicó: hace falta confirmar si se desea recuperar la aplicación sobre ese historial o respetar las eliminaciones. No se descarta ninguna versión automáticamente.

Target, una base SQLite de ejecución, respaldos y configuración local estaban rastreados aunque .gitignore ya los mencionaba. Se retiró únicamente su seguimiento, conservando los archivos físicos. `ter` era una captura de ayuda de less y también dejó de rastrearse. Los scripts SQL necesarios faltaban en database; se recuperaron sin cambios desde el respaldo del proyecto, con datos ficticios. La base local no se modificó.

## Conceptos

- Un **commit** guarda una versión de los archivos preparados con git add y un mensaje explicativo.
- Una **rama** es una referencia a una línea de commits. Crear una rama de seguridad no duplica los archivos ni cambia la rama actual.
- Un **remoto** es otro repositorio, normalmente en GitHub. `origin` es su nombre local.
- **fetch** descarga commits y actualiza referencias remotas sin integrar archivos.
- **pull** hace fetch e integra los cambios; conviene revisar primero cuando hay dudas.
- **push** publica commits. No guarda cambios que todavía no están confirmados.
- **merge** une historiales, preservando los commits de ambos lados. Si hay cambios incompatibles, Git pide resolver conflictos.

## Exclusiones y archivos privados

`.gitignore` contiene reglas; no es una carpeta ni cifra información. No afecta automáticamente a archivos ya rastreados. Para quitar seguimiento sin borrar la copia local: `git rm --cached archivo` o `git rm -r --cached target`.

Target contiene clases, WAR y dependencias generadas por Maven: varía entre equipos, genera conflictos y se reconstruye con Maven. Se conserva pom.xml, src, recursos, scripts SQL y documentación. Las bases locales de database y farmacia-pos se excluyen; no se ignoran indiscriminadamente todas las bases en cualquier carpeta, pues un recurso académico reproducible podría necesitar versionarse. Los archivos auxiliares SQLite sí se ignoran.

Usar privado/ para respaldos y notas locales. Nunca guardar tokens en código o documentación. Quitar seguimiento no elimina datos de commits anteriores: el historial previo puede conservar bases ya publicadas. No se reescribió ese historial.

## Saltos de línea y editor

LF y CRLF son formas de terminar líneas. `.gitattributes` define LF para Java, JSP, CSS, XML, SQL y documentación; CRLF para bat/cmd, y tratamiento binario para imágenes, JAR y bases. La configuración local usa core.autocrlf=false, core.eol=lf y core.safecrlf=warn. No se cambió configuración global.

Se ejecutó `git add --renormalize .` fuera de una fusión y se revisó el diff: el commit de atributos no cambió contenido de código. Una advertencia de conversión no significa pérdida de código; expresa que Git normalizará la representación de las líneas.

Se comprobó Notepad y se configuró `git config --local core.editor notepad.exe`. Usar `git commit -m "Mensaje descriptivo"` evita un editor. Para un merge automático se puede usar `git merge --no-edit origin/master`; si hay conflictos, resolverlos y completar con `git commit -m "Integrar cambios locales y remotos"`.

## Trabajo cotidiano en equipo

1. Ejecutar `git status` y guardar todos los archivos en NetBeans. Git no detecta cambios que siguen solo en la memoria del editor.
2. Ejecutar `git fetch origin` y revisar `git log --oneline --graph --all -n 20` y `git diff --stat HEAD origin/master`.
3. Con los cambios locales confirmados, integrar con `git merge --no-edit origin/master`. Ante eliminaciones inesperadas, consultar al compañero antes de integrar.
4. Programar; revisar `git diff`; preparar archivos concretos con `git add ruta` y revisar `git diff --cached`.
5. Ejecutar `mvn package` y comprobar `git status`.
6. Confirmar con `git commit -m "Descripcion concreta"`.
7. Hacer fetch nuevamente, integrar novedades si existen, repetir pruebas y ejecutar `git push origin master`.

No copiar target de otro compañero. Cada integrante debe generar sus propios artefactos. Evitar editar simultáneamente la misma sección sin coordinarse.

## Resolver conflictos

1. Ver `git status` y `git ls-files -u`.
2. Leer cada archivo y comparar las dos versiones: los marcadores `<<<<<<<`, `=======` y `>>>>>>>` delimitan el conflicto.
3. Editar una versión que conserve los cambios válidos de ambos. No elegir ours/theirs para todo el proyecto.
4. Eliminar marcadores, revisar el diff y ejecutar pruebas.
5. Usar `git add archivo` para cada resolución.
6. Cuando no queden conflictos, `git commit -m "Resolver conflictos e integrar cambios"`.
7. Publicar con push normal. Si GitHub cambió otra vez, fetch y revisión antes de intentar de nuevo.

## Respaldo y recuperación

La rama local `seguridad/antes-sincronizacion-20261204` apunta al commit original f2bbab5. No se publicó. Se guardaron en `privado/git-respaldo-20261204/` el índice original, parches de cambios preparados/no preparados y copias de src, pom, README y configuración. Los archivos ignorados existentes no se borraron ni se utilizaron en un stash.

Para inspeccionar el estado anterior sin reemplazar el trabajo actual:

```powershell
git show seguridad/antes-sincronizacion-20261204:pom.xml
git worktree add ../farmaciaPOS-recuperacion seguridad/antes-sincronizacion-20261204
```

Elegir una carpeta de recuperación nueva. Sobre esa copia se puede revisar y aplicar el parche con `git apply --check RUTA_ABSOLUTA/cambios-preparados.patch` y luego `git apply RUTA_ABSOLUTA/cambios-preparados.patch`. El parche también contiene una copia generada de ventas.jsp; recuperar preferentemente la fuente. No sustituir a ciegas el índice actual por el respaldado.

## Comandos peligrosos

Push forzado puede sobrescribir trabajo remoto; reset --hard descarta cambios locales; clean -fd borra archivos no rastreados; borrar .git elimina el historial local y configuración. No se usaron. Tampoco se cambió el remoto ni se eliminaron commits. Un stash no debe utilizarse como sustituto de resolver una fusión pendiente.

## Verificación y estado pendiente

Se ejecutó Maven 3.9.11 de NetBeans con `mvn -B package`: BUILD SUCCESS, nueve pruebas, cero fallos. Se conservaron las funcionalidades y el cambio de ventas.jsp. No se probó la interfaz visual.

La configuración local está preparada. La integración de los nueve commits de borrado y el push están pendientes de la confirmación de su intención; no se afirma que GitHub esté sincronizado. Si aparece un error de autenticación al publicar, iniciar sesión con el gestor de credenciales de Git para Windows y comprobar permisos sobre el repositorio; nunca pegar tokens en el chat o guardarlos en el remoto.
