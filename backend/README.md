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

Para Spring Security son públicas las páginas, los recursos estáticos (CSS, JS e imágenes) y las rutas de la API. La protección de la API se hace con el token de sesión: cada servicio comprueba que el token es válido y que el usuario tiene el rol correcto (ver "Roles y sesión"). En el navegador, `sesion.js` manda al inicio de sesión a quien entra en una zona sin sesión o con otro rol.

## Usuarios de prueba

El script `usuarios_prueba.sql` crea un usuario por rol (se puede ejecutar varias veces sin duplicar nada). En DBeaver: abrirlo sobre `defaultdb` y ejecutarlo entero con Alt+X.

| Rol | Correo | Contraseña | Entra en |
|---|---|---|---|
| Paciente | `paciente.prueba@despreocupate.es` | `Paciente2026` | `paciente/inicio.html` |
| Profesional | `profesional.prueba@despreocupate.es` | `Profesional2026` | `profesional/agenda.html` |
| Profesional (sin verificar) | `nutricion.prueba@despreocupate.es` | `Profesional2026` | `profesional/agenda.html` |
| Administrador | `admin@despreocupate.es` | `Admin2026` | `admin/inicio.html` |

También crea una cita entre el paciente y el profesional (15/01/2027) y el historial del paciente. El profesional de Psicología queda verificado y el de Nutrición (Andrés Molina) queda pendiente para probar el panel del administrador.

Para que el paciente pueda elegir al reservar, hay dos profesionales verificados de cada especialidad (todos con la contraseña `Profesional2026`):

| Especialidad | Profesionales |
|---|---|
| Psicología | Alejandro Agud (`profesional.prueba@`) y Lucía Ferrer (`psicologia.prueba@`) |
| Nutrición | Marta Ortega (`nutricion1.prueba@`) y Javier Romero (`nutricion2.prueba@`) |
| Fisioterapia | Sergio Navarro (`fisioterapia1.prueba@`) y Elena Castro (`fisioterapia2.prueba@`) |
| Entrenamiento | Daniel Iglesias (`entrenamiento1.prueba@`) y Sara Méndez (`entrenamiento2.prueba@`) |

Todos los correos terminan en `despreocupate.es`.

## Reserva y pago (Stripe)

El pago de las citas se hace con **Stripe Checkout en modo de prueba**: el paciente paga en la página de Stripe, así que los datos de la tarjeta nunca pasan por nuestro servidor.

1. `reserva.html` carga los profesionales verificados de la especialidad (`GET /api/profesionales?especialidad=...`) y las horas que ya tienen ocupadas (`GET /api/profesionales/{id}/horas-ocupadas?fecha=...`). El paciente elige profesional, día, hora libre y modalidad.
2. `pago.html` enseña el resumen y, al pulsar *Pagar con tarjeta*, llama a `POST /api/pagos/checkout`. El servidor comprueba la reserva, guarda la cita y el pago como *pendiente* (así nadie más coge esa hora) y crea la página de pago de Stripe, que caduca a los 30 minutos.
3. Al pagar, Stripe vuelve a `pago-exitoso.html?session_id=...`, que llama a `GET /api/pagos/confirmar`. Además, Stripe avisa al servidor en `POST /api/pagos/webhook`. Las dos vías dejan la cita *confirmada* y el pago *pagado* (si llegan las dos, la segunda no cambia nada).
4. Si el paciente vuelve atrás desde Stripe (`POST /api/pagos/{id}/cancelar`) o la página de pago caduca (aviso `checkout.session.expired`), la cita se cancela y la hora queda libre otra vez.

Para probarlo se usa la tarjeta de prueba `4242 4242 4242 4242`, con cualquier fecha futura y cualquier CVC.

### Configuración

Las claves **no se escriben en el código** (el repositorio es público). Se ponen como variables de entorno, en local y en Northflank:

| Variable | Valor |
|---|---|
| `STRIPE_SECRET_KEY` | Clave secreta de prueba (`sk_test_...`), o mejor una clave restringida (`rk_test_...`) con permiso de escritura en *Checkout Sessions* y *Refunds* |
| `STRIPE_WEBHOOK_SECRET` | Secreto de firma del webhook (`whsec_...`) |
| `APP_URL` | Dirección pública de la aplicación (en local, `http://localhost:8080`) |

