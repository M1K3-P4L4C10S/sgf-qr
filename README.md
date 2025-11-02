# SGF-QR (Android)

App de gestión de lotes farmacéuticos con QR, Firebase, CameraX y Jetpack Compose.

## Requisitos
- Android Studio (JDK 17)
- Firebase project (Firestore + Auth)

## Configuración
1. Coloca \pp/google-services.json\ (si no está versionado).
2. Sync Gradle y ejecuta.

## Módulos clave
- ui/scan — Lector QR (ML Kit)
- data/firebase — Repositorios Firestore
- ui/operator — Movimientos de inventario
- ui/admin — Usuarios y roles
