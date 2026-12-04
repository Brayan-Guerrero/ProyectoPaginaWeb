# Resultados de la refactorizaciÃ³n MVC

Fecha: 2026-12-03.

Se ejecutaron ocho pruebas JUnit sobre SQLite temporal: modelos y precio exacto; alta y desactivaciÃ³n; venta FEFO distribuida entre varios lotes; rollback despuÃ©s de una partida vÃ¡lida; rechazo de lotes caducados; validaciones de entradas; persistencia al reinicializar. Todas pasaron. Se añadió una regresión que verifica que reiniciar no reponga datos ficticios eliminados.

La compilaciÃ³n y el empaquetado Maven se verifican con `mvn clean package`.

Pendientes: prueba visual en Tomcat, navegaciÃ³n y envÃ­o de formularios desde navegador. No se probaron autenticaciÃ³n ni JavaFX porque no estÃ¡n implementados. La base `database/farmacia.db` no se utilizÃ³ en las pruebas.
