AppTicketEscuela - Gestión de Mantenimiento Escolar

Aplicación móvil nativa desarrollada en Kotlin y Jetpack Compose para optimizar el reporte, seguimiento y resolución de fallas de infraestructura y equipamiento en el Colegio Escritora Marcela Paz E-764 (San Bernardo, Región Metropolitana).

Enlaces del Proyecto:
-Tablero de Gestión Ágil (Trello): https://trello.com/invite/b/6adfb91101c6990b1f441e0d/ATTI5e1b0b431acc70094823560ddf5bbe468108D09F/desarrollo-de-aplicaciones-moviles

-API Backend en Producción (Render): https://mpaz-tickets-api.onrender.com/

-Endpoint de Tickets (JSON): https://mpaz-tickets-api.onrender.com/api/tickets

Características Principales

Control de Acceso por Roles:
-Docente / Funcionario: Puede reportar nuevas fallas, adjuntar fotografías y sincronizar tickets con la nube.
-Administrador: Cuenta con privilegios completos para marcar tickets como Resueltos, reabrir incidencias y eliminar registros tanto en la aplicación como en el servidor remoto.

Persistencia Local Offline-First (Room): Todos los tickets se almacenan localmente en SQLite mediante Room, garantizando que el personal pueda registrar incidencias incluso en sectores del establecimiento sin cobertura Wi-Fi.

Captura de Evidencia Fotográfica y Optimización:
-Uso seguro de la cámara del dispositivo mediante FileProvider y gestión dinámica de permisos.
-Corrección automática de orientación vertical mediante lectura de metadatos EXIF (ExifInterface + Matrix).
-Redimensionamiento inteligente (500px) y codificación en Base64 para almacenar y transferir las fotografías directamente en la base de datos de la nube.

Sincronización Bidireccional en la Nube: Respaldo hacia el servidor Spring Boot en Render (Enviar a la Nube / Respaldado ✓) y descarga masiva hacia cualquier dispositivo móvil.
Integración con API Externa (Feriados de Chile): Consulta en tiempo real a la API pública Nager.Date para visualizar el próximo día sin clases y facilitar la planificación de trabajos de mantenimiento preventivo.

Arquitectura y Tecnologías

| Capa | Tecnología / Librería | Propósito |
| :--- | :--- | :--- |
| **Lenguaje Móvil** | Kotlin | Desarrollo nativo Android |
| **Interfaz de Usuario** | Jetpack Compose + Material 3 | UI declarativa, responsiva y moderna |
| **Base de Datos Local** | Room (SQLite) | Almacenamiento local y soporte offline |
| **Consumo de APIs** | Retrofit 2 + Gson | Comunicación REST con Render y API de Feriados |
| **Manejo de Imágenes** | Coil + ExifInterface + Base64 | Renderizado eficiente y rotación automática |
| **Backend REST** | Java + Spring Boot + JPA | Servidor API alojado en Render |
| **Pruebas y Build** | JUnit 4 + APK Firmado (`.jks`) | Pruebas unitarias y empaquetado de producción |


Estructura del Proyecto Android
```text
app/src/main/java/com/example/appticketescuela/
├── data/
│   ├── AppDatabase.kt       # Configuración de la base de datos Room
│   ├── Ticket.kt            # Entidad local de tickets
│   └── TicketDao.kt         # Consultas SQL (Insertar, Actualizar, Eliminar, Listar)
├── network/
│   ├── ApiModels.kt         # DTOs para el backend Spring Boot y API Feriados
│   └── RetrofitClient.kt    # Configuración de clientes HTTP Retrofit
├── ui/
│   ├── LoginScreen.kt       # Pantalla de autenticación por roles (Docente / Admin)
│   └── TicketScreen.kt      # Panel principal, KPIs, filtros, cámara y sincronización
└── MainActivity.kt          # Punto de entrada y navegación de la aplicación
```
Instalación y Ejecución

1Clonar este repositorio:
git clone https://github.com/JaviGod007/Desarrollo-app-moviles.git

2Abrir el proyecto en Android Studio (Koala / Ladybug o superior).
3Esperar a que Gradle sincronice las dependencias.
4Ejecutar en un emulador o dispositivo físico Android (API 24+), o instalar directamente el archivo firmado app-release.apk.

Equipo de Desarrollo:

Cristóbal — Desarrollo Frontend Compose, Integración de Cámara/EXIF, Sincronización Base64 y Despliegue Render.
Javier  — Arquitectura Backend Spring Boot, Pruebas Unitarias, Control de Versiones y Documentación.


Pruebas Unitarias:
<img width="1917" height="380" alt="image" src="https://github.com/user-attachments/assets/25fd35d0-824c-4eaa-b0b8-70f9f73077c1" />

APK Firmado Y Su llave_escuela.jks:
<img width="433" height="247" alt="image" src="https://github.com/user-attachments/assets/f97d6fd2-5435-4ab9-8fb0-b9141f75f3ee" />

