// Pantalla "Mi perfil" de DesPreocúpate+ (paciente y profesional).
// Los datos personales, la foto, la contraseña y los pagos van contra la API.
// Solo la opción de notificaciones se guarda en el navegador (es una preferencia de cada dispositivo).
(function () {

    var API_BASE = "";
    var rol = window.location.pathname.indexOf("/profesional/") !== -1 ? "profesional" : "paciente";
    var CLAVE_NOTIFICACIONES = "despreocupate_notificaciones_" + rol;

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
                        (datos && typeof datos === "object" && (datos.error || datos.message)) ||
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

    function guardar(clave, valor) {
        try {
            localStorage.setItem(clave, valor);
            return true;
        } catch (e) {
            return false;
        }
    }

    function leer(clave) {
        try { return localStorage.getItem(clave); } catch (e) { return null; }
    }

    var cuenta = null;          // { idUsuario, conFoto } de /api/cuenta
    var nombreCompleto = "";

    function ponerFoto(datos) {
        var foto = document.getElementById("foto-perfil");
        if (!foto) { return; }
        foto.style.backgroundImage = "url(" + datos + ")";
        foto.style.backgroundSize = "cover";
        foto.style.backgroundPosition = "center";
        foto.classList.add("con-foto");
        foto.textContent = "";
    }

    // Foto subida si la hay; si no, la ilustración que le toca por su nombre
    function pintarFotoPerfil() {
        var foto = document.getElementById("foto-perfil");
        if (!foto || !cuenta) { return; }
        ponerFotoPersona(foto, nombreCompleto, cuenta);
        var quitar = document.getElementById("quitar-foto");
        if (quitar) { quitar.hidden = !cuenta.conFoto; }
    }

    // La imagen se recorta en cuadrado y se reduce a 400 px antes de enviarla al servidor
    function cambiarFoto(archivo) {
        var aviso = document.getElementById("aviso-perfil");
        if (!archivo.type.startsWith("image/")) {
            if (aviso) { aviso.textContent = "El archivo tiene que ser una imagen."; }
            return;
        }

        var lector = new FileReader();
        lector.onload = function () {
            var imagen = new Image();
            imagen.onload = function () {
                var lado = 400;
                var lienzo = document.createElement("canvas");
                lienzo.width = lado;
                lienzo.height = lado;

                // Recorte cuadrado desde el centro de la imagen
                var minimo = Math.min(imagen.width, imagen.height);
                var x = (imagen.width - minimo) / 2;
                var y = (imagen.height - minimo) / 2;
                lienzo.getContext("2d").drawImage(imagen, x, y, minimo, minimo, 0, 0, lado, lado);

                var datos = lienzo.toDataURL("image/jpeg", 0.85);
                if (aviso) { aviso.textContent = "Subiendo la foto…"; }
                peticionApi("/api/cuenta/foto", { method: "PUT", body: { imagen: datos } })
                    .then(function () {
                        ponerFoto(datos);
                        if (cuenta) { cuenta.conFoto = true; }
                        var quitar = document.getElementById("quitar-foto");
                        if (quitar) { quitar.hidden = false; }
                        if (aviso) { aviso.textContent = "Foto actualizada."; }
                    })
                    .catch(function (error) {
                        if (aviso) { aviso.textContent = error.message || "No se ha podido guardar la foto."; }
                    });
            };
            imagen.onerror = function () {
                if (aviso) { aviso.textContent = "No se ha podido leer la imagen."; }
            };
            imagen.src = lector.result;
        };
        lector.readAsDataURL(archivo);
    }

    function quitarFoto() {
        var aviso = document.getElementById("aviso-perfil");
        peticionApi("/api/cuenta/foto", { method: "DELETE" })
            .then(function () {
                if (cuenta) { cuenta.conFoto = false; }
                pintarFotoPerfil();
                if (aviso) { aviso.textContent = "Foto eliminada."; }
            })
            .catch(function (error) {
                if (aviso) { aviso.textContent = error.message || "No se ha podido quitar la foto."; }
            });
    }

    // ---------- Ajustes: abrir y cerrar cada panel ----------
    function prepararPanel(idBoton, alAbrir) {
        var boton = document.getElementById(idBoton);
        if (!boton) { return; }
        var panel = document.getElementById(boton.getAttribute("aria-controls"));
        var cargado = false;
        boton.addEventListener("click", function () {
            var abrir = panel.hidden;
            panel.hidden = !abrir;
            boton.setAttribute("aria-expanded", abrir ? "true" : "false");
            if (abrir && alAbrir && !cargado) {
                cargado = true;
                alAbrir();
            }
        });
    }

    // ---------- Cambiar contraseña ----------
    function prepararContrasena() {
        var formulario = document.getElementById("panel-contrasena");
        if (!formulario) { return; }
        var aviso = document.getElementById("aviso-contrasena");

        formulario.addEventListener("submit", function (evento) {
            evento.preventDefault();
            var actual = document.getElementById("contrasena-actual").value;
            var nueva = document.getElementById("contrasena-nueva").value;
            var repetida = document.getElementById("contrasena-repetir").value;

            if (!actual || !nueva) {
                aviso.textContent = "Rellena la contraseña actual y la nueva.";
                return;
            }
            if (nueva.length < 6) {
                aviso.textContent = "La nueva contraseña debe tener al menos 6 caracteres.";
                return;
            }
            if (nueva !== repetida) {
                aviso.textContent = "Las dos contraseñas nuevas no coinciden.";
                return;
            }

            peticionApi("/api/cuenta/contrasena", { method: "PUT", body: { actual: actual, nueva: nueva } })
                .then(function () {
                    formulario.reset();
                    aviso.textContent = "Contraseña cambiada. La próxima vez que entres usa la nueva.";
                })
                .catch(function (error) {
                    aviso.textContent = error.message || "No se ha podido cambiar la contraseña.";
                });
        });
    }

    // ---------- Pagos (paciente) o cobros (profesional) ----------
    function cargarPagos() {
        var lista = document.getElementById("lista-pagos");
        var total = document.getElementById("total-pagos");
        if (!lista) { return; }
        lista.textContent = "";
        lista.appendChild(crearElemento("li", "texto-vacio", "Cargando…"));

        peticionApi("/api/cuenta/pagos")
            .then(function (datos) {
                lista.textContent = "";
                var pagos = datos.pagos || [];
                if (pagos.length === 0) {
                    lista.appendChild(crearElemento("li", "texto-vacio",
                        rol === "paciente" ? "Todavía no has pagado ninguna cita." : "Todavía no has cobrado ninguna cita."));
                    return;
                }
                total.textContent = (rol === "paciente" ? "Total pagado: " : "Total cobrado: ") + formatearEuros(datos.total);

                pagos.forEach(function (p) {
                    var fila = crearElemento("li", "fila-pago");
                    var texto = crearElemento("div");
                    texto.appendChild(crearElemento("strong", "", p.persona));
                    texto.appendChild(crearElemento("span", "",
                        (p.fechaCita ? "Cita del " + formatearFecha(p.fechaCita) : "") +
                        (p.estado === "reembolsado" ? " · Devuelto" : "")));
                    fila.appendChild(texto);
                    fila.appendChild(crearElemento("span", "importe-pago" + (p.estado === "reembolsado" ? " devuelto" : ""),
                        formatearEuros(p.importe)));
                    lista.appendChild(fila);
                });
            })
            .catch(function (error) {
                lista.textContent = "";
                lista.appendChild(crearElemento("li", "texto-vacio", error.message || "No se han podido cargar los pagos."));
            });
    }

    function crearElemento(etiqueta, clase, texto) {
        var el = document.createElement(etiqueta);
        if (clase) { el.className = clase; }
        if (texto !== undefined) { el.textContent = texto; }
        return el;
    }

    // 50 -> "50,00 €"
    function formatearEuros(cantidad) {
        return Number(cantidad || 0).toLocaleString("es-ES", { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + " €";
    }

    // ---------- Valoraciones del profesional (estrellas de la cabecera) ----------
    function cargarNotaProfesional() {
        var estrellas = document.getElementById("perfil-estrellas");
        var resumen = document.getElementById("perfil-nota-resumen");
        if (!estrellas || !resumen) { return; }

        peticionApi("/api/valoraciones/recibidas")
            .then(function (datos) {
                if (!datos.total) {
                    resumen.textContent = "Todavía no tienes valoraciones";
                    return;
                }
                var media = Number(datos.media);
                var llenas = Math.round(media);
                estrellas.textContent = "★★★★★".slice(0, llenas) + "☆☆☆☆☆".slice(0, 5 - llenas);
                estrellas.setAttribute("aria-label", "Valoración media: " + String(datos.media).replace(".", ",") + " de 5");
                estrellas.hidden = false;
                resumen.textContent = String(datos.media).replace(".", ",") + " de media · " + datos.total +
                    (datos.total === 1 ? " valoración" : " valoraciones");
            })
            .catch(function () { resumen.textContent = ""; });
    }

    // Escribe un dato del perfil; si viene vacío se indica en lugar de dejar el del HTML
    function ponerDato(id, valor) {
        var el = document.getElementById(id);
        if (!el) { return; }
        var texto = (valor === undefined || valor === null) ? "" : String(valor).trim();
        el.textContent = texto !== "" ? texto : "Sin indicar";
    }

    // "1995-03-14" -> "14/03/1995"
    function formatearFecha(fecha) {
        if (!fecha) { return ""; }
        var partes = String(fecha).split("-");
        return partes.length === 3 ? partes[2] + "/" + partes[1] + "/" + partes[0] : String(fecha);
    }

    // "600123456" -> "600 123 456"
    function formatearTelefono(telefono) {
        var numeros = String(telefono || "").replace(/\s/g, "");
        return /^\d{9}$/.test(numeros) ? numeros.replace(/(\d{3})(\d{3})(\d{3})/, "$1 $2 $3") : numeros;
    }

    // La tarjeta sanitaria se enseña en grupos de 4 para que se lea mejor
    function formatearTarjeta(tarjeta) {
        var texto = String(tarjeta || "").replace(/\s/g, "");
        return texto.replace(/(.{4})(?=.)/g, "$1 ");
    }

    function actualizarTextoSiExiste(id, valor) {
        var el = document.getElementById(id);
        if (el && valor !== undefined && valor !== null && String(valor).trim() !== "") {
            el.textContent = String(valor);
        }
    }

    function aplicarDatosPerfil(datos) {
        if (!datos || typeof datos !== "object") { return; }
        var perfil = datos.perfil && typeof datos.perfil === "object" ? datos.perfil : datos;
        var apellidos = perfil.apellidos ? String(perfil.apellidos).trim() : "";
        nombreCompleto = (String(perfil.nombre || "") + " " + apellidos).trim();

        // Arriba se pone el nombre y el primer apellido
        actualizarTextoSiExiste("perfil-nombre", (String(perfil.nombre || "") + " " + apellidos.split(" ")[0]).trim());
        pintarFotoPerfil();

        // Datos comunes a los dos roles
        ponerDato("dato-nombre", nombreCompleto);
        ponerDato("dato-correo", perfil.correo || perfil.email);
        ponerDato("dato-telefono", formatearTelefono(perfil.telefono));

        // Datos del paciente
        ponerDato("dato-nacimiento", formatearFecha(perfil.fechaNacimiento));
        ponerDato("dato-tarjeta", formatearTarjeta(perfil.tarjetaSanitaria));
        ponerDato("dato-cp", perfil.codigoPostal);

        // Datos del profesional
        ponerDato("dato-especialidad", perfil.especialidad);
        ponerDato("dato-colegiado", perfil.colegiado || perfil.numeroColegiado);
        ponerDato("dato-ciudad", perfil.ciudad);

    }

    document.addEventListener("DOMContentLoaded", function () {
        var inputFoto = document.getElementById("archivo-foto");
        if (inputFoto) {
            inputFoto.addEventListener("change", function () {
                if (this.files.length > 0) { cambiarFoto(this.files[0]); }
            });
        }

        // Interruptor de notificaciones (activadas por defecto)
        var notificaciones = document.getElementById("notificaciones");
        var aviso = document.getElementById("aviso-perfil");
        if (notificaciones) {
            notificaciones.checked = leer(CLAVE_NOTIFICACIONES) !== "no";
            notificaciones.addEventListener("change", function () {
                guardar(CLAVE_NOTIFICACIONES, this.checked ? "si" : "no");
                if (aviso) {
                    aviso.textContent = this.checked
                        ? "Notificaciones activadas."
                        : "Notificaciones desactivadas.";
                }
            });
        }

        var botonQuitar = document.getElementById("quitar-foto");
        if (botonQuitar) {
            botonQuitar.addEventListener("click", quitarFoto);
        }

        // Ajustes de cuenta
        prepararPanel("btn-cambiar-contrasena");
        prepararContrasena();
        prepararPanel("btn-pagos", cargarPagos);

        // Carga los datos de la cuenta (si tiene foto) y los datos personales del usuario
        Promise.all([peticionApi("/api/cuenta"), peticionApi("/api/" + rol + "/perfil")])
            .then(function (respuestas) {
                cuenta = respuestas[0];
                aplicarDatosPerfil(respuestas[1]);
                if (rol === "profesional") { cargarNotaProfesional(); }
            })
            .catch(function (err) {
                console.warn("No se han podido cargar los datos del perfil:", err.message);
                actualizarTextoSiExiste("perfil-nombre", "Mi cuenta");
                if (aviso) {
                    aviso.textContent = err.status === 401 || err.status === 403
                        ? "Tu sesión ha caducado. Vuelve a iniciar sesión para ver tus datos."
                        : "No se han podido cargar tus datos. Inténtalo de nuevo más tarde.";
                }
            });
    });

})();