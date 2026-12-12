# Despreocúpate · Backend

Aplicación Spring Boot que sirve la API y el frontend estático de Despreocúpate. La descripción general del proyecto está en el [README principal](../README.md).

## Requisitos

- Java 25
- Maven (o el wrapper incluido: `mvnw` / `mvnw.cmd`)
- Acceso a la base de datos MySQL (Aiven)

## Configuración

La conexión a la base de datos está en `src/main/resources/application.properties`. La contraseña se lee de la variable de entorno `DB_PASSWORD`, que no debe subirse al repositorio.

Para desarrollo local, crea un archivo `.env` en la raíz del repositorio (está excluido en `.gitignore`):

```
DB_PASSWORD=tu_contraseña
```

La configuración de lanzamiento de VS Code (`.vscode/launch.json`) carga ese archivo automáticamente.

El esquema de la base de datos está en `Base_de_datos.sql` (para crear las tablas desde cero). Para actualizar una base de datos que ya tiene datos, usa `actualizar_bd.sql`: solo añade las columnas que falten y se puede ejecutar varias veces.

## Seguridad

Se usa Spring Security (configuración en `config/SecurityConfig.java`). Las contraseñas se guardan cifradas con BCrypt.

De momento son públicas las páginas de inicio, login y registro, los recursos estáticos (CSS, JS e imágenes) y las pantallas de paciente y profesional, porque el login todavía no está conectado. Cualquier otra ruta, como la API, pide haber iniciado sesión.

Al arrancar sale en la consola una contraseña generada (`Using generated security password`). Es el usuario de prueba que crea Spring por defecto y no se usa; desaparecerá cuando hagamos el login con los usuarios de la base de datos.

## Ejecución

Desde la carpeta `backend`:

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

La aplicación arranca en http://localhost:8080.

## Despliegue (Northflank)

La aplicación se publica en [Northflank](https://northflank.com) con el plan gratuito (Sandbox), usando el `Dockerfile` de esta carpeta. Northflank da una dirección pública con HTTPS automáticamente y el servicio no se duerme.

Configuración del servicio (*Create new → Service → Combined service*, conectado al repositorio de GitHub):

| Campo | Valor |
|---|---|
| Repositorio y rama | `SandyOverflow/Despreocupate`, `main` |
| Build type | Dockerfile |
| Dockerfile location | `/backend/Dockerfile` |
| Build context | `/backend` |
| Puerto | `8080`, HTTP, público |
| Variables de entorno | `DB_PASSWORD` = contraseña de Aiven |
| Recursos | un plan gratuito con al menos 512 MB de memoria |

Cada vez que se hace push a `main`, Northflank vuelve a compilar y publicar la aplicación.

## Estructura

```
backend/
├── Dockerfile                   Imagen para el despliegue en Northflank
├── Base_de_datos.sql            Esquema de la base de datos
├── actualizar_bd.sql            Actualización de una base existente
├── pom.xml
└── src/main/
    ├── java/com/despreocupate/  Código Java (Spring Boot)
    └── resources/
        ├── application.properties
        └── static/              Frontend (HTML, CSS, JS)
            ├── paciente/        Pantallas del paciente
            └── profesional/     Pantallas del profesional
```

## API del profesional

Todas las rutas necesitan sesión iniciada. El profesional se identifica por el correo del usuario autenticado (`Principal.getName()`), así que el login debe dejar el correo como nombre del usuario. Los errores se devuelven como `{"error": "mensaje"}`.

| Método y ruta | Qué hace |
|---|---|
| `GET /api/profesional/resumen` | Nombre, citas de hoy, pacientes, mensajes sin leer y nota media |
| `GET /api/profesional/citas?desde=&hasta=` | Citas entre dos fechas (`AAAA-MM-DD`, máximo dos meses). Sin parámetros: hoy |
| `PUT /api/profesional/citas/{id}/estado` | Cuerpo `{"estado":"confirmada"}`. Cambios permitidos: pendiente → confirmada o cancelada; confirmada → finalizada o cancelada |
| `GET /api/profesional/pacientes` | Pacientes con los que tiene alguna cita |
| `GET /api/profesional/pacientes/{id}/historial` | Historial y documentos (solo de pacientes con cita) |
| `POST /api/profesional/pacientes/{id}/documentos` | Crea un documento: `titulo`, `contenido`, `tipo` (`dieta`, `rutina`, `informe`, `recomendacion`, `otro`) |
| `GET /api/profesional/valoraciones` | Valoraciones y nota media |
| `GET /api/admin/profesionales/pendientes` | Solo admin: profesionales sin verificar |
| `PUT /api/admin/profesionales/{id}/verificacion` | Solo admin: `{"verificado":true}` |

Las pantallas `profesional/inicio`, `agenda`, `pacientes` y `valoraciones` usan estas rutas a través de `js/api.js` y `js/profesional.js`.
