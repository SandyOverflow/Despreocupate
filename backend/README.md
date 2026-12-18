# Despreocúpate · Backend

Aplicación Spring Boot que sirve la API y el frontend estático de Despreocúpate. La descripción general del proyecto está en el [README principal](../README.md).

## Requisitos

- Java 25
- Maven (o el wrapper incluido: `mvnw` / `mvnw.cmd`)
- Acceso a la base de datos MySQL (TiDB Cloud, plan gratuito Starter, compatible con MySQL)

## Configuración

La conexión a la base de datos se lee de variables de entorno (ver `src/main/resources/application.properties`):

- `DB_URL`: dirección JDBC del servidor MySQL, por ejemplo `jdbc:mysql://servidor:3306/basededatos?sslMode=REQUIRED`. Si no se define, se usa la de TiDB Cloud.
- `DB_USERNAME`: usuario. Si no se define, el de TiDB Cloud.
- `DB_PASSWORD`: contraseña. No debe subirse al repositorio.

Para desarrollo local, crea un archivo `.env` en la raíz del repositorio (está excluido en `.gitignore`):

```
DB_URL=jdbc:mysql://servidor:3306/basededatos?sslMode=REQUIRED
DB_USERNAME=tu_usuario
DB_PASSWORD=tu_contraseña
```

La configuración de lanzamiento de VS Code (`.vscode/launch.json`) carga ese archivo automáticamente.

El esquema de la base de datos está en `Base_de_datos.sql` (para crear las tablas desde cero). Para actualizar una base de datos que ya tiene datos, usa `actualizar_bd.sql`: solo añade las columnas y tablas que falten y se puede ejecutar varias veces.

> **Importante:** JPA está en modo `validate`, así que antes de desplegar una versión con tablas nuevas hay que ejecutar `actualizar_bd.sql` en la base de datos (TiDB Cloud). Si falta una tabla (por ejemplo `foto_usuario` o `documento_profesional`) la aplicación no arranca.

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

También crea una cita entre el paciente y el profesional (15/01/2027) y el historial del paciente. Además hay una cita online ya pasada (20/11/2026) para poder probar las valoraciones, unos mensajes entre Laura y Alejandro, y dos pacientes más que ya han valorado a Alejandro: Andrés Carmona (`paciente2.prueba@`) y Manuela Herrera (`paciente3.prueba@`), los dos con la contraseña `Paciente2026`. El profesional de Psicología queda verificado y el de Nutrición (Andrés Molina) queda pendiente para probar el panel del administrador.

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
- **Público** (`/api/profesionales/**`): profesionales verificados (con su nota media) y horas ocupadas, sin datos personales. La reserva con pago (`/api/pagos`) pide la sesión del paciente.
- **Paciente y profesional**: mensajes (`/api/mensajes`), cuenta (`/api/cuenta`) y videollamada (`/api/videollamada`). Las valoraciones (`/api/valoraciones`) las escribe el paciente y las lee el profesional.
- **Fotos** (`GET /api/fotos/{idUsuario}`): la foto de perfil que haya subido cada usuario. Es pública, como la foto de un perfil en cualquier web.

Como los permisos se comprueban a mano en cada servicio, `src/test/.../seguridad/PermisosApiTest.java` los prueba todos haciendo peticiones HTTP de verdad (con los repositorios simulados, sin base de datos): sin token o con la sesión caducada no se entra en ninguna ruta, cada rol solo usa su zona y nadie puede ver ni cambiar datos de otro usuario cambiando el id en la URL. **Si añades una ruta nueva que pida sesión, añádela a `rutasProtegidas()` en esa prueba.**

```bash
mvnw.cmd test -Dtest=PermisosApiTest*
```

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

## Mensajes, valoraciones, cuenta y videollamada

Todo va contra la base de datos y comprueba el token igual que el resto de la API.

