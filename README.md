# Trujillo Seguro

App Android de seguridad ciudadana para Trujillo, Perú. Permite reportar incidentes, avisar a la comunidad y compartir información con contactos de confianza.

## Qué incluye

- **Reportes de emergencia** por tipo de incidente, con filtros por urgencia.
- **Chat comunitario** con mensajes, imágenes, ubicación y alertas.
- **Círculos de confianza**, con contactos que se agregan por código QR.
- **Ruta segura** sobre Google Maps.

## Tecnologías

Kotlin, Firebase (Auth, Firestore y Storage), Google Maps, ML Kit y ZXing.

## Ejecutar

1. Abre la carpeta en Android Studio (SDK 34, mínimo Android 7.0).
2. Usa tu propio proyecto de Firebase: reemplaza `app/google-services.json`.
3. Pon tu clave de Google Maps en `app/src/main/AndroidManifest.xml`.
4. Ejecuta la app en un emulador o teléfono.
