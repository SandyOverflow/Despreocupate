// Mensajes de DesPreocúpate+ (bandeja y chat), para paciente y profesional.
// Se sabe el rol por la carpeta de la página (/paciente/ o /profesional/).
// Intenta cargar y enviar datos a través de la API REST; si no está disponible,
// mantiene las conversaciones de ejemplo y el almacenamiento en el navegador.
//
// Va dentro de una función para no chocar con las variables de paciente.js,
// porque las pantallas del paciente cargan los dos archivos.
(function () {

    var API_BASE = "";

    function peticionApi(ruta, opciones) {
        var config = opciones || {};
        var headers = Object.assign(
            { "Accept": "application/json" },
            config.headers || {}
        );

        // Token de la sesión (lo guarda sesion.js al iniciar sesión)
        var token = null;
        try { token = localStorage.getItem("despreocupate_token"); } catch (e) { token = null; }
        if (token && !headers["Authorization"]) {
            headers["Authorization"] = "Bearer " + token;
        }

        var body = config.body;
        var esFormData = typeof FormData !== "undefined" && body instanceof FormData;
        if (body !== undefined && body !== null && !esFormData) {
            if (!headers["Content-Type"]) {
                headers["Content-Type"] = "application/json";
            }
            if (typeof body !== "string") {
                body = JSON.stringify(body);
            }
        }

        return fetch(API_BASE + ruta, {
            method: config.method || "GET",
            headers: headers,
            body: body,
            credentials: config.credentials || "same-origin"
        }).then(function (respuesta) {
            return respuesta.text().then(function (texto) {
                var datos = null;
                if (texto) {
                    try {
                        datos = JSON.parse(texto);
                    } catch (e) {
                        datos = texto;
                    }
                }

                if (!respuesta.ok) {
                    var mensajeError =
                        (datos && typeof datos === "object" && datos.message) ||
                        "Error en la petición (" + respuesta.status + ")";
                    var error = new Error(mensajeError);
                    error.status = respuesta.status;
                    error.datos = datos;
                    throw error;
                }

                return datos;
            });
        });
    }

    // ---------- Datos de ejemplo ----------
    // "yo: true" es un mensaje enviado por el usuario que está viendo la pantalla.
    var CONVERSACIONES = {
        paciente: [
            {
                id: "laura", nombre: "Laura Márquez", detalle: "Psicoterapia",
                cuando: "Hace 10 min", nuevo: true,
                mensajes: [
                    { yo: false, texto: "¡Hola! Quería confirmar tu cita del próximo día 10 de octubre, sería a las 10:00 AM.", hora: "09:00" },
                    { yo: true, texto: "¡Hola Laura! Sí, todo confirmado. Te diré si al final no puedo, pero te avisaré cuanto antes.", hora: "09:32" },
                    { yo: false, texto: "Con lo que sea avísame, si no te reagendo para cuando tengas más disponibilidad.", hora: "19:00" }
                ]
            },
            {
                id: "ricardo", nombre: "Ricardo Martín", detalle: "Entrenamiento",
                cuando: "Ayer", nuevo: true,
                mensajes: [
                    { yo: false, texto: "Recuerda revisar los vídeos que te mandé para la próxima sesión.", hora: "18:15" }
                ]
            },
            {
                id: "pedro", nombre: "Pedro Pérez", detalle: "Nutrición",
                cuando: "Hace 2 días", nuevo: true,
                mensajes: [
                    { yo: false, texto: "Ten en cuenta que tenemos que revisar la dieta la semana que viene.", hora: "12:40" }
                ]
            },
            {
                id: "paula", nombre: "Paula Lomano", detalle: "Fisioterapia",
                cuando: "Hace 3 días", nuevo: false,
                mensajes: [
                    { yo: false, texto: "Se ha cancelado la última sesión por problemas con la conexión. Te escribo para buscar otra hora.", hora: "10:05" },
                    { yo: true, texto: "Vale, sin problema. ¿Te viene bien el jueves?", hora: "10:20" }
                ]
            }
        ],
        profesional: [
            {
                id: "isabel", nombre: "Isabel Palacios", detalle: "Paciente",
                cuando: "Hace 15 min", nuevo: true,
                mensajes: [
                    { yo: false, texto: "Hola, doctor. ¿La sesión de hoy sigue siendo online?", hora: "10:45" }
                ]
            },
            {
                id: "andres", nombre: "Andrés Carmona", detalle: "Paciente",
                cuando: "Ayer", nuevo: true,
                mensajes: [
                    { yo: true, texto: "¿Qué tal te encuentras después de la sesión?", hora: "17:00" },
                    { yo: false, texto: "Muchas gracias por la sesión de ayer, me ha ayudado mucho.", hora: "17:30" }
                ]
            },
            {
                id: "manuela", nombre: "Manuela Herrera", detalle: "Paciente",
                cuando: "Hace 3 días", nuevo: false,
                mensajes: [
                    { yo: false, texto: "¿Podemos cambiar la cita del jueves a la semana que viene?", hora: "09:10" },
                    { yo: true, texto: "Claro, te la paso al martes a la misma hora.", hora: "09:30" }
                ]
            }
        ]
    };

    // ---------- Utilidades ----------
    function guardar(clave, valor) {
        try { localStorage.setItem(clave, JSON.stringify(valor)); } catch (e) { /* sin almacenamiento */ }
    }

    function leer(clave) {
        try {
            var texto = localStorage.getItem(clave);
            return texto ? JSON.parse(texto) : null;
        } catch (e) {
            return null;
        }
    }

    function crear(etiqueta, clase, texto) {
        var el = document.createElement(etiqueta);
        if (clase) { el.className = clase; }
        if (texto !== undefined) { el.textContent = texto; }
        return el;
    }

    function iniciales(nombre) {
        return (nombre || "").split(" ").slice(0, 2).map(function (p) { return p.charAt(0); }).join("");
    }

    function obtenerRol() {
        return window.location.pathname.indexOf("/profesional/") !== -1 ? "profesional" : "paciente";
    }

    function leidas(rol) {
        return leer("despreocupate_leidos_" + rol) || [];
    }

    function marcarLeida(rol, id) {
        var lista = leidas(rol);
        if (lista.indexOf(id) === -1) {
            lista.push(id);
            guardar("despreocupate_leidos_" + rol, lista);
        }
    }

    function estaSinLeer(rol, conversacion) {
        return Boolean(conversacion.nuevo) && leidas(rol).indexOf(conversacion.id) === -1;
    }

    function contarSinLeer(rol, listaConversaciones) {
        var origen = listaConversaciones || CONVERSACIONES[rol] || [];
        return origen.filter(function (c) { return estaSinLeer(rol, c); }).length;
    }

    function mensajesDe(rol, conversacion) {
        var base = Array.isArray(conversacion.mensajes) ? conversacion.mensajes : [];
        var escritos = leer("despreocupate_chat_" + rol + "_" + conversacion.id) || [];
        return base.concat(escritos);
    }

    function horaActual() {
        var ahora = new Date();
        return String(ahora.getHours()).padStart(2, "0") + ":" + String(ahora.getMinutes()).padStart(2, "0");
    }

    function actualizarContadores(rol, listaConversaciones) {
        var total = contarSinLeer(rol, listaConversaciones);
        document.querySelectorAll(".menu-inferior .insignia").forEach(function (insignia) {
            insignia.textContent = String(total);
            insignia.hidden = total === 0;
        });
        var contador = document.getElementById("contador-sin-leer");
        if (contador) { contador.textContent = String(total); }
    }

    // ---------- Bandeja de mensajes ----------
    function paginaBandeja(rol) {
        var aviso = document.getElementById("aviso-nuevos");
        var lista = document.getElementById("lista-conversaciones");
        if (!aviso || !lista) { return; }

        function renderizarBandeja(conversaciones) {
            var listaSegura = Array.isArray(conversaciones) ? conversaciones : [];
            var total = contarSinLeer(rol, listaSegura);

            aviso.textContent = "";
            if (total === 0) {
                aviso.textContent = "No tienes mensajes nuevos";
            } else {
                aviso.appendChild(document.createTextNode("Tienes "));
                aviso.appendChild(crear("strong", "", String(total)));
                aviso.appendChild(document.createTextNode(total === 1 ? " mensaje nuevo" : " mensajes nuevos"));
            }

            lista.textContent = "";
            listaSegura.forEach(function (c) {
                var mensajes = mensajesDe(rol, c);
                var ultimo = mensajes[mensajes.length - 1] || { yo: false, texto: "" };

                var enlace = crear("a", "conversacion");
                enlace.href = "chat.html?con=" + encodeURIComponent(c.id);
                if (estaSinLeer(rol, c)) { enlace.classList.add("sin-leer"); }

                var avatar = crear("div", "avatar-chat", iniciales(c.nombre));
                ponerFotoPersona(avatar, c.nombre);
                enlace.appendChild(avatar);

                var texto = crear("div", "texto-conversacion");
                var cabecera = crear("div", "cabecera-conversacion");
                cabecera.appendChild(crear("strong", "", c.nombre));
                cabecera.appendChild(crear("span", "cuando", c.cuando || ""));
                texto.appendChild(cabecera);
                texto.appendChild(crear("p", "ultimo-mensaje", (ultimo.yo ? "Tú: " : "") + ultimo.texto));
                enlace.appendChild(texto);

                lista.appendChild(enlace);
            });

            actualizarContadores(rol, listaSegura);
        }

        var conversacionesActivas = (CONVERSACIONES[rol] || []).slice();
        renderizarBandeja(conversacionesActivas);

        peticionApi("/api/" + rol + "/mensajes")
            .then(function (datosApi) {
                var listaApi = Array.isArray(datosApi)
                    ? datosApi
                    : (datosApi && (Array.isArray(datosApi.conversaciones) ? datosApi.conversaciones : datosApi.contenido));
                if (Array.isArray(listaApi) && listaApi.length > 0) {
                    conversacionesActivas = listaApi;
                    renderizarBandeja(conversacionesActivas);
                }
            })
            .catch(function (err) {
                console.warn("Usando conversaciones de ejemplo; API no disponible:", err.message);
            });
    }

    // ---------- Chat ----------
    function paginaChat(rol) {
        var id = new URLSearchParams(window.location.search).get("con");
        var baseLista = CONVERSACIONES[rol] || [];
        var conversacion = baseLista.filter(function (c) { return c.id === id; })[0];

        if (!conversacion) {
            window.location.href = "mensajes.html";
            return;
        }

        marcarLeida(rol, conversacion.id);
        actualizarContadores(rol);

        document.title = conversacion.nombre;
        var nombreEl = document.getElementById("chat-nombre");
        var detalleEl = document.getElementById("chat-detalle");
        var fotoEl = document.getElementById("chat-foto");
        if (nombreEl) { nombreEl.textContent = conversacion.nombre; }
        if (detalleEl) { detalleEl.textContent = conversacion.detalle || ""; }
        if (fotoEl) {
            fotoEl.textContent = iniciales(conversacion.nombre);
            ponerFotoPersona(fotoEl, conversacion.nombre);
        }

        var zona = document.getElementById("mensajes-chat");
        if (!zona) { return; }

        function pintarMensaje(m) {
            var burbuja = crear("div", m.yo ? "burbuja mia" : "burbuja");
            burbuja.appendChild(crear("p", "", m.texto));
            burbuja.appendChild(crear("span", "hora-mensaje", m.hora));
            zona.appendChild(burbuja);
        }

        function renderizarHistorial(mensajesBase) {
            zona.textContent = "";
            var tempConv = Object.assign({}, conversacion, { mensajes: mensajesBase || conversacion.mensajes || [] });
            mensajesDe(rol, tempConv).forEach(pintarMensaje);
            zona.scrollTop = zona.scrollHeight;
        }

        renderizarHistorial(conversacion.mensajes || []);

        peticionApi("/api/" + rol + "/mensajes/" + encodeURIComponent(conversacion.id))
            .then(function (datosApi) {
                var listaMensajes = Array.isArray(datosApi)
                    ? datosApi
                    : (datosApi && Array.isArray(datosApi.mensajes) ? datosApi.mensajes : null);
                if (Array.isArray(listaMensajes)) {
                    renderizarHistorial(listaMensajes);
                }
            })
            .catch(function (err) {
                console.warn("Usando historial local del chat; API no disponible:", err.message);
            });

        var formulario = document.getElementById("formulario-chat");
        var campo = document.getElementById("texto-mensaje");
        if (formulario && campo) {
            formulario.addEventListener("submit", function (evento) {
                evento.preventDefault();
                var texto = campo.value.trim();
                if (texto === "") { return; }

                var nuevo = { yo: true, texto: texto, hora: horaActual() };
                var clave = "despreocupate_chat_" + rol + "_" + conversacion.id;
                var escritos = leer(clave) || [];
                escritos.push(nuevo);
                guardar(clave, escritos);

                pintarMensaje(nuevo);
                campo.value = "";
                zona.scrollTop = zona.scrollHeight;

                peticionApi("/api/" + rol + "/mensajes/" + encodeURIComponent(conversacion.id), {
                    method: "POST",
                    body: nuevo
                }).catch(function (err) {
                    console.warn("Mensaje guardado en local; pendiente de sincronizar con API:", err.message);
                });
            });
        }
    }

    // ---------- Arranque ----------
    document.addEventListener("DOMContentLoaded", function () {
        var rol = obtenerRol();
        var pagina = document.body.dataset.pagina;
        if (pagina === "mensajes") { paginaBandeja(rol); }
        if (pagina === "chat") { paginaChat(rol); }
        actualizarContadores(rol);
    });

})();