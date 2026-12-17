# Evidencia de la entrega · 17 de diciembre de 2026

La [matriz de partida](AUDITORIA.md) corresponde a c03de81. La siguiente revisión registra comprobaciones del EFT. El resultado académico depende también de la defensa personal y del criterio docente.

|Indicador|Resultado y evidencia|
|---|---|
|IE1.3.1 · POO · 10%|ChlorineViewModel hereda de ViewModel. MonitorApi extiende MonitoringApi. DemoApi y Retrofit sustituyen la implementación del contrato en pruebas y ejecución. task controla HTTP, E/S y cancelación. Ver networkAndUnexpectedErrorsKeepCache.|
|IE2.3.1 · Modularidad y persistencia · 10%|ChlorineData.kt y ChlorineViewModel.kt. roomReopenAndCascade comprueba reapertura, réplica, conservación y borrado en cascada. En el AVD se guardaron rangos y se consultó la copia tras reiniciar la app.|
|IE2.3.2 · Versiones · 10%|Historial Git conservado desde el proyecto anterior. Revisar git log --oneline y git diff c03de81 HEAD --stat. Trabajo individual sin tablero ni evidencia de un segundo integrante. La exención de Trello fue comunicada por Gabriel.|
|IE2.4.1 · Recursos nativos · 15%|En emulador API 35 se capturó y visualizó una foto y se reemplazó desde el selector de galería. Android registró una notificación del canal chlorine_alerts tras autorizarla. En Windows la prueba unitaria usa URI de archivo para evitar la incompatibilidad de rutas de FileProvider con Robolectric. Se comprobó el proveedor real en Android.|
|IE3.1.1 · Interfaz · 15%|AccessScreen.kt, Dashboard.kt y ChlorineScreens.kt. Se recorrieron acceso, inicio, validación, alta, histórico, detalle, edición, acción atendida, borrado, rangos y consulta local. Registro, recuperación, perfil y los cuatro roles se probaron con HTTP y lógica de cliente. No se recorrió cada combinación visual de rol y permiso.|
|IE3.1.2 · Microservicios · 20%|accounts y monitor con JPA, H2 y API JSON. [22 respuestas HTTP](entrega/pruebas/HTTP.txt) con dos instancias reales, login de cuatro roles, permisos denegados, recuperación, reintentos y CRUD. [Cinco pruebas Spring](entrega/pruebas/Spring.txt).|
|IE3.1.3 · API externa · 5%|ClimateApi con Retrofit. Se observó temperatura y humedad de Melipilla en el panel y se probó el error con un doble.|
|IE3.2.1 · Pruebas · 10%|[Informe Android](entrega/pruebas/android/index.html) y [JaCoCo](entrega/pruebas/cobertura/html/index.html). Se ejecutaron 17 pruebas Android. 11 corresponden a Chloro y 6 al proyecto anterior. Todas pasaron.|
|IE3.3.1 · APK · 5%|[Build](entrega/pruebas/Gradle.txt), [firma v2](entrega/pruebas/Firma.txt) y [APK](entrega/Chloro-EFT.apk). Se verificó RSA 3072 y un firmante. Instalación con adb install -r y arranque en frío del release en API 35. El JKS y su contraseña son privados. Ver README.|

## Medición reproducible

Desde la raíz con JDK 17 y SDK 35 se ejecutó `.\gradlew.bat clean assembleDebug assembleRelease coverage --no-daemon --max-workers=3`. Si Windows mantiene los JAR de Lint bloqueados tras otra compilación, cierra el build activo, ejecuta `.\gradlew.bat --stop` y repite. El script de cobertura en app/build.gradle.kts usa los bytecodes debug de data, model, repository y viewmodel. Excluye Pet* y las implementaciones Room generadas. Incluye almacenamiento fotográfico y SettingsRepository. No mide interfaz, recursos, configuración de arranque ni Java servidor.

- Líneas lógicas cubiertas **415 de 468 (88,7 %)**. Instrucciones 3132 de 3652 (85,8 %). Ramas 140 de 194 (72,2 %).
- [XML original de cobertura](entrega/pruebas/cobertura/coverage.xml). Para ver los HTML, descarga el proyecto y abre index.html localmente.
- SHA-256 del APK **03C5ABE9642A5248C380CBD8E2BACAB69D65F25796AED5B9371618B9B5B76335**.

## Alcance de las pruebas en Android

Se usó un emulador temporal con Android 15. La primera compilación firmada permitió probar cámara, galería, CRUD, acciones y notificación. Después se ajustaron la presentación, la hora chilena y la prueba de rutas. En el APK final se repitieron la instalación y el acceso, se comprobó el panel con tres valores, el rechazo del formulario vacío y el alta de 1,6 mg/L. Al detener el servidor, la app mantuvo la lectura y ofreció reintento. No se probó un teléfono físico ni todas las versiones de Android. No se verificó correo, sensores físicos ni servicio permanente de alertas, que quedan fuera de esta demostración.

[Acceso](entrega/capturas/acceso.png) · [Panel](entrega/capturas/panel.png) · [Formulario](entrega/capturas/formulario.png) · [Validaciones](entrega/capturas/errores.png) · [Historial](entrega/capturas/historial.png) · [Desconexión](entrega/capturas/sin-red.png)
