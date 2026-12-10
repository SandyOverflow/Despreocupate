// Mensajes de DesPreocúpate+ (bandeja y chat), para paciente y profesional.
// Todo se lee y se guarda en el servidor a través de la API /api/mensajes.
// La API sabe por el token si el usuario es paciente o profesional.
//
// Además, en todas las pantallas con menú actualiza el globito rojo de "Mensajes"
// con el número de mensajes sin leer.
//
// Va dentro de una función para no chocar con las variables de paciente.js,
// porque las pantallas del paciente cargan los dos archivos.
(function () {

    // Cada cuántos segundos se miran los mensajes nuevos en el chat abierto
    var SEGUNDOS_REFRESCO = 5;

    function obtenerTokenGuardado() {
        try { return localStorage.getItem("despreocupate_token"); } catch (e) { return null; }
    }

    function peticionApi(ruta, opciones) {
        var config = opciones || {};
        var headers = { "Accept": "application/json" };
        var token = obtenerTokenGuardado();
        if (token) { headers["Authorization"] = "Bearer " + token; }

        var body = config.body;
        if (body !== undefined && body !== null) {
            headers["Content-Type"] = "application/json";
            body = JSON.stringify(body);
        }

        return fetch(ruta, { method: config.method || "GET", headers: headers, body: body })
            .then(function (respuesta) {
                return respuesta.text().then(function (texto) {
                    var datos = null;
                    if (texto) {
                        try { datos = JSON.parse(texto); } catch (e) { datos = texto; }
                    }
                    if (!respuesta.ok) {
                        var error = new Error((datos && datos.error) || "Error en la petición (" + respuesta.status + ")");
                        error.status = respuesta.status;
                        throw error;
                    }
                    return datos;
                });
            });
    }

    // ---------- Utilidades ----------
    function crear(etiqueta, clase, texto) {
        var el = document.createElement(etiqueta);
        if (clase) { el.className = clase; }
        if (texto !== undefined) { el.textContent = texto; }
        return el;
    }

    function iniciales(nombre) {
        return (nombre || "").split(" ").slice(0, 2).map(function (p) { return p.charAt(0); }).join("");
    }

    function dosCifras(numero) {
        return String(numero).padStart(2, "0");
    }

    // "2026-12-09T10:05:00" -> Date (la API devuelve la hora de España sin zona)
    function leerFecha(texto) {
        if (!texto) { return null; }
        var partes = String(texto).split(/[-T:]/);
        return new Date(Number(partes[0]), Number(partes[1]) - 1, Number(partes[2]),
            Number(partes[3] || 0), Number(partes[4] || 0));
    }

    function horaDe(fecha) {
        return fecha ? dosCifras(fecha.getHours()) + ":" + dosCifras(fecha.getMinutes()) : "";
    }

    // Texto corto para la bandeja: "Hace 5 min", "Ayer", "Hace 3 días", "02/12"
    function cuandoFue(fecha) {
        if (!fecha) { return ""; }
        var ahora = new Date();
        var minutos = Math.floor((ahora - fecha) / 60000);
        if (minutos < 1) { return "Ahora"; }
        if (minutos < 60) { return "Hace " + minutos + " min"; }

        var hoy = new Date(ahora.getFullYear(), ahora.getMonth(), ahora.getDate());
        var dia = new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate());
        var dias = Math.round((hoy - dia) / 86400000);
        if (dias === 0) { return horaDe(fecha); }
        if (dias === 1) { return "Ayer"; }
        if (dias < 7) { return "Hace " + dias + " días"; }
        return dosCifras(fecha.getDate()) + "/" + dosCifras(fecha.getMonth() + 1);
    }

    // Separador de días en el chat: "Hoy", "Ayer" o "martes, 1 de diciembre"
    function textoDia(fecha) {
        var hoy = new Date();
        var ayer = new Date(); ayer.setDate(hoy.getDate() - 1);
        if (fecha.toDateString() === hoy.toDateString()) { return "Hoy"; }
        if (fecha.toDateString() === ayer.toDateString()) { return "Ayer"; }
        return fecha.toLocaleDateString("es-ES", { weekday: "long", day: "numeric", month: "long" });
    }

    // ---------- Contador del menú ----------
    function pintarContador(total) {
        document.querySelectorAll(".menu-inferior .insignia").forEach(function (insignia) {
            insignia.textContent = String(total);
            insignia.hidden = total === 0;
        });
        // Acceso directo de la pantalla de inicio del profesional
        var contadorInicio = document.getElementById("contador-sin-leer");
        if (contadorInicio) { contadorInicio.textContent = String(total); }
    }

    function actualizarContador() {
        if (!obtenerTokenGuardado()) {
            pintarContador(0);
            return;
        }
        peticionApi("/api/mensajes/sin-leer")
            .then(function (datos) { pintarContador(datos && datos.total ? datos.total : 0); })
            .catch(function () { pintarContador(0); });
    }

    // ---------- Bandeja de mensajes ----------
    function paginaBandeja() {
        var aviso = document.getElementById("aviso-nuevos");
        var lista = document.getElementById("lista-conversaciones");
        if (!aviso || !lista) { return; }

        aviso.textContent = "Cargando mensajes…";

        peticionApi("/api/mensajes")
            .then(function (conversaciones) {
                var total = conversaciones.reduce(function (suma, c) { return suma + (c.sinLeer || 0); }, 0);
                pintarContador(total);

                aviso.textContent = "";
                if (total === 0) {
                    aviso.textContent = "No tienes mensajes nuevos";
                } else {
                    aviso.appendChild(document.createTextNode("Tienes "));
                    aviso.appendChild(crear("strong", "", String(total)));
                    aviso.appendChild(document.createTextNode(total === 1 ? " mensaje nuevo" : " mensajes nuevos"));
                }

                lista.textContent = "";
                if (conversaciones.length === 0) {
                    lista.appendChild(crear("p", "texto-vacio",
                        "Todavía no tienes conversaciones. Cuando reserves una cita podrás escribir a tu profesional desde aquí."));
                    return;
                }

                conversaciones.forEach(function (c) {
                    var enlace = crear("a", "conversacion");
                    enlace.href = "chat.html?con=" + encodeURIComponent(c.idContacto);
                    if (c.sinLeer > 0) { enlace.classList.add("sin-leer"); }

                    var avatar = crear("div", "avatar-chat", iniciales(c.nombre));
                    ponerFotoPersona(avatar, c.nombre, c);
                    enlace.appendChild(avatar);

                    var texto = crear("div", "texto-conversacion");
                    var cabecera = crear("div", "cabecera-conversacion");
                    cabecera.appendChild(crear("strong", "", c.nombre));
                    cabecera.appendChild(crear("span", "cuando", cuandoFue(leerFecha(c.fecha))));
                    texto.appendChild(cabecera);

                    var ultimo = c.ultimoMensaje
                        ? (c.ultimoEsMio ? "Tú: " : "") + c.ultimoMensaje
                        : "Sin mensajes todavía · " + (c.detalle || "");
                    texto.appendChild(crear("p", "ultimo-mensaje", ultimo));
                    enlace.appendChild(texto);

                    lista.appendChild(enlace);
                });
            })
            .catch(function (error) {
                aviso.textContent = error.status === 401
                    ? "Inicia sesión para ver tus mensajes."
                    : "No se han podido cargar los mensajes. Inténtalo de nuevo más tarde.";
            });
    }

    // ---------- Chat ----------
    function paginaChat() {
        var idContacto = new URLSearchParams(window.location.search).get("con");
        if (!idContacto) {
            window.location.href = "mensajes.html";
            return;
        }

        var zona = document.getElementById("mensajes-chat");
        var formulario = document.getElementById("formulario-chat");
        var campo = document.getElementById("texto-mensaje");
        var botonVideo = document.querySelector(".boton-video");
        var ultimoId = null;
        var cabeceraPintada = false;

        function pintarCabecera(contacto) {
            document.title = contacto.nombre;
            var nombreEl = document.getElementById("chat-nombre");
            var detalleEl = document.getElementById("chat-detalle");
            var fotoEl = document.getElementById("chat-foto");
            if (nombreEl) { nombreEl.textContent = contacto.nombre; }
            if (detalleEl) { detalleEl.textContent = contacto.detalle || ""; }
            if (fotoEl) {
                fotoEl.textContent = iniciales(contacto.nombre);
                ponerFotoPersona(fotoEl, contacto.nombre, contacto);
            }
            cabeceraPintada = true;
        }

        function pintarMensajes(mensajes) {
            zona.textContent = "";
            if (mensajes.length === 0) {
                zona.appendChild(crear("p", "texto-vacio", "Todavía no hay mensajes. ¡Escribe el primero!"));
                return;
            }
            var diaAnterior = "";
            mensajes.forEach(function (m) {
                var fecha = leerFecha(m.fecha);
                if (fecha && fecha.toDateString() !== diaAnterior) {
                    diaAnterior = fecha.toDateString();
                    zona.appendChild(crear("p", "separador-dia", textoDia(fecha)));
                }
                var burbuja = crear("div", m.yo ? "burbuja mia" : "burbuja");
                burbuja.appendChild(crear("p", "", m.texto));
                burbuja.appendChild(crear("span", "hora-mensaje", horaDe(fecha)));
                zona.appendChild(burbuja);
            });
        }

        // Baja hasta el último mensaje (en el móvil se desplaza la zona central, en el ordenador la página)
        function bajarAlFinal() {
            zona.scrollTop = zona.scrollHeight;
            var panel = zona.closest(".contenido-chat");
            if (panel) { panel.scrollTop = panel.scrollHeight; }
            window.scrollTo(0, document.body.scrollHeight);
        }

        function cargar() {
            return peticionApi("/api/mensajes/" + encodeURIComponent(idContacto))
                .then(function (datos) {
                    if (!cabeceraPintada) { pintarCabecera(datos.contacto); }
                    var mensajes = datos.mensajes || [];
                    var idNuevo = mensajes.length ? mensajes[mensajes.length - 1].idMensaje : 0;
                    // Solo se vuelve a pintar si ha llegado algo nuevo
                    if (idNuevo !== ultimoId) {
                        ultimoId = idNuevo;
                        pintarMensajes(mensajes);
                        bajarAlFinal();
                    }
                    actualizarContador();
                });
        }

        cargar().catch(function (error) {
            zona.textContent = "";
            zona.appendChild(crear("p", "texto-vacio", error.status === 401
                ? "Inicia sesión para ver tus mensajes."
                : (error.message || "No se ha podido abrir la conversación.")));
            if (formulario) { formulario.hidden = true; }
        });

        setInterval(function () {
            if (!document.hidden) { cargar().catch(function () { /* se vuelve a intentar en el siguiente turno */ }); }
        }, SEGUNDOS_REFRESCO * 1000);

        if (formulario && campo) {
            formulario.addEventListener("submit", function (evento) {
                evento.preventDefault();
                var texto = campo.value.trim();
                if (texto === "") { return; }

                campo.disabled = true;
                peticionApi("/api/mensajes/" + encodeURIComponent(idContacto), { method: "POST", body: { texto: texto } })
                    .then(function () {
                        campo.value = "";
                        return cargar();
                    })
                    .catch(function (error) {
                        alert(error.message || "No se ha podido enviar el mensaje.");
                    })
                    .then(function () {
                        campo.disabled = false;
                        campo.focus();
                    });
            });
        }

        // Botón de la cámara: abre la videollamada de la próxima cita online con esta persona
        if (botonVideo) {
            botonVideo.addEventListener("click", function (evento) {
                evento.preventDefault();
                // La ventana se abre ya, al pulsar, para que el navegador no la bloquee
                var ventana = window.open("", "_blank");
                peticionApi("/api/videollamada/contacto/" + encodeURIComponent(idContacto))
                    .then(function (sala) {
                        if (ventana) { ventana.location.href = sala.url; } else { window.location.href = sala.url; }
                    })
                    .catch(function (error) {
                        if (ventana) { ventana.close(); }
                        alert(error.message || "No se ha podido abrir la videollamada.");
                    });
            });
        }
    }

    // ---------- Arranque ----------
    document.addEventListener("DOMContentLoaded", function () {
        var pagina = document.body.dataset.pagina;
        if (pagina === "mensajes") { paginaBandeja(); }
        else if (pagina === "chat") { paginaChat(); }
        else { actualizarContador(); }
    });

})();
