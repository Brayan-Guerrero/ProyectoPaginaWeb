Sistema bÃ¡sico de una farmacia en POS, utilizando JSP, SERVLETS y DAO junto a DTO.
Equipo conformado por: 
Brayan Jesus Guerrero Flores
Francisco JesÃºs NuÃ±ez


## Ejecutar

Proyecto web Java con Maven, JSP, Servlets y SQLite. Usar JDK 17 o 25 y Tomcat 9 (API javax.servlet). El c?digo se compila con release 8.

1. Abrir pom.xml en NetBeans.
2. Ejecutar `mvn clean package` (o Limpiar y construir en NetBeans).
3. Desplegar `target/farmaciaPOS.war` en Tomcat 9.
4. Abrir `http://localhost:8080/farmaciaPOS/app/inicio`.

Los scripts de `database/` crean el esquema y los datos ficticios necesarios. El archivo de ejecuci?n se guarda en `farmacia-pos/farmacia.sqlite`, relativo al directorio de trabajo del servidor; puede configurarse una ruta absoluta con `-Dfarmacia.db=C:/datos/farmacia.sqlite`. No se necesita copiar una base privada del repositorio.

La estructura separa `config`, `controller`, `service`, `dao` y `model`. Las vistas est?n en `src/main/webapp/WEB-INF/jsp`. Los recursos SQL se empaquetan desde `database/`; no se necesita una carpeta resources vac?a.

`mvn test` ejecuta las pruebas sobre bases temporales independientes. Los m?dulos actuales incluyen cat?logo, ajuste de existencias, ventas por lotes e historial. No hay autenticaci?n integrada; el sistema conserva usuarios de ejemplo para registrar operaciones.

Consultar [GUIA_GIT.md](GUIA_GIT.md) para sincronizaci?n y recuperaci?n. No subir `target/`, bases locales ni respaldos. Los commits antiguos permanecen en el historial aunque la versi?n actual est? limpia.
