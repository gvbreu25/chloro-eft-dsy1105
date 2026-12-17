# Chloro · DSY1105

**Gabriel Alejandro Abreu Quintero** · Duoc UC Melipilla · Proyecto individual

Chloro permite consultar el cloro libre por granja, galpón y punto de agua. El operario registra una lectura, el supervisor sigue las desviaciones y jefatura consulta el resumen y el historial. Las granjas, los umbrales y los controles son ficticios. El clima de Melipilla proviene de Open-Meteo. No hay sensores físicos ni conexión a AMINO o ERP.

[APK firmado](entrega/Chloro-EFT.apk) · [Auditoría](AUDITORIA.md) · [Comprobaciones](VERIFICACION.md) · [Repositorio EFT](https://github.com/gvbreu25/chloro-eft-dsy1105)

<img src="entrega/capturas/panel.png" width="240" alt="Panel de monitoreo"> <img src="entrega/capturas/formulario.png" width="240" alt="Registro"> <img src="entrega/capturas/historial.png" width="240" alt="Historial">
 
## Puesta en marcha en Windows

1. Usa JDK 21 para los servicios. Si tienes la entrega con los dos JAR en sus carpetas target, pasa al paso 2. Desde un clon de GitHub instala Maven 3.9 y ejecuta en la raíz `mvn -f accounts/pom.xml clean package` y luego `mvn -f monitor/pom.xml clean package`. También puedes ejecutar el objetivo package en cada proyecto Maven desde IntelliJ.
2. Abre **Iniciar.cmd** en la raíz. La primera vez elige una clave de demostración de 8 a 100 caracteres. No uses una clave personal. Mientras escribes, no verás los caracteres. Espera el mensaje «Chloro listo» y deja la consola abierta. Para cerrar usa Ctrl+C. El iniciador requiere libres 8080 y 8081. Consulta server.log en cada servicio si hay un fallo.
3. Abre esta raíz en Android Studio, elige JDK 17 para Gradle y comprueba que tienes SDK 35, Build Tools 35.0.0 y un emulador Android 8 o posterior. La prueba se hizo con API 35. Pulsa Run en app o arrastra el APK de entrega al emulador. Con ADB puedes usar `adb install -r entrega/Chloro-EFT.apk`.
4. Entra con **administrador@chloro.test** y la clave elegida. Comprueba que aparecen tres controles en una base nueva. Desde Rangos autoriza las notificaciones. Prueba registrar 1,5 mg/L, adjuntar una imagen, abrir el historial, editar el control y resolver la alerta. Eliminar pide confirmación y borra también sus acciones.
5. Para cambiar de rol, pulsa el icono de perfil y Cerrar sesión. Los datos persisten al reiniciar los servicios. Si reinicias cuentas, vuelve a iniciar sesión porque los tokens viven en memoria.

En otro sistema, con los JAR ya compilados, ejecuta `java Iniciar.java` desde la raíz con JDK 21. Para desarrollo también puedes iniciar cada ChloroApplication desde la carpeta de su servicio. En ese caso define CHLORO_DEMO en el proceso de cuentas al crear las cuentas de ensayo. Usa el iniciador en el primer arranque para evitar una base sin roles precargados.

## Roles

|Correo de demostración|Permisos|
|---|---|
|jefatura@chloro.test|Consultar resumen, alertas, puntos, históricos y rangos.|
|operario@chloro.test|Además registrar controles, fotos, simulaciones y seguimiento.|
|supervisor@chloro.test|Además editar mediciones, cambiar umbrales y cerrar desviaciones.|
|administrador@chloro.test|Además eliminar controles y acciones asociadas.|

Todas las cuentas pueden editar su nombre. Las cuatro anteriores usan la misma clave inicial solo para la demostración local. La clave permanece protegida en H2 con PBKDF2-HMAC-SHA256, sal aleatoria y 210 000 iteraciones. El registro público crea un operario y muestra una vez su código de recuperación. Cópialo en privado. Para probar el restablecimiento usa una cuenta que registres, cierra sesión y pulsa Olvidé mi contraseña. El código cambia al usarlo y se invalidan las sesiones anteriores. No se envían correos. Las cuentas precargadas no entregan código. Los tokens caducan a las ocho horas o al reiniciar cuentas.

## Diseño y datos

- Kotlin, Compose Material 3, Navigation y StateFlow. MainActivity crea ChlorineViewModel. La vista envía eventos, el ViewModel valida y ChlorineRepository coordina Retrofit y Room. Consulta app/src/main/java/cl/duoc/mascotas. Se conservó el paquete fuente del proyecto previo. La instalación release es cl.duoc.chloro.eft y debug añade .debug para permitir ambas firmas. Cada instalación mantiene su propia base.
- El servidor conserva los cuatro umbrales aplicados en cada control. El ejemplo inicial es 0,1 / 0,3 / 0,8 / 1,2 mg/L. El tramo normal incluye ambos extremos. Los valores estrictamente fuera de los extremos críticos generan alerta crítica. Los demás generan advertencia. Las ediciones recalculan con los rangos actuales. La fecha usa hora civil de Chile continental.
- La app actualiza al entrar, al pulsar actualizar y al guardar. Room conserva la última réplica y las acciones. Los identificadores remotos se representan con signo negativo para distinguirlos de los registros locales anteriores. DataStore conserva los umbrales. El cliente reutiliza un identificador de solicitud ante reintentos de creación. Sin red hay consulta local de los datos ficticios, incluso desde el acceso. El modo local oculta fotos e impide escrituras. No hay cola de envíos en segundo plano.
- Las fotos permanecen en almacenamiento privado del dispositivo, sin permisos generales de archivos. La cámara delegada recibe una URI de FileProvider. El selector de imágenes importa una copia. Las notificaciones son locales al guardar una lectura fuera de rango. La denegación de permisos conserva la alerta en pantalla.
- Las bases independientes son accounts/data/accounts.mv.db y monitor/data/monitor.mv.db. Spring Boot con JPA y H2 en archivo. El monitor verifica el token con cuentas para cada operación protegida. Solo se escucha en la interfaz local. Android permite HTTP únicamente para 10.0.2.2, equivalente al PC desde el emulador. Para un teléfono físico se requieren servicios HTTPS accesibles y cambiar las URL de Services en Remote.kt.

## Endpoints

Los servicios usan JSON y el prefijo /api. La app envía Authorization con el token Bearer devuelto por cuentas.

|Servicio|Métodos y rutas|
|---|---|
|Cuentas · 8081|POST /register, /login y /recover. GET y PUT /me. DELETE /session.|
|Monitoreo · 8080|GET /points. GET y PUT /ranges. GET y POST /measurements. GET, PUT y DELETE /measurements/{id}. GET y POST /actions. GET /measurements admite el parámetro farm.|
|[Open-Meteo](https://open-meteo.com/)|[GET forecast para Melipilla](https://api.open-meteo.com/v1/forecast?latitude=-33.69&longitude=-71.22&current=temperature_2m,relative_humidity_2m). Temperatura en °C y humedad relativa. Reintento independiente en el panel.|

## Firma, pruebas y trazabilidad

El APK entregado está en entrega/Chloro-EFT.apk. La configuración está en app/build.gradle.kts. La clave académica se guarda en **../Chloro-EFT.jks** respecto de esta raíz y su configuración privada en **signing.properties**. Ambos están fuera del control de versiones y del ZIP de entrega. Conserva ambos archivos de forma privada. No publiques claves ni contraseñas.

Para firmar otra copia con una clave propia usa `keytool -genkeypair -keystore ../Chloro-EFT.jks -storetype JKS -alias chloro -keyalg RSA -keysize 3072 -validity 10000` en una ubicación donde no exista ese archivo. Usa la misma contraseña de almacén y alias. En signing.properties escribe una línea con `storeFile=../Chloro-EFT.jks` y otra con `password=` seguida de tu clave. Sin ese archivo Run sigue funcionando y assembleRelease produce un APK sin firmar. Para actualizar una instalación previa se necesita su misma firma.

- `.\gradlew.bat assembleDebug assembleRelease coverage` compila y genera app/build/reports/jacoco/coverage/html/index.html.
- `apksigner verify --verbose --print-certs entrega/Chloro-EFT.apk` desde Build Tools 35.0.0 comprueba la firma.
- `mvn -f accounts/pom.xml test` y `mvn -f monitor/pom.xml test` ejecutan pruebas con H2 en memoria.
- check.ps1 requiere PowerShell 7, los dos servidores arrancados y CHLORO_DEMO en el entorno de esa consola. Crea un usuario aleatorio y un control temporal que luego elimina. Ejecutar sobre una base de ensayo.

Se continuó [el proyecto inicial](https://github.com/gvbreu25/mascota-app-dsy1105/tree/c03de81) conservando su historial. La adaptación para el EFT, integración, pruebas y documentación contaron con asistencia de Codex. Los documentos CORRESPONDENCIA.md y VALIDACION.md pertenecen a las etapas anteriores. El trabajo es individual y Trello se omitió según lo comunicado por el estudiante.


