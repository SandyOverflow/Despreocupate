// Asistente de la zona del paciente.
// Añade un botón flotante en la pantalla y, al pulsarlo, abre un panel tipo chat.
// Las preguntas se envían al backend (POST /api/chatbot) y se pinta la respuesta.
// La conversación se guarda en sessionStorage para no perderla al cambiar de pantalla.

(function () {
    var URL_API = "/api/chatbot";
    var CLAVE = "despreocupate_asistente";
    var MAX_CARACTERES = 500;

    var SUGERENCIAS_INICIALES = [
        "¿Cómo reservo una cita?",
        "Quiero cancelar una cita",
        "¿Qué profesional necesito?",
        "¿Dónde veo mi historial?"
    ];

    var SALUDO = "¡Hola! Soy el asistente de DesPreocúpate+. Te ayudo con dudas sobre tus citas, " +
        "los pagos, los profesionales o tu historial. ¿Qué necesitas?";

    var botonAbrir, panel, lista, zonaSugerencias, formulario, campo;
    var esperando = false;

    // ---------- Guardar y recuperar la conversación ----------

    function leerConversacion() {
        try {
            var guardada = sessionStorage.getItem(CLAVE);
            return guardada ? JSON.parse(guardada) : [];
        } catch (e) {
            return [];
        }
    }

    function guardarConversacion(mensajes) {
        try {
            // Solo guardamos los últimos 40 mensajes
            sessionStorage.setItem(CLAVE, JSON.stringify(mensajes.slice(-40)));
        } catch (e) {
            // Si el navegador no deja guardar, la conversación vive solo en esta pantalla
        }
    }

    var conversacion = leerConversacion();

    // ---------- Crear el HTML del asistente ----------

    function icono(ruta) {
        return '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" ' +
            'stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
            ruta + '</svg>';
    }

    function crearAsistente() {
        botonAbrir = document.createElement("button");
        botonAbrir.type = "button";
        botonAbrir.className = "boton-asistente";
        botonAbrir.setAttribute("aria-label", "Abrir el asistente");
        botonAbrir.setAttribute("aria-expanded", "false");
        botonAbrir.innerHTML = icono('<path d="M21 11.5a8.4 8.4 0 0 1-9 8.4 8.6 8.6 0 0 1-3.8-.9L3 21l1.9-5.2A8.4 8.4 0 0 1 12 3a8.4 8.4 0 0 1 9 8.5z"/>' +
            '<line x1="8" y1="11" x2="8.01" y2="11"/><line x1="12" y1="11" x2="12.01" y2="11"/><line x1="16" y1="11" x2="16.01" y2="11"/>');

        panel = document.createElement("section");
        panel.className = "panel-asistente";
        panel.hidden = true;
        panel.setAttribute("role", "dialog");
        panel.setAttribute("aria-label", "Asistente de DesPreocúpate+");
        panel.innerHTML =
            '<header class="cabecera-asistente">' +
            '  <div>' +
            '    <h2>Asistente DesPreocúpate+</h2>' +
            '    <span>Respuestas automáticas a dudas frecuentes</span>' +
            '  </div>' +
            '  <button type="button" class="cerrar-asistente" aria-label="Cerrar el asistente">' +
            icono('<line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>') +
            '  </button>' +
            '</header>' +
            '<div class="mensajes-asistente" aria-live="polite"></div>' +
            '<div class="sugerencias-asistente"></div>' +
            '<form class="formulario-asistente">' +
            '  <label class="solo-lectores" for="pregunta-asistente">Escribe tu pregunta</label>' +
            '  <input type="text" id="pregunta-asistente" maxlength="' + MAX_CARACTERES + '" ' +
            '         placeholder="Escribe tu pregunta..." autocomplete="off">' +
            '  <button type="submit" class="enviar-asistente" aria-label="Enviar">' +
            icono('<line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>') +
            '  </button>' +
            '</form>' +
            '<p class="aviso-asistente">No sustituye a un profesional. Si es una urgencia, llama al 112.</p>';

        document.body.appendChild(botonAbrir);
        document.body.appendChild(panel);

        lista = panel.querySelector(".mensajes-asistente");
        zonaSugerencias = panel.querySelector(".sugerencias-asistente");
        formulario = panel.querySelector("form");
        campo = panel.querySelector("input");

        botonAbrir.addEventListener("click", abrir);
        panel.querySelector(".cerrar-asistente").addEventListener("click", cerrar);
        formulario.addEventListener("submit", function (evento) {
            evento.preventDefault();
            enviar(campo.value);
        });
        document.addEventListener("keydown", function (evento) {
            if (evento.key === "Escape" && !panel.hidden) {
                cerrar();
            }
        });
    }

    // ---------- Colocar el botón y el panel ----------

    // En el móvil la app ocupa toda la pantalla y el menú está abajo, así que el botón va
    // encima del menú. En el ordenador el menú está arriba (escritorio.css) y las pantallas
    // de acceso son una caja centrada: el botón va abajo a la derecha, dentro de la caja.
    function colocar() {
        var contenedor = document.querySelector(".contenedor-app");
        var menu = document.querySelector(".menu-inferior");
        if (!contenedor) {
            return;
        }
        var altoVentana = window.innerHeight;
        var caja = contenedor.getBoundingClientRect();
        var limiteAbajo = Math.min(caja.bottom, altoVentana);

        var menuAbajo = menu && menu.getBoundingClientRect().top > altoVentana / 2;
        var bordeBoton = menuAbajo ? Math.min(menu.getBoundingClientRect().top, altoVentana) : limiteAbajo;
        botonAbrir.style.bottom = (altoVentana - bordeBoton + 16) + "px";
        botonAbrir.style.right = (window.innerWidth - caja.right + 16) + "px";

        panel.style.bottom = (altoVentana - limiteAbajo) + "px";
        panel.style.height = Math.min(600, limiteAbajo - Math.max(caja.top, 0)) + "px";
    }

    // ---------- Abrir y cerrar ----------

    function abrir() {
        panel.hidden = false;
        botonAbrir.hidden = true;
        botonAbrir.setAttribute("aria-expanded", "true");

        // La primera vez saludamos
        if (conversacion.length === 0) {
            anadirMensaje({ autor: "asistente", texto: SALUDO, urgente: false });
            pintarSugerencias(SUGERENCIAS_INICIALES);
        }
        colocar();
        bajarDelTodo();
        campo.focus();
    }

    function cerrar() {
        panel.hidden = true;
        botonAbrir.hidden = false;
        botonAbrir.setAttribute("aria-expanded", "false");
        botonAbrir.focus();
    }

    // ---------- Pintar mensajes ----------

    function pintarBurbuja(mensaje) {
        var burbuja = document.createElement("div");
        burbuja.className = "burbuja";
        if (mensaje.autor === "usuario") {
            burbuja.classList.add("mia");
        }
        if (mensaje.urgente) {
            burbuja.classList.add("urgente");
        }
        var parrafo = document.createElement("p");
        // textContent para que nunca se interprete HTML escrito por el usuario
        parrafo.textContent = mensaje.texto;
        burbuja.appendChild(parrafo);
        lista.appendChild(burbuja);
        return burbuja;
    }

    function anadirMensaje(mensaje) {
        conversacion.push(mensaje);
        guardarConversacion(conversacion);
        pintarBurbuja(mensaje);
        bajarDelTodo();
    }

    function pintarSugerencias(sugerencias) {
        zonaSugerencias.innerHTML = "";
        (sugerencias || []).forEach(function (texto) {
            var boton = document.createElement("button");
            boton.type = "button";
            boton.className = "sugerencia";
            boton.textContent = texto;
            boton.addEventListener("click", function () {
                enviar(texto);
            });
            zonaSugerencias.appendChild(boton);
        });
    }

    function bajarDelTodo() {
        lista.scrollTop = lista.scrollHeight;
    }

    // ---------- Enviar la pregunta al backend ----------

    function enviar(texto) {
        texto = texto.trim();
        if (texto === "" || esperando) {
            return;
        }

        anadirMensaje({ autor: "usuario", texto: texto.slice(0, MAX_CARACTERES), urgente: false });
        campo.value = "";
        pintarSugerencias([]);
        esperando = true;

        var escribiendo = pintarBurbuja({ autor: "asistente", texto: "Escribiendo...", urgente: false });
        escribiendo.classList.add("escribiendo");
        bajarDelTodo();

        fetch(URL_API, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ texto: texto.slice(0, MAX_CARACTERES) })
        })
            .then(function (respuesta) {
                if (!respuesta.ok) {
                    throw new Error("Error " + respuesta.status);
                }
                return respuesta.json();
            })
            .then(function (datos) {
                escribiendo.remove();
                anadirMensaje({ autor: "asistente", texto: datos.texto, urgente: datos.urgente });
                pintarSugerencias(datos.sugerencias);
            })
            .catch(function () {
                // Por ejemplo, si se abre el HTML sin arrancar el backend
                escribiendo.remove();
                anadirMensaje({
                    autor: "asistente",
                    texto: "Ahora mismo no puedo responder. Inténtalo de nuevo en unos minutos.",
                    urgente: false
                });
            })
            .finally(function () {
                esperando = false;
                campo.focus();
            });
    }

    // ---------- Arranque ----------

    document.addEventListener("DOMContentLoaded", function () {
        crearAsistente();
        colocar();
        window.addEventListener("resize", colocar);
        window.addEventListener("scroll", colocar);
        // Si ya había conversación en esta sesión, la volvemos a pintar
        conversacion.forEach(pintarBurbuja);
    });
})();
