// Pantalla "Mi perfil" de DesPreocúpate+ (paciente y profesional).
// La foto y la opción de notificaciones se guardan en el navegador.
// Intenta cargar los datos personales desde el backend y mantiene los datos
// visibles en el HTML como respaldo si la API no está disponible.
(function () {

    var API_BASE = "";
    var rol = window.location.pathname.indexOf("/profesional/") !== -1 ? "profesional" : "paciente";
    var CLAVE_FOTO = "despreocupate_foto_" + rol;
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

    function ponerFoto(datos) {
        var foto = document.getElementById("foto-perfil");
        if (!foto) { return; }
        foto.style.backgroundImage = "url(" + datos + ")";
        foto.classList.add("con-foto");
        foto.textContent = "";
    }

    // La imagen se reduce a 200 px para que quepa en el almacenamiento del navegador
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
                var lado = 200;
                var lienzo = document.createElement("canvas");
                lienzo.width = lado;
                lienzo.height = lado;

                // Recorte cuadrado desde el centro de la imagen
                var minimo = Math.min(imagen.width, imagen.height);
                var x = (imagen.width - minimo) / 2;
                var y = (imagen.height - minimo) / 2;
                lienzo.getContext("2d").drawImage(imagen, x, y, minimo, minimo, 0, 0, lado, lado);

                var datos = lienzo.toDataURL("image/jpeg", 0.8);
                ponerFoto(datos);
                if (aviso) {
                    aviso.textContent = guardar(CLAVE_FOTO, datos)
                        ? "Foto actualizada."
                        : "La foto se ve ahora, pero no se ha podido guardar.";
                }
            };
            imagen.src = lector.result;
        };
        lector.readAsDataURL(archivo);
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
        var nombreCompleto = (String(perfil.nombre || "") + " " + apellidos).trim();

        // Arriba se pone el nombre y el primer apellido
        actualizarTextoSiExiste("perfil-nombre", (String(perfil.nombre || "") + " " + apellidos.split(" ")[0]).trim());
        if (!leer(CLAVE_FOTO) && nombreCompleto) {
            ponerFotoPersona(document.getElementById("foto-perfil"), nombreCompleto);
        }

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

        if (perfil.notaMedia !== undefined && perfil.totalResenas !== undefined) {
            var notaFormateada = String(perfil.notaMedia).replace(".", ",");
            actualizarTextoSiExiste("perfil-nota-resumen", notaFormateada + " de media · " + perfil.totalResenas + " reseñas");
        }
    }

    document.addEventListener("DOMContentLoaded", function () {
        // Si no hay foto subida, la ilustración se pone al cargar el nombre desde la API
        var fotoGuardada = leer(CLAVE_FOTO);
        if (fotoGuardada) {
            ponerFoto(fotoGuardada);
        }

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

        // Opciones que dependen del servidor
        document.querySelectorAll(".opcion-pendiente").forEach(function (boton) {
            boton.addEventListener("click", function () {
                if (aviso) {
                    aviso.textContent =
                        boton.textContent + ": estará disponible cuando esté conectado el backend.";
                }
            });
        });

        // Carga los datos personales del usuario que ha iniciado sesión
        peticionApi("/api/" + rol + "/perfil")
            .then(function (datosApi) {
                aplicarDatosPerfil(datosApi);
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