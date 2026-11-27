# BodrioPopcorn

Plataforma web para descubrir películas y series, consultar calificaciones y compartir reseñas.

## Tecnologías

- Backend: Java 21 y Spring Boot 3.5.16
- Persistencia: MySQL 8, Spring Data JPA y Flyway
- Seguridad: Spring Security
- Frontend: React, Vite, React Router y Axios
- Pruebas de API: Bruno

## Estructura

- `backend/`: API Spring Boot
- `frontend/`: aplicación React
- `docs/figma/`: referencias visuales iniciales

## Requisitos para desarrollo

- JDK 21 o superior
- Node.js y npm
- MySQL 8

## Configuración y ejecución

1. Crea la base de datos `bodriopopcorn` en MySQL 8:

   ```sql
   CREATE DATABASE bodriopopcorn CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. Copia `backend/src/main/resources/application.properties.example` a `backend/src/main/resources/application.properties` y configura `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` y `JWT_SECRET`. Para consultar TMDB, define `TMDB_ACCESS_TOKEN` con el **API Read Access Token** en el entorno del backend. Para activar correo y mensajería, define también `MAIL_*`, `MAIL_FROM`, `APP_FRONTEND_URL`, `TWILIO_*` para SMS y `META_WHATSAPP_PHONE_NUMBER_ID` y `META_WHATSAPP_ACCESS_TOKEN` para WhatsApp en el entorno del proceso. El archivo local está excluido de Git; no guardes credenciales de proveedores en Git.
3. Inicia el backend desde PowerShell. Flyway aplicará las migraciones versionadas y Hibernate validará el esquema (`ddl-auto=validate`):

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

4. En otra terminal, inicia el frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

El backend usa el puerto `8089`; Vite mostrará la dirección local del frontend al iniciar.

Para verificar el frontend desde `frontend/`, ejecuta `npm test`, `npm run lint` y `npm run build`.

## Frontend

La aplicación usa el JWT de la sesión para proteger las rutas y los endpoints. Incluye catálogo con búsqueda y filtros paginados del lado del servidor, detalle de título, reseñas, watchlist y perfil. Las rutas administrativas muestran CRUD de títulos, géneros, personas y usuarios; ADMIN también puede administrar reseñas y ADMIN/MODERATOR moderarlas.

- `/tmdb`: búsqueda separada en vivo de películas y series. La ficha muestra datos y créditos de TMDB; la calificación y las reseñas son de BodrioPopcorn.
- USER: `/`, `/titles/{id}`, `/watchlist`, `/my-reviews` y `/profile`.
- ADMIN: catálogo, perfil, moderación y módulos en `/admin/titles`, `/admin/genres`, `/admin/people`, `/admin/users` y `/admin/reviews`.
- MODERATOR: catálogo, perfil y cola de moderación en `/moderation`.

En el perfil se puede subir una foto JPEG o PNG de hasta 2 MiB y 4096 × 4096 píxeles. La imagen se guarda en MySQL y aparece en la barra superior; sin foto se muestran iniciales. Para permitir este tamaño en el VPS, configura `client_max_body_size 3m` en la ubicación `/api/` de Nginx y los límites `spring.servlet.multipart` del ejemplo en el backend. Incluye la tabla `user_avatars` al respaldar datos reales.

El teléfono del perfil es opcional; si se proporciona, debe llevar `+`, código de país y hasta 15 dígitos, sin espacios ni guiones (por ejemplo, `+525512345678`). Este formato no confirma que el número exista o pertenezca al usuario.

## Base de datos

Las migraciones se encuentran en `backend/src/main/resources/db/migration`. `V1` crea roles, usuarios, títulos, géneros, reseñas y watchlist; `title_genres` implementa la relación N:M entre títulos y géneros. `V2` carga 15 usuarios, títulos, géneros y reseñas, incluyendo los tres roles. `V3` crea la lista de revocación de JWT. `V4` agrega personas y créditos del elenco/dirección, `V5` carga 15 personas y sus asociaciones de ejemplo, `V6` almacena hashes de tokens de recuperación de contraseña, `V7`–`V8` vinculan de forma única los títulos locales con TMDB, `V9` identifica a las personas importadas de TMDB, `V10` guarda avatares y `V11` vincula identidades de Google.

Al consultar TMDB no se escriben títulos. La primera reseña o incorporación a la lista crea una ficha local con sus datos, géneros y directores disponibles; las acciones posteriores usan el mismo identificador local. Los títulos anteriores no se vinculan automáticamente, por lo que pueden existir duplicados. Para guardar un resultado se requiere una fecha de estreno compatible con el esquema local (1888–2100).

Para completar géneros y directores vacíos de todos los títulos ya vinculados a TMDB, después de desplegar y respaldar la base, un administrador puede ejecutar `python scripts/sync_tmdb_metadata.py`. El script solicita las credenciales de forma interactiva y no reemplaza géneros ni directores locales existentes. Los datos no disponibles en TMDB seguirán vacíos; los errores se muestran para permitir un reintento.

Las cuentas seed usan la contraseña de demostración `Demo123!`:

- Administrador: `admin@bodriopopcorn.test`
- Moderador: `moderator@bodriopopcorn.test`
- Usuario: `user01@bodriopopcorn.test`

Los hashes almacenados son BCrypt. Estas credenciales son únicamente para desarrollo local; cámbialas antes de cualquier despliegue. El respaldo SQL de esquema y datos está en `database/backup.sql`.

### Autenticación

- `POST /api/auth/register`: crea una cuenta con rol `USER` y devuelve un JWT.
- `POST /api/auth/login`: valida correo y contraseña y devuelve un JWT.
- `POST /api/auth/google`: verifica una credencial de Google, inicia sesión o registra un usuario nuevo con rol `USER`.
- `POST /api/auth/google/link`: vincula Google a la cuenta autenticada; requiere el JWT existente.
- `POST /api/auth/forgot-password` (`email`): siempre responde con un mensaje genérico. Si existe la cuenta, envía un enlace de un solo uso que vence en 30 minutos.
- `POST /api/auth/reset-password` (`token`, `password`): actualiza la contraseña con un enlace válido y envía un aviso SMS si el usuario tiene teléfono.
- `POST /api/auth/logout`: requiere `Authorization: Bearer <token>` y revoca el JWT.
- `GET /api/auth/me`: devuelve la identidad asociada al JWT.

Configura `JWT_SECRET` como una clave aleatoria codificada en Base64 de al menos 32 bytes (por ejemplo, genera una con `openssl rand -base64 32`). No guardes esa clave en Git. La configuración de ejemplo deja el valor vacío deliberadamente; el backend no arrancará con una clave ausente o inválida.

Para habilitar Google, configura un cliente OAuth **de aplicación web** en Google Cloud y autoriza los orígenes exactos del frontend (por ejemplo, `http://localhost:5173` y `https://bodriopopcorn.com`). Define el mismo identificador en `GOOGLE_CLIENT_ID` para el backend y `VITE_GOOGLE_CLIENT_ID` en `frontend/.env` antes de compilar el frontend. El identificador de cliente es público; no coloques ningún secreto de cliente en el frontend. Si no se configura, no se muestran los botones.

El backend verifica la firma y los datos del ID token con las claves públicas de Google. Una cuenta existente no se vincula automáticamente por correo: su propietario debe iniciar sesión con contraseña y usar la opción de vinculación del perfil. Las cuentas creadas con Google pueden establecer una contraseña mediante la recuperación por correo. Configura la pantalla de consentimiento y, si está en modo de prueba, agrega los usuarios de prueba en Google Cloud.

Para crear una cuenta directamente con Google, el correo debe ser Gmail o estar administrado por Google Workspace. Con otros correos asociados a Google, primero crea la cuenta con correo y contraseña y luego vincula Google desde el perfil; así no se da por hecho que Google controla actualmente ese correo.

El envío de correo usa Spring Mail/SMTP (Postfix en despliegue), Twilio entrega SMS y Meta WhatsApp Cloud API envía avisos de moderación. Los mensajes se despachan asíncronamente después de confirmar la operación; un fallo de envío se registra sin revertir el registro, la moderación o el cambio de contraseña. El alta envía bienvenida y la moderación avisa al autor cuando la reseña cambia a aprobada/rechazada. Configura los secretos de proveedores fuera del repositorio. Para la demo con mensajes libres de WhatsApp, el destinatario debe estar habilitado en Meta y haber escrito al número de prueba durante las últimas 24 horas; fuera de esa ventana se requiere una plantilla aprobada. Los proveedores externos no son necesarios para ejecutar las pruebas.

`POST /api/auth/forgot-password` admite hasta 5 solicitudes por dirección IP y por correo normalizado en 15 minutos. Las respuestas limitadas devuelven HTTP 429 y el encabezado `Retry-After`; los contadores son locales al proceso y están acotados en memoria. En despliegue, Nginx debe sobrescribir `X-Forwarded-For` con la IP del cliente para que Tomcat pueda aplicar el límite por IP con confianza.

Las rutas `/api/auth/register`, `/api/auth/login`, `/api/auth/google`, `/api/auth/forgot-password` y `/api/auth/reset-password` son públicas; `/api/admin/**` requiere el rol `ADMIN`, `/api/moderator/**` permite `ADMIN` y `MODERATOR`, y el resto de `/api/**` requiere autenticación.

### API de dominio

Las respuestas de dominio usan DTOs; los listados aceptan `page`, `size` (máximo 100), `sort` y filtros server-side cuando aplican. El tamaño predeterminado es 20.

