# Eventia

Aplicación móvil Android para descubrir, explorar e inscribirse a eventos culturales y sociales. Desarrollada en Kotlin con Jetpack Compose como proyecto final de la materia Programación de Aplicaciones Móviles.

---

## Objetivo

Eventia permite al usuario explorar un catálogo de eventos, consultar sus detalles, ubicarlos en un mapa interactivo, guardar favoritos de forma persistente, inscribirse a eventos y obtener indicaciones para llegar al lugar. La aplicación funciona tanto con conexión a internet como sin ella, mostrando los datos almacenados en caché local cuando no hay red disponible.

---

## Funcionalidades implementadas

### Catálogo y búsqueda
- Listado de eventos con imagen, título, fecha y lugar.
- Búsqueda de eventos por texto con debounce (evita búsquedas innecesarias al escribir).
- Filtro por categoría mediante chips seleccionables.
- Banner de estado cuando la aplicación muestra datos en caché por falta de conexión.
- Sincronización automática al recuperar la conexión a internet.

### Detalle del evento
- Vista completa con imagen, descripción, fecha y hora, lugar, categoría y cupos disponibles.
- Botón para inscribirse o cancelar inscripción (requiere sesión iniciada).
- Manejo de evento completo (sin cupos) con mensaje informativo.
- Botón "Cómo llegar" para abrir la aplicación de mapas externa.
- Botón para agregar o quitar de favoritos.
- Enlace al detalle del lugar donde se realiza el evento.

### Lugares
- Pestaña "Lugares" con listado de todos los espacios disponibles.
- Búsqueda de lugares por nombre (campo "Buscar lugares…").
- Pantalla de detalle del lugar con nombre, dirección, descripción, horario y eventos asociados.
- Botón "Cómo llegar" en el detalle del lugar.

### Mapa de eventos (RF-07 y RF-08)
- Mapa de Google Maps Compose con marcadores para cada evento con coordenadas válidas.
- Los eventos sin coordenadas o con coordenadas inválidas se omiten silenciosamente.
- Filtro por categoría directamente en la pantalla del mapa.
- Al tocar un marcador se muestra un panel inferior (ModalBottomSheet) con nombre, fecha, lugar, categoría y botón "Ver detalles".
- El botón "Ver detalles" navega a la pantalla de detalle del evento correspondiente.

### Indicaciones externas (RF-09)
- Botón "Cómo llegar" en `EventDetailScreen` y `VenueDetailScreen`.
- Si el lugar tiene coordenadas válidas, abre la aplicación de mapas con `geo:lat,lng?q=lat,lng(nombre)`.
- Si no hay coordenadas pero sí dirección, busca por texto con `geo:0,0?q=dirección`.
- Si no hay ningún dato disponible, muestra un mensaje informativo.
- Compatible con Google Maps y cualquier otra aplicación de mapas instalada.

