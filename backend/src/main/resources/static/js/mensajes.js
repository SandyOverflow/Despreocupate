// Mensajes de DesPreocúpate+ (bandeja y chat), para paciente y profesional.
// Se sabe el rol por la carpeta de la página (/paciente/ o /profesional/).
// De momento es una maqueta: las conversaciones están escritas aquí y lo que se
// escribe y lo que se ha leído se guarda en el navegador. Cuando exista el backend
// se sustituirá por llamadas a la API (tabla mensaje).
//
// Va dentro de una función para no chocar con las variables de paciente.js,
// porque las pantallas del paciente cargan los dos archivos.
(function () {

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
        return nombre.split(" ").slice(0, 2).map(function (p) { return p.charAt(0); }).join("");
    }

    function obtenerRol() {
        return window.location.pathname.indexOf("/profesional/") !== -1 ? "profesional" : "paciente";
    }

    // Conversaciones ya abiertas (para saber cuáles siguen sin leer)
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
        return conversacion.nuevo && leidas(rol).indexOf(conversacion.id) === -1;
    }

    function contarSinLeer(rol) {
        return CONVERSACIONES[rol].filter(function (c) { return estaSinLeer(rol, c); }).length;
    }

    // Mensajes de la conversación: los de ejemplo más los que haya escrito el usuario
    function mensajesDe(rol, conversacion) {
        var escritos = leer("despreocupate_chat_" + rol + "_" + conversacion.id) || [];
        return conversacion.mensajes.concat(escritos);
    }

    function horaActual() {
        var ahora = new Date();
        return String(ahora.getHours()).padStart(2, "0") + ":" + String(ahora.getMinutes()).padStart(2, "0");
    }

    // Número rojo del menú inferior (y "Mensajes sin leer" en el inicio del profesional)
    function actualizarContadores(rol) {
        var total = contarSinLeer(rol);
        document.querySelectorAll(".menu-inferior .insignia").forEach(function (insignia) {
            insignia.textContent = total;
            insignia.hidden = total === 0;
        });
        var contador = document.getElementById("contador-sin-leer");
        if (contador) { contador.textContent = total; }
    }

    // ---------- Bandeja de mensajes ----------
    function paginaBandeja(rol) {
        var total = contarSinLeer(rol);
        var aviso = document.getElementById("aviso-nuevos");
        aviso.textContent = "";
        if (total === 0) {
            aviso.textContent = "No tienes mensajes nuevos";
        } else {
            aviso.appendChild(document.createTextNode("Tienes "));
            aviso.appendChild(crear("strong", "", String(total)));
            aviso.appendChild(document.createTextNode(total === 1 ? " mensaje nuevo" : " mensajes nuevos"));
        }

        var lista = document.getElementById("lista-conversaciones");
        CONVERSACIONES[rol].forEach(function (c) {
            var mensajes = mensajesDe(rol, c);
            var ultimo = mensajes[mensajes.length - 1];

            var enlace = crear("a", "conversacion");
            enlace.href = "chat.html?con=" + c.id;
            if (estaSinLeer(rol, c)) { enlace.classList.add("sin-leer"); }

            enlace.appendChild(crear("div", "avatar-chat", iniciales(c.nombre)));

            var texto = crear("div", "texto-conversacion");
            var cabecera = crear("div", "cabecera-conversacion");
            cabecera.appendChild(crear("strong", "", c.nombre));
            cabecera.appendChild(crear("span", "cuando", c.cuando));
            texto.appendChild(cabecera);
            texto.appendChild(crear("p", "ultimo-mensaje", (ultimo.yo ? "Tú: " : "") + ultimo.texto));
            enlace.appendChild(texto);

            lista.appendChild(enlace);
        });
    }

    // ---------- Chat ----------
    function paginaChat(rol) {
        var id = new URLSearchParams(window.location.search).get("con");
        var conversacion = CONVERSACIONES[rol].filter(function (c) { return c.id === id; })[0];
        if (!conversacion) {
            window.location.href = "mensajes.html";
            return;
        }

        marcarLeida(rol, conversacion.id);
        actualizarContadores(rol);

        document.title = conversacion.nombre;
        document.getElementById("chat-nombre").textContent = conversacion.nombre;
        document.getElementById("chat-detalle").textContent = conversacion.detalle;
        document.getElementById("chat-foto").textContent = iniciales(conversacion.nombre);

        var zona = document.getElementById("mensajes-chat");

        function pintarMensaje(m) {
            var burbuja = crear("div", m.yo ? "burbuja mia" : "burbuja");
            burbuja.appendChild(crear("p", "", m.texto));
            burbuja.appendChild(crear("span", "hora-mensaje", m.hora));
            zona.appendChild(burbuja);
        }

        mensajesDe(rol, conversacion).forEach(pintarMensaje);
        zona.scrollTop = zona.scrollHeight;

        var formulario = document.getElementById("formulario-chat");
        var campo = document.getElementById("texto-mensaje");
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
        });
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