- Catálogo: `GET /api/titles` (filtros `search`, `genreId`, `type`, `year`, `minRating`); `GET /api/titles/{id}`. ADMIN/MODERATOR pueden crear y editar títulos; solo ADMIN puede eliminarlos.
- TMDB: `GET /api/tmdb/search?query=...&page=1` y `GET /api/tmdb/{movie|tv}/{id}` requieren sesión. USER puede agregar a su lista o reseñar con `POST /api/tmdb/{movie|tv}/{id}/watchlist` y `POST /api/tmdb/{movie|tv}/{id}/reviews` (`rating`, `comment`). ADMIN puede completar datos vacíos de una ficha vinculada con `POST /api/tmdb/{movie|tv}/{id}/metadata`.
- Géneros: `GET /api/genres?search=...`; ADMIN puede crear, editar y eliminar.
- Personas: `GET /api/people?search=...&roleType=ACTOR|DIRECTOR`; ADMIN puede crear, editar y eliminar. Los créditos se asignan desde los campos `genreIds` y `credits` al crear/editar títulos.
- Reseñas: USER crea, lista sus reseñas en `GET /api/reviews/mine`, y edita/elimina/consulta solo las propias. `GET /api/titles/{id}/reviews` muestra solo las aprobadas. ADMIN/MODERATOR consultan `GET /api/reviews`, y la cola `GET /api/moderator/reviews/pending`; `PATCH /api/reviews/{id}/status` aprueba o rechaza. Los promedios se recalculan con reseñas aprobadas.
- Watchlist: USER consulta `GET /api/watchlist`, agrega con `POST /api/watchlist` (`titleId`) y elimina con `DELETE /api/watchlist/{titleId}`. Cada operación queda limitada al usuario autenticado.
- Usuarios: USER, MODERATOR y ADMIN consultan/actualizan su perfil en `/api/users/me` y suben o consultan su foto en `/api/users/me/avatar`. ADMIN puede listar/buscar, consultar, actualizar y eliminar mediante `/api/users`; el hash de contraseña nunca se devuelve y se protege la última cuenta ADMIN habilitada.

### Pruebas de API con Bruno

Inicia el backend y abre la carpeta `bruno/` con Bruno Desktop; selecciona el entorno `Local` y ejecuta la colección en orden. El login guarda el JWT en la variable `token` para las peticiones protegidas. La colección incluye pruebas del catálogo y respuestas 401, 403, 400 y 404.

Con Bruno CLI instalado, puedes ejecutarla desde PowerShell:

```powershell
cd bruno
bru run -r --env Local
```

### Diagrama ER

```mermaid
erDiagram
    ROLES ||--o{ USERS : assigns
    USERS ||--o{ REVIEWS : writes
    TITLES ||--o{ REVIEWS : receives
    TITLES ||--o{ TITLE_GENRES : classified_as
    GENRES ||--o{ TITLE_GENRES : groups
    TITLES ||--o{ TITLE_CAST : credits
    PEOPLE ||--o{ TITLE_CAST : participates
    USERS ||--o{ WATCHLIST_ITEMS : saves
    TITLES ||--o{ WATCHLIST_ITEMS : appears_in
    USERS ||--o{ PASSWORD_RESET_TOKENS : resets
    ROLES {
        bigint id PK
        varchar name UK
    }
    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
        bigint role_id FK
    }
    TITLES {
        bigint id PK
        varchar type
        varchar name
        decimal avg_rating
    }
    GENRES {
        bigint id PK
        varchar name UK
    }
    TITLE_GENRES {
        bigint title_id PK, FK
        bigint genre_id PK, FK
    }
    PEOPLE {
        bigint id PK
        varchar name
        varchar role_type
    }
    TITLE_CAST {
        bigint title_id PK, FK
        bigint person_id PK, FK
        varchar character_name
    }
    REVIEWS {
        bigint id PK
        bigint user_id FK
        bigint title_id FK
        int rating
        varchar status
    }
    WATCHLIST_ITEMS {
        bigint user_id PK, FK
        bigint title_id PK, FK
        timestamp added_at
    }
    REVOKED_TOKENS {
        varchar jti PK
        timestamp expires_at
    }
    PASSWORD_RESET_TOKENS {
        bigint id PK
        bigint user_id FK
        char token_hash UK
        timestamp expires_at
        boolean used
    }
```

## Diseño de referencia

- [Login](docs/figma/login.png)
- [Registro](docs/figma/register.png)
- [Inicio](docs/figma/home.png)
- [Evidencia de pulido y validación](docs/fase-10.tdd.md)

Estas capturas son referencias iniciales. Login, registro, catálogo y las pantallas de dominio se implementaron sobre esa base.

## Pendiente

- Crear el repositorio público y el GitHub Project con las columnas definidas en las instrucciones del proyecto.
- Revisar la entrega del correo en bandeja de entrada: Outlook validó SPF, DKIM y DMARC en una prueba, pero clasificó el mensaje como correo no deseado. Configurar y probar Twilio para SMS. Se recibió un WhatsApp de prueba de moderación; renovar el token temporal de Meta cuando caduque.
- Verificar el arranque automático tras reiniciar el VPS y revisar el firewall. La guía está en `docs/fase-9-despliegue.md`.
- Agregar enlaces de GitHub, Figma y despliegue cuando estén disponibles.
