# Auditoría de partida · EFT DSY1105
GitHub main c03de81 y copia local MascotaApp limpia coinciden con el respaldo. La pantalla adicional incorpora la ruta nombre con texto provisional. Se conserva la base, con el kit EA3 como punto de partida del servidor. El test Java del kit tiene JSON sin escapar. Defensa individual de 15 minutos, 80% del EFT. Encargo 20%.

|Indicador de encargo|Estado inicial|Evidencia y prueba propuesta|
|---|---|---|
|IE1.3.1 POO 10%|Parcial|MonitoringApi y ViewModel. Probar excepciones y sustitución de API.|
|IE2.3.1 Modularidad y persistencia 10%|Implementado|ChlorineData y chlorinePreferences. Reabrir y comprobar conservación.|
|IE2.3.2 Control de versiones 10%|Parcial|git log. Trabajo individual, Trello omitido por indicación docente comunicada por Gabriel.|
|IE2.4.1 Dos recursos nativos 15%|No verificado|PhotoStorage, TakePicture y PickVisualMedia. Capturar, cancelar e importar.|
|IE3.1.1 Pantallas, formularios y flujos 15%|Parcial|ChlorineScreens. Faltan cuatro roles, cuentas y edición remota.|
|IE3.1.2 Microservicios, BD y endpoints 20%|Faltante|SimulatedMonitoringApi en memoria. Verificar CRUD HTTP y permisos.|
|IE3.1.3 API externa 5%|Faltante|Sin Retrofit. Comprobar datos y fallo de red.|
|IE3.2.1 Pruebas lógicas 10%|Faltante|Solo Pet*. Medir líneas de lógica Chloro con JaCoCo.|
|IE3.3.1 APK firmado 5%|Faltante|Sin signingConfig de release. Validar con apksigner.|