### Eventos cercanos (RF-10)
- Pestaña "Cercanos" en la pantalla de exploración.
- Solicita permiso de ubicación en tiempo de ejecución (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`).
- Obtiene la ubicación actual del dispositivo mediante `FusedLocationProviderClient`.
- Calcula la distancia a cada evento usando la fórmula de Haversine (radio terrestre: 6 371 000 m).
- Muestra los eventos ordenados de menor a mayor distancia, con la distancia formateada (metros o kilómetros).

### Favoritos y funcionamiento offline (RF-04 y RF-05)
- Agregar y quitar favoritos desde el catálogo y desde el detalle del evento.
- Los favoritos se persisten localmente con Room y están disponibles sin conexión.
- Pantalla dedicada "Favoritos" accesible desde la barra de navegación inferior.
- Al quitar un favorito se ofrece la opción de deshacer la acción (Snackbar con acción "Deshacer").
- El catálogo de eventos se almacena en caché local (Room) para su uso sin conexión.

### Autenticación (RF-11)
- Pantalla de registro con nombre, correo electrónico y contraseña.
- Pantalla de inicio de sesión con correo electrónico y contraseña.
- Validaciones del lado del cliente:
  - El correo debe tener formato válido.
  - La contraseña debe tener al menos 8 caracteres.
- El token JWT se guarda con DataStore Preferences y se restaura automáticamente al reabrir la aplicación.
- Cierre de sesión desde la pantalla de perfil.
- Cuando el token expira, la aplicación redirige automáticamente al inicio de sesión (interceptor HTTP 401).

### Inscripciones (RF-12)
- Inscribirse a un evento desde su pantalla de detalle (requiere sesión).
- Cancelar inscripción desde la misma pantalla.
- Pantalla "Mis inscripciones" accesible desde el perfil con la lista de eventos del usuario.
- Manejo de evento sin cupos disponibles (HTTP 409) con mensaje de error claro.

---

## Tecnologías y bibliotecas

| Tecnología / Biblioteca | Versión | Uso |
|------------------------|---------|-----|
| Kotlin | 2.2.10 | Lenguaje principal |
| Android Gradle Plugin | 9.3.3 | Build system |
| Gradle | 9.5.0 | Gestión de dependencias |
| Compile SDK / Target SDK | 37 | Plataforma objetivo |
| Min SDK | 33 | Android 13 mínimo |
| Java | 17 | Compatibilidad de compilación |
| Jetpack Compose BOM | 2026.02.01 | UI declarativa |
| Material 3 | (vía BOM) | Componentes de diseño |
| Navigation Compose | 2.9.8 | Navegación entre pantallas |
| Hilt | 2.60.1 | Inyección de dependencias |
| Hilt Navigation Compose | 1.3.0 | ViewModels en Compose con Hilt |
| KSP | 2.3.4 | Procesador de anotaciones (Hilt, Room) |
| Retrofit | 3.0.0 | Cliente HTTP para la API REST |
| Gson Converter | 3.0.0 | Serialización/deserialización JSON |
| Coil 3 | 3.3.0 | Carga de imágenes asíncrona |
| Maps Compose | 4.4.1 | Google Maps en Jetpack Compose |
| Play Services Location | 21.4.0 | Ubicación con FusedLocationProvider |
| Room 3 | 3.0.3 | Base de datos local (favoritos y caché) |
| DataStore Preferences | 1.1.1 | Almacenamiento del token JWT |
| JUnit 4 | 4.13.2 | Pruebas unitarias |

---

## Arquitectura

El proyecto sigue el patrón **MVVM (Model-View-ViewModel)** combinado con el **Repository Pattern** e **inyección de dependencias con Hilt**.

```
┌─────────────────────────────────────────┐
│               UI (View)                 │
│   Pantallas Compose + ViewModels        │
│   Observan StateFlow → recomponen UI    │
└──────────────────┬──────────────────────┘
                   │ llama a
┌──────────────────▼──────────────────────┐
│            ViewModel (MVVM)             │
│   Lógica de presentación                │
│   Expone UiState con StateFlow          │
│   Gestiona coroutines con viewModelScope│
└──────────────────┬──────────────────────┘
                   │ usa interfaces de
┌──────────────────▼──────────────────────┐
│         Repository (domain)             │
│   Interfaz que abstrae fuentes de datos │
│   La implementación decide: red o caché │
└──────────┬────────────────┬─────────────┘
           │                │
┌──────────▼──────┐  ┌──────▼──────────────┐
│  Retrofit/API   │  │  Room (local DB)     │
│  (remoto)       │  │  DataStore           │
└─────────────────┘  └─────────────────────┘
```

**Hilt** gestiona el ciclo de vida de todas las dependencias: `NetworkModule` provee Retrofit y el servicio API, `DatabaseModule` provee la base de datos Room y sus DAOs, y `RepositoryModule` vincula las interfaces de repositorio con sus implementaciones concretas.

---

## Estructura de carpetas

```
app/src/main/java/com/example/eventia/
│
├── data/
│   ├── auth/              # SessionManager (gestión de sesión)
│   ├── local/
│   │   ├── dao/           # CatalogCacheDao, FavoriteEventDao
│   │   ├── entity/        # CachedEventEntity, FavoriteEventEntity, CachedCategoryEntity
│   │   ├── mapper/        # LocalMappers (entidad ↔ modelo de dominio)
│   │   ├── EventiaDatabase.kt
│   │   └── TokenDataStore.kt
│   ├── location/          # LocationProvider (interfaz) + FusedLocationProvider
│   ├── network/           # ConnectivityObserver
│   ├── remote/
│   │   ├── dto/           # AuthDtos, EventDto, VenueDto, CategoryDto
│   │   ├── mapper/        # EventiaMappers (DTO → modelo de dominio)
│   │   ├── ApiErrorParser.kt
│   │   ├── AuthInterceptor.kt
│   │   └── EventiaApiService.kt
│   └── repository/        # AuthRepositoryImpl, EventRepositoryImpl, VenueRepositoryImpl
│
├── di/                    # NetworkModule, DatabaseModule, RepositoryModule
│
├── domain/
│   ├── location/          # NearbyEventsCalculator, UserLocation, NearbyEvent
│   ├── model/             # Event, Venue, Category, User, EventVenue
│   ├── repository/        # EventRepository, VenueRepository, AuthRepository (interfaces)
│   └── validation/        # AuthValidator
│
├── ui/
│   ├── components/        # CommonComponents, EventCard, VenueCard, DirectionsHelper
│   ├── navigation/        # EventiaNavHost, EventiaRoute, SessionViewModel
│   ├── screens/
│   │   ├── attendances/   # MyAttendancesScreen, MyAttendancesViewModel
│   │   ├── auth/          # LoginScreen, RegisterScreen, AuthViewModel
│   │   ├── catalog/       # EventCatalogViewModel
│   │   ├── detail/        # EventDetailScreen, VenueDetailScreen + ViewModels
│   │   ├── explore/       # ExploreScreen (tabs: Eventos / Lugares / Cercanos)
│   │   ├── favorites/     # FavoritesScreen, FavoritesViewModel
│   │   ├── map/           # MapScreen, MapViewModel
│   │   ├── nearby/        # NearbyEventsTab, NearbyEventsViewModel
│   │   ├── profile/       # ProfileScreen, ProfileViewModel
│   │   └── venues/        # VenueListViewModel
│   └── theme/             # Color, Theme, Type (Material 3)
│
├── EventiaApplication.kt  # @HiltAndroidApp
└── MainActivity.kt
```

---

## Requisitos para abrir el proyecto

- **Android Studio** Meerkat (2024.3) o superior.
- **JDK 17** configurado en Android Studio.
- Conexión a internet para descargar dependencias de Gradle la primera vez.
- Dispositivo o emulador con **Android 13 (API 33)** o superior.
- **Google Play Services** instalado (necesario para Google Maps y ubicación).
- Una clave de API de Google Maps con el SDK **Maps SDK for Android** habilitado.

---

## Configuración del backend

La aplicación consume la API REST pública de Eventia:

```
URL base: https://eventia.jmacboy.dev/api/
```

No se requiere ninguna configuración adicional para acceder al backend. La URL está definida directamente en `NetworkModule.kt` y la aplicación se conecta automáticamente.

### Endpoints principales utilizados

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `POST` | `auth/register` | Registro de usuario |
| `POST` | `auth/login` | Inicio de sesión |
| `GET` | `me` | Datos del usuario autenticado |
| `GET` | `events` | Listado de eventos (con filtros opcionales) |
| `GET` | `events/{id}` | Detalle de un evento |
| `POST` | `events/{id}/attendance` | Inscribirse a un evento |
| `DELETE` | `events/{id}/attendance` | Cancelar inscripción |
| `GET` | `me/attendances` | Eventos en los que está inscrito el usuario |
| `GET` | `categories` | Listado de categorías |
| `GET` | `venues` | Listado de lugares |
| `GET` | `venues/{id}` | Detalle de un lugar |
| `GET` | `venues/{id}/events` | Eventos de un lugar |

---

## Configuración de Google Maps y API Key

La clave de API de Google Maps se configura mediante el archivo `local.properties`, que **no se sube al repositorio** (está en `.gitignore`).

### Pasos para configurar la clave

1. Obtener una API Key en [Google Cloud Console](https://console.cloud.google.com/).
2. Habilitar **Maps SDK for Android** para la clave.
3. Abrir o crear el archivo `local.properties` en la raíz del proyecto.
4. Agregar la siguiente línea:

```properties
MAPS_API_KEY=TU_CLAVE_DE_API_AQUI
```

5. Sincronizar el proyecto con Gradle (`File → Sync Project with Gradle Files`).

La clave se inyecta automáticamente en el `AndroidManifest.xml` a través de `manifestPlaceholders`:

```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="${MAPS_API_KEY}" />
```

> **Importante:** Nunca incluyas la clave de API directamente en el código fuente ni en archivos versionados.

---

## Compilar y ejecutar

### Desde Android Studio

1. Abrir la carpeta `EVENTIA-FINAL` en Android Studio.
2. Configurar `local.properties` con la API Key de Google Maps (ver sección anterior).
3. Sincronizar Gradle.
4. Seleccionar un dispositivo o emulador (API 33+).
5. Ejecutar con el botón **Run** (▶) o `Shift + F10`.

### Desde la terminal (Windows)

```bat
# Compilar el APK de debug
gradlew.bat assembleDebug

# Ejecutar las pruebas unitarias
gradlew.bat :app:testDebugUnitTest
```

El APK generado se encuentra en:
```
app\build\outputs\apk\debug\app-debug.apk
```

---

## Pruebas unitarias

El proyecto incluye **50 pruebas unitarias** que cubren la lógica de negocio principal. Todas son pruebas JVM puras (sin Robolectric ni Mockito), lo que permite ejecutarlas rápidamente sin un emulador.

| Archivo de prueba | Cobertura |
|-------------------|-----------|
| `AuthValidatorTest` | Validación de nombre, correo y contraseña (12 casos) |
| `ApiErrorParserTest` | Parseo de errores HTTP de la API (7 casos) |
| `DirectionsHelperTest` | Construcción de URIs geo: para indicaciones (7 casos) |
| `NearbyEventsCalculatorTest` | Fórmula Haversine y formato de distancia (6 casos) |
| `AttendanceTest` | Lógica de inscripción y cancelación (4 casos) |
| `EventRepositoryCacheTest` | Estrategia de caché y fallback offline (3 casos) |
| `LocalMappersTest` | Conversión entre entidades Room y modelos de dominio (3 casos) |
| `VenueListFilterTest` | Filtrado de lugares por nombre (3 casos) |
| `MapViewModelTest` | Validación de coordenadas en el mapa (2 casos) |
| `EventiaMappersTest` | Conversión de DTOs de red a modelos de dominio (2 casos) |
| `ExampleUnitTest` | Prueba de sanidad del entorno (1 caso) |

Para ejecutar las pruebas:

```bat
gradlew.bat :app:testDebugUnitTest
```

---

## Funcionamiento offline, caché y favoritos

### Caché del catálogo
Cuando hay conexión, los eventos y categorías se descargan desde la API y se guardan en la base de datos Room local. Si al abrir la aplicación no hay internet, los datos se cargan desde la caché local y se muestra un banner indicando que se están viendo datos guardados.

Al recuperar la conexión, el catálogo se sincroniza automáticamente con el backend.

### Favoritos
Los eventos marcados como favoritos se guardan en Room (`FavoriteEventEntity`) y están disponibles en todo momento, incluso sin conexión. Se pueden agregar y quitar favoritos tanto en línea como sin internet, y los cambios persisten entre sesiones.

Al quitar un favorito, aparece un Snackbar con la opción "Deshacer" para restaurarlo inmediatamente.

---

## Autenticación e inscripciones

La autenticación usa JWT. Al iniciar sesión o registrarse, el token recibido se guarda con DataStore Preferences y se envía automáticamente en cada solicitud protegida mediante `AuthInterceptor`.

Al volver a abrir la aplicación, el token se recupera del almacenamiento local y la sesión se restaura sin necesidad de iniciar sesión nuevamente.

Si el servidor responde con HTTP 401 (token expirado o inválido), la aplicación redirige automáticamente al inicio de sesión desde cualquier pantalla.

Las inscripciones a eventos requieren sesión activa. Si el usuario no ha iniciado sesión, se le solicita hacerlo antes de inscribirse.

---

## Permisos de ubicación

La aplicación solicita los siguientes permisos:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

`INTERNET` y `ACCESS_NETWORK_STATE` se otorgan automáticamente. Los permisos de ubicación se solicitan al usuario en tiempo de ejecución cuando accede a la pestaña "Cercanos". Si el usuario deniega el permiso, la pestaña muestra un mensaje explicativo y la opción de concederlo desde los ajustes del sistema.

---

## Limitaciones conocidas

- El mapa solo muestra eventos con latitud y longitud válidas. Los eventos sin coordenadas no se muestran como marcadores.
- La funcionalidad de inscripción y cancelación requiere conexión a internet (no hay cola offline para estas acciones).
- Los eventos cercanos requieren que el dispositivo tenga servicios de ubicación activados y que el usuario conceda el permiso en tiempo de ejecución.
- La clave de API de Google Maps debe configurarse manualmente en `local.properties` antes de compilar; sin ella el mapa no cargará.