Para el webhook, en el panel de Stripe: *Desarrolladores → Webhooks → Añadir destino*, con la URL `https://<dirección de la app>/api/pagos/webhook` y los eventos `checkout.session.completed`, `checkout.session.async_payment_succeeded`, `checkout.session.async_payment_failed` y `checkout.session.expired`. Al crearlo, Stripe enseña el secreto de firma que va en `STRIPE_WEBHOOK_SECRET`.

En local se pueden recibir los avisos con la CLI de Stripe: `stripe listen --forward-to localhost:8080/api/pagos/webhook` (al arrancar enseña el `whsec_...` que hay que usar).

Las pruebas de la reserva están en `PagoServiceTest` (no se conectan a Stripe):

```bash
mvnw.cmd test -Dtest=PagoServiceTest
```

## Roles y sesión

Al iniciar sesión (`POST /api/auth/login`) el servidor devuelve un token que `js/sesion.js` guarda en el navegador y manda en cada petición (`Authorization: Bearer ...`). Cada servicio comprueba el token y el rol:

- **Paciente** (`/api/paciente/**`): su perfil, sus citas y su historial.
- **Profesional** (`/api/profesional/**`): su perfil, su agenda, sus pacientes y el historial de los pacientes que tienen cita con él (el de otros pacientes devuelve 403).
- **Administrador** (`/api/admin/**`): lista de profesionales y verificación (`PATCH /api/admin/profesionales/{id}/verificacion` con `{"verificado": true}`).
- **Público** (`/api/profesionales/**`): profesionales verificados y horas ocupadas, sin datos personales. La reserva con pago (`/api/pagos`) pide la sesión del paciente.

## Asistente de la zona del paciente

En las pantallas del paciente hay un botón flotante que abre un asistente de dudas frecuentes (citas, pagos, profesionales, historial, cuenta...). No usa ningún servicio externo: responde por palabras clave.

- `service/ChatbotService.java`: los temas, sus palabras clave y las respuestas. Para añadir una pregunta nueva basta con añadir un `Tema` a la lista.
- `controller/ChatbotController.java`: la API. `GET /api/chatbot` devuelve el saludo y `POST /api/chatbot` con `{"texto": "..."}` devuelve `{"texto", "sugerencias", "urgente"}`.
- `static/js/chatbot.js` y `static/css/chatbot.css`: el botón y el panel del chat.

Si en la pregunta aparecen palabras de urgencia (por ejemplo "dolor en el pecho" o "hacerme daño"), siempre se responde con los teléfonos 112 y 024.

Las pruebas unitarias están en `src/test/.../service/ChatbotServiceTest.java` y se pueden lanzar solas, sin base de datos:

```bash
mvnw.cmd test -Dtest=ChatbotServiceTest
```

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
| Variables de entorno | `DB_PASSWORD` = contraseña de Aiven, `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET` y `APP_URL` (ver *Reserva y pago*) |
| Recursos | un plan gratuito con al menos 512 MB de memoria |

Cada vez que se hace push a `main`, Northflank vuelve a compilar y publicar la aplicación.

## Estructura

```
backend/
├── Dockerfile                   Imagen para el despliegue en Northflank
├── Base_de_datos.sql            Esquema de la base de datos
├── actualizar_bd.sql            Actualización de una base existente
├── usuarios_prueba.sql          Un usuario de prueba por rol
├── pom.xml
└── src/main/
    ├── java/com/despreocupate/  Código Java (Spring Boot)
    │   ├── config/              Seguridad
    │   ├── controller/          API REST (auth, paciente, profesional, admin, chatbot)
    │   ├── entity/              Entidades JPA
    │   ├── repository/          Repositorios de Spring Data
    │   ├── dto/                 Objetos que viajan en la API
    │   └── service/             Lógica y comprobaciones de cada rol
    └── resources/
        ├── application.properties
        └── static/              Frontend (HTML, CSS, JS)
            ├── paciente/        Pantallas del paciente
            ├── profesional/     Pantallas del profesional
            └── admin/           Panel del administrador
```
