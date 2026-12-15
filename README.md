# Master Martini – Aplicación Móvil

## 1. Descripción del proyecto

**Martini App** es una aplicación móvil Android desarrollada para el socio formador **Master Martini Chile SPA**, orientada a emprendedores y profesionales del área gastronómica.

La aplicación permite consultar recetas, explorar contenidos y cursos de aprendizaje (pastelería, chocolatería, heladería, panadería y bollería), guardar favoritos y registrar el progreso de las lecciones. Las recetas propias se administran en un microservicio Spring Boot con MySQL, y la sección *Recetas del mundo* consume una API externa.

Proyecto de la asignatura **Desarrollo de Aplicaciones Móviles (DSY1105)** – Evaluación Final Transversal.

## 2. Integrantes

| Integrante | GitHub | Responsabilidad principal |
|---|---|---|
| José Miguel Antinao Olave | `Josifer1` | Backend: microservicio de recetas (Spring Boot), MySQL en Docker, endpoints REST, recuperación de contraseña y firma del APK. |
| Juan Pablo Arévalo | `thezuazaeye` | Aplicación Android: pantallas Compose, MVVM, Room, DataStore, navegación, consumo de API, roles de usuario, recursos nativos, pruebas unitarias y cobertura. |

### Commits por persona

Commits en la rama `master`, sin contar los merges de Pull Requests (14 de diciembre de 2026, antes de los commits finales del APK y de este README):

| Integrante | Cuentas de Git | Commits |
|---|---|---|
| Juan Pablo Arévalo | `JP Arevalo`, `The Zuaza Eye`, `jparevalozuaza` | 73 |
| José Miguel Antinao Olave | `Jose Miguel` | 23 |

Para ver el conteo actualizado:

```bash
git shortlog -sn --no-merges master
```