| Ruta | Para qué |
|---|---|
| `GET /api/mensajes` | Bandeja: una conversación por contacto, con el último mensaje y los sin leer. Salen también los contactos con cita aunque todavía no haya mensajes. |
| `GET /api/mensajes/sin-leer` | Número para el globo rojo del menú. |
| `GET /api/mensajes/{idContacto}` | Conversación completa (marca como leídos los mensajes recibidos). |
| `POST /api/mensajes/{idContacto}` | Enviar `{"texto": "..."}` (máximo 2000 caracteres). |
| `GET /api/valoraciones/mia?idProfesional=` | Si el paciente puede valorar y lo que ya puso. |
| `POST /api/valoraciones` | Valorar `{"idProfesional", "puntuacion", "comentario"}`. Solo después de una cita confirmada; si ya había valorado, se actualiza. |
| `GET /api/valoraciones/recibidas` | Valoraciones del profesional, con la media y el total. |
| `GET /api/cuenta` | Id, rol y si tiene foto subida. |
| `PUT /api/cuenta/contrasena` | Cambiar contraseña `{"actual", "nueva"}`. |
| `PUT /api/cuenta/foto` / `DELETE /api/cuenta/foto` | Subir (JPG, PNG o WebP, máximo 2 MB) o quitar la foto de perfil. |
| `GET /api/cuenta/pagos` | Pagos del paciente o cobros del profesional. Los datos de la tarjeta no se guardan: los tiene Stripe. |
| `GET /api/videollamada/cita/{idCita}` | Sala de la cita (solo online y confirmada). |
| `GET /api/videollamada/contacto/{idContacto}` | Sala de la próxima cita online con esa persona (botón de la cámara del chat). |
| `GET /api/admin/profesionales/{id}/documento` | El documento acreditativo que subió el profesional al registrarse. |
| `POST /api/admin/profesionales/{id}/cancelacion` | Cancelar la cuenta del profesional `{"motivo": "..."}` (obligatorio, máximo 1000 caracteres). Pierde la verificación, se cierran sus sesiones y, al intentar entrar, el login le muestra el motivo. |
| `DELETE /api/admin/profesionales/{id}/cancelacion` | Reactivar una cuenta cancelada: vuelve a pendiente de verificar. |
| `PUT /api/paciente/perfil` | El paciente cambia sus datos: nombre, apellidos, correo, teléfono, fecha de nacimiento, tarjeta sanitaria, código postal y ciudad. |
| `PATCH /api/paciente/citas/{id}/reagendar` | El paciente cambia el día, la hora o la modalidad de una cita suya con el mismo profesional, sin volver a pagar. La nueva hora tiene que estar libre. |
| `PUT /api/profesional/perfil` | El profesional cambia sus datos personales: nombre, apellidos, correo, teléfono y ciudad. |
| `POST /api/profesional/perfil/cambio` / `DELETE` | Pedir un cambio de datos profesionales `{"especialidad", "titulacion", "numeroColegiado", "anyosExperiencia"}`, o retirarlo. No se aplica hasta que lo apruebe el admin. |
| `POST /api/admin/profesionales/{id}/cambio/aprobar` | Aprobar el cambio: los datos nuevos pasan a ser los del profesional. |
| `POST /api/admin/profesionales/{id}/cambio/rechazar` | Rechazar el cambio `{"motivo": "..."}` (obligatorio). Se quedan los datos de antes y el profesional ve el motivo en su perfil. |

Quién puede escribir a quién: el paciente puede escribir a los profesionales verificados y a los que tiene cita; el profesional solo a sus pacientes (con cita o que ya le han escrito).

Las **fotos** y los **documentos** se mandan desde el navegador como `data:...;base64,...` dentro del JSON y se guardan como `LONGBLOB` en tablas aparte (`foto_usuario` y `documento_profesional`), así al cargar un usuario o un profesional no se trae el archivo. La foto se recorta y se reduce a 400 px en el navegador antes de enviarla. El documento del registro tiene que ser PDF, JPG o PNG de 5 MB como mucho.

Las **videollamadas** se hacen con [Jitsi Meet](https://meet.jit.si), que es gratuito y no necesita clave. El nombre de la sala se calcula con un SHA-256 de los datos de la cita, así que siempre es la misma para esa cita pero no se puede adivinar. Se abre en otra pestaña con el nombre de quien entra. En `meet.jit.si` la primera persona en entrar tiene que identificarse (con Google, GitHub...) para abrir la sala; la segunda ya entra directamente.

Las pruebas de estos servicios están en `src/test/.../service/ComunicacionServicesTest.java` (no necesitan base de datos):

```bash
mvnw.cmd test -Dtest=ComunicacionServicesTest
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
| Variables de entorno | `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` (conexión a MySQL), `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET` y `APP_URL` (ver *Reserva y pago*) |
| Recursos | un plan gratuito con al menos 512 MB de memoria |

Cada vez que se hace push a `main`, Northflank vuelve a compilar y publicar la aplicación.

## Estructura

```
backend/
├── Dockerfile                   Imagen para el despliegue en Northflank
├── Base_de_datos.sql            Esquema de la base de datos
├── actualizar_bd.sql            Actualización de una base existente
├── usuarios_prueba.sql          Usuarios, citas, mensajes y valoraciones de prueba
├── pom.xml
└── src/main/
    ├── java/com/despreocupate/  Código Java (Spring Boot)
    │   ├── config/              Seguridad
    │   ├── controller/          API REST (auth, paciente, profesional, admin, pagos, mensajes, valoraciones, cuenta, videollamada, chatbot)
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
