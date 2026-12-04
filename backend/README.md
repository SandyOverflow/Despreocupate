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

## Estructura

```
backend/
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