El trabajo se integró con ramas por funcionalidad y Pull Requests revisados antes del merge (por ejemplo, PR #27 recuperación de contraseña, PR #28 roles de usuario y PR #29 mejoras de recuperación).

## 3. Tecnologías utilizadas

### Aplicación Android

- Kotlin y Jetpack Compose (Material 3), con diseño adaptable a pantallas compactas, medianas y expandidas.
- Arquitectura **MVVM**: ViewModel, `StateFlow` y estados de interfaz.
- Navigation Compose.
- **Room** (base de datos local): usuarios, favoritos y progreso de lecciones.
- **DataStore**: sesión activa y preferencias de accesibilidad.
- **Retrofit** y Gson: microservicio propio y API externa.
- Coroutines y Flow.

### Backend

- Java 21, Spring Boot, Maven.
- Spring Data JPA e Hibernate.

### Base de datos

- MySQL 8.4 ejecutado en Docker (Docker Compose).

### Pruebas y control de versiones

- Kotest, MockK y kotlinx-coroutines-test (pruebas unitarias).
- JaCoCo (cobertura) y Compose UI Test (prueba instrumentada de pantalla).
- Git y GitHub (ramas y Pull Requests).

## 4. Funcionalidades principales

- **Cuentas de usuario:** registro, inicio de sesión, **recuperación de contraseña** y **edición de perfil** (datos, foto y preferencias de accesibilidad).
- **4 roles con privilegios diferenciados** (ver sección 5).
- **CRUD de recetas** contra el microservicio propio: listar, buscar, filtrar por categoría, ver detalle, crear, editar y eliminar.
- **Recetas del mundo:** consulta, búsqueda y operaciones de escritura sobre la API externa DummyJSON.
- **Aprender y cursos:** contenidos por categoría, cursos y lecciones.
- **Favoritos y progreso por cuenta:** cada usuario ve solo sus favoritos y sus lecciones completadas.
- **Recursos nativos:** **cámara** del dispositivo y **galería de imágenes** para la foto de perfil.
- **Accesibilidad:** texto grande, subtítulos y movimiento reducido.

## 5. Roles de usuario

Los roles se implementan con la clase sellada `Rol` (`app/src/main/java/cl/duoc/mastermartini/model/Rol.kt`). Cada rol **hereda** de `Rol` y **sobrescribe** sus permisos y su descripción (**polimorfismo**). Las pantallas solo consultan al rol qué puede hacer, por ejemplo `if (rol.puedeEliminarRecetas)`.

| Acción | Administrador | Chef instructor | Emprendedor | Invitado |
|---|:---:|:---:|:---:|:---:|
| Ver recetas, cursos, contenidos y Recetas del mundo | ✅ | ✅ | ✅ | ✅ |
| Crear y editar recetas | ✅ | ✅ | ❌ | ❌ |
| Eliminar recetas | ✅ | ❌ | ❌ | ❌ |
| Favoritos y progreso de lecciones | ✅ | ✅ | ✅ | ❌ |
| Perfil, foto y accesibilidad | ✅ | ✅ | ✅ | ❌ |

### Cuentas de prueba

Se crean automáticamente la primera vez que se abre la aplicación:

| Correo | Contraseña | Rol |
|---|---|---|
| `demo@martini.cl` | `martini123` | Administrador |
| `chef@martini.cl` | `martini123` | Chef instructor |
| `emprendedor@martini.cl` | `martini123` | Emprendedor |
| Botón **Explorar como invitado** en el Login | — | Invitado |

Toda cuenta creada desde **Crear cuenta** nace con el rol Emprendedor. Las contraseñas se guardan en Room solo como hash SHA-256.

## 6. Arquitectura del proyecto

```
App Android (Kotlin + Jetpack Compose, MVVM)
 ├─ Room ........ usuarios, roles, favoritos y progreso (local)
 ├─ DataStore ... sesión y accesibilidad (local)
 ├─ Retrofit ──► Microservicio Spring Boot ──► Spring Data JPA ──► MySQL (Docker)
 └─ Retrofit ──► API externa DummyJSON
```

Estructura principal de la aplicación (`app/src/main/java/cl/duoc/mastermartini/`):

| Paquete | Contenido |
|---|---|
| `ui/screens`, `ui/components`, `ui/theme` | Pantallas y componentes Compose |
| `viewmodel` | ViewModels (estado y lógica de presentación) |
| `data/repository` | Repositorios: Room, DataStore, microservicio y API externa |
| `data/entity`, `data/dao`, `data/database` | Entidades, DAO y base de datos Room (versión 6, con migraciones) |
| `data/remote`, `data/model` | Servicios Retrofit y DTO |
| `model` | Modelos de dominio, incluida la clase sellada `Rol` |
| `navigation` | Rutas de navegación |

Backend: `backend/microservicio-recetas` (Spring Boot) y `backend/docker-compose.yml` (MySQL).

## 7. Microservicio propio: Recetas

- Puerto del backend: `8080`.
- MySQL: puerto `3306` en el contenedor, `3307` en el equipo anfitrión.
- Base de datos: `master_martini_recetas`.

### Endpoints

URL base: `http://localhost:8080`

| Método | Endpoint | Descripción | Respuesta |
|---|---|---|---|
| GET | `/api/recetas` | Listar todas las recetas | 200 |
| GET | `/api/recetas/{id}` | Obtener una receta por ID | 200 / 404 |
| POST | `/api/recetas` | Crear una receta | 201 |
| PUT | `/api/recetas/{id}` | Actualizar una receta | 200 / 404 |
| DELETE | `/api/recetas/{id}` | Eliminar una receta | 204 / 404 |

## 8. API externa

**DummyJSON** – URL base: `https://dummyjson.com/`

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/recipes` | Listar recetas del mundo |
| GET | `/recipes/search?q=` | Buscar recetas |
| POST | `/recipes/add` | Crear receta |
| PUT | `/recipes/{id}` | Editar receta |
| DELETE | `/recipes/{id}` | Eliminar receta |

DummyJSON simula las operaciones de escritura (responde como si guardara, pero no persiste los cambios). Por eso, la app conserva esos cambios en su propia lista.

## 9. Requisitos

- Android Studio (incluye el JDK que usa Gradle).
- JDK 21 para el backend (sirve el JDK de Android Studio: `Android Studio/jbr`).
- Docker Desktop.
- Git.
- Emulador Android o dispositivo con Android 7.0 (API 24) o superior.

## 10. Instrucciones de ejecución

### 10.1. Obtener el código

```bash
git clone https://github.com/jparevalozuaza/AppMasterMartini_Grupo13.git
cd AppMasterMartini_Grupo13
```

### 10.2. Base de datos (MySQL en Docker)

1. Crear el archivo de variables a partir de la plantilla y definir contraseñas propias:

```bash
cd backend
cp .env.example .env
```

El archivo `.env` contiene `MYSQL_ROOT_PASSWORD` y `MYSQL_PASSWORD`. Está en `.gitignore` y **no se sube al repositorio**.

2. Iniciar el contenedor:

```bash
docker compose up -d
```

### 10.3. Backend

Spring Boot lee la contraseña de la base de datos desde la variable de entorno `MYSQL_PASSWORD`, con el mismo valor del archivo `.env`.

Git Bash, Linux o macOS:

```bash
cd backend/microservicio-recetas
export MYSQL_PASSWORD=la_misma_clave_del_.env
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
cd backend\microservicio-recetas
$env:MYSQL_PASSWORD="la_misma_clave_del_.env"
.\mvnw.cmd spring-boot:run
```

Comprobación: `http://localhost:8080/api/recetas` debe responder una lista JSON.

### 10.4. Aplicación Android

1. Abrir el proyecto en Android Studio y esperar la sincronización de Gradle.
2. Iniciar un emulador.
3. Conectar el emulador con el backend del equipo anfitrión (repetir cada vez que se reinicie el emulador):

```bash
adb reverse tcp:8080 tcp:8080
```

4. Ejecutar la configuración **app** con ▶ Run.

Sin backend, la app funciona igual en cuentas, roles, aprender, favoritos y Recetas del mundo. Solo la sección Recetas necesita el microservicio.

## 11. Pruebas y cobertura

**119 pruebas unitarias** (Kotest + MockK) sobre la lógica de la aplicación: ViewModels, repositorios, roles, validaciones y utilidades. Además, `RecetasScreenTest` (en `app/src/androidTest`) es una **prueba instrumentada de pantalla** que verifica, entre otras cosas, que el administrador ve el botón de crear receta y el emprendedor no.

Ejecutar las pruebas y generar el informe de cobertura:

```bash
./gradlew createDebugUnitTestCoverageReport
```

Informe: `app/build/reports/coverage/test/debug/index.html`

### Cobertura de la lógica (JaCoCo)

| Paquete | Instrucciones | Líneas |
|---|---|---|
| `data.repository` | 93% | 99% |
| `viewmodel` | 79% | 83% |
| `model` | 89% | 98% |
| `utils` | 95% | 97% |
| **Lógica (ViewModels + repositorios)** | **83%** | **≈90%** |

El total general del informe es menor porque también incluye código que las pruebas unitarias no pueden ejecutar:

- **Interfaz** (`ui.screens`, `ui.components`, `ui.theme`, `MainActivity`): son composables que necesitan un dispositivo para dibujarse. Se prueban con pruebas instrumentadas en el emulador (`RecetasScreenTest`) y manualmente.
- **Código generado por Room** (`data.dao`, `data.database`): lo genera Room automáticamente. La lógica que lo usa está cubierta en los repositorios, con DAO simulados.
- **Funciones de cámara y galería** de `PerfilViewModel`: dependen del hardware del dispositivo.

## 12. APK firmado

El APK de lanzamiento (release), firmado con un keystore Java (`.jks`), está en `apk/MartiniApp-v1.0.apk` y también se entrega por la plataforma AVA.

El keystore y sus contraseñas no se publican en el repositorio.

Para generar un APK firmado desde el código:

1. En Android Studio: **Build → Generate Signed App Bundle or APK → APK**.
2. Seleccionar el keystore (`.jks`), su alias y sus contraseñas.
3. Elegir la variante **release**. El APK queda en `app/release/`.

## 13. Seguridad del repositorio

- `.env` (contraseñas de MySQL) y `local.properties` están en `.gitignore`. Se publica solo la plantilla `.env.example`.
- Las contraseñas de usuario se almacenan como hash SHA-256, nunca en texto plano.
- Los roles controlan las acciones disponibles en la interfaz. El microservicio no tiene autenticación: es la principal mejora pendiente (por ejemplo, con tokens JWT).

## 14. Consideraciones finales

Martini App integra una aplicación Android con arquitectura MVVM, persistencia local (Room y DataStore), un microservicio Spring Boot con MySQL, el consumo de una API externa, 4 roles de usuario, recursos nativos (cámara y galería), pruebas unitarias con más de 80% de cobertura en la lógica y un APK firmado para su distribución, entregado por AVA.
