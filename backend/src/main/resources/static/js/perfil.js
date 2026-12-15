// Mi perfil (paciente y profesional)
// Todo va contra la API menos las notificaciones, que se guardan en el navegador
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

        // Token de la sesión (de sesion.js)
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

    // Foto subida o ilustración por nombre
    function pintarFotoPerfil() {
        var foto = document.getElementById("foto-perfil");
        if (!foto || !cuenta) { return; }
        ponerFotoPersona(foto, nombreCompleto, cuenta);
        var quitar = document.getElementById("quitar-foto");
        if (quitar) { quitar.hidden = !cuenta.conFoto; }
    }

    // Recortar en cuadrado y reducir a 400 px antes de subir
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

                // Recorte cuadrado centrado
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

    // Ajustes: abrir y cerrar paneles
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

    // Cambiar contraseña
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

    // Editar datos personales
    function valorDe(id) {
        var campo = document.getElementById(id);
        return campo ? campo.value.trim() : "";
    }

    function ponerValor(id, valor) {
        var campo = document.getElementById(id);
        if (campo) { campo.value = (valor === null || valor === undefined) ? "" : String(valor); }
    }

    // Formularios con lo que hay guardado
    function rellenarFormularios(perfil) {
        ponerValor("editar-nombre", perfil.nombre);
        ponerValor("editar-apellidos", perfil.apellidos);
        ponerValor("editar-correo", perfil.email);
        ponerValor("editar-telefono", perfil.telefono);
        ponerValor("editar-nacimiento", perfil.fechaNacimiento);
        ponerValor("editar-tarjeta", perfil.tarjetaSanitaria);
        ponerValor("editar-cp", perfil.codigoPostal);
        ponerValor("editar-ciudad", perfil.ciudad);

        // Si hay un cambio pendiente se ve lo que se ha enviado
        var datosProfesionales = perfil.cambioPendiente || perfil;
        ponerValor("editar-especialidad", datosProfesionales.especialidad);
        ponerValor("editar-titulacion", datosProfesionales.titulacion);
        ponerValor("editar-colegiado", datosProfesionales.numeroColegiado);
        ponerValor("editar-experiencia", datosProfesionales.anyosExperiencia);
    }

    // El nombre del usuario guardado en el navegador también se actualiza
    function actualizarUsuarioGuardado(perfil) {
        try {
            var usuario = JSON.parse(localStorage.getItem("despreocupate_usuario") || "null");
            if (!usuario) { return; }
            usuario.nombre = perfil.nombre;
            usuario.apellidos = perfil.apellidos;
            usuario.email = perfil.email;
            localStorage.setItem("despreocupate_usuario", JSON.stringify(usuario));
        } catch (e) { /* no pasa nada si no se puede */ }
    }

    function prepararDatosPersonales() {
        var formulario = document.getElementById("panel-datos-personales");
        if (!formulario) { return; }
        var aviso = document.getElementById("aviso-datos-personales");

        formulario.addEventListener("submit", function (evento) {
            evento.preventDefault();
            var datos = {
                nombre: valorDe("editar-nombre"),
                apellidos: valorDe("editar-apellidos"),
                email: valorDe("editar-correo"),
                telefono: valorDe("editar-telefono")
            };

            if (!datos.nombre || !datos.apellidos || !datos.email) {
                aviso.textContent = "El nombre, los apellidos y el correo son obligatorios.";
                return;
            }
            if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(datos.email)) {
                aviso.textContent = "Escribe un correo electrónico válido.";
                return;
            }

            if (rol === "paciente") {
                datos.fechaNacimiento = valorDe("editar-nacimiento") || null;
                datos.tarjetaSanitaria = valorDe("editar-tarjeta");
                datos.codigoPostal = valorDe("editar-cp");
                datos.ciudad = valorDe("editar-ciudad");
                if (datos.codigoPostal && !/^\d{5}$/.test(datos.codigoPostal)) {
                    aviso.textContent = "El código postal tiene que tener 5 números.";
                    return;
                }
            } else {
                datos.ciudad = valorDe("editar-ciudad");
            }

            var boton = formulario.querySelector("button[type=submit]");
            boton.disabled = true;
            peticionApi("/api/" + rol + "/perfil", { method: "PUT", body: datos })
                .then(function (perfil) {
                    aplicarDatosPerfil(perfil);
                    actualizarUsuarioGuardado(perfil);
                    aviso.textContent = "Datos guardados.";
                })
                .catch(function (error) {
                    aviso.textContent = error.message || "No se han podido guardar los datos.";
                })
                .finally(function () { boton.disabled = false; });
        });
    }

    // Cambiar datos profesionales: se envían al admin para que los revise
    function prepararDatosProfesionales() {
        var formulario = document.getElementById("panel-datos-profesionales");
        if (!formulario) { return; }
        var aviso = document.getElementById("aviso-datos-profesionales");
        var retirar = document.getElementById("retirar-cambio");

        formulario.addEventListener("submit", function (evento) {
            evento.preventDefault();
            var experiencia = valorDe("editar-experiencia");
            var datos = {
                especialidad: valorDe("editar-especialidad"),
                titulacion: valorDe("editar-titulacion"),
                numeroColegiado: valorDe("editar-colegiado"),
                anyosExperiencia: experiencia === "" ? null : Number(experiencia)
            };

            if (!datos.especialidad || !datos.titulacion || datos.anyosExperiencia === null) {
                aviso.textContent = "La especialidad, la titulación y los años de experiencia son obligatorios.";
                return;
            }
            if (!Number.isInteger(datos.anyosExperiencia) || datos.anyosExperiencia < 0 || datos.anyosExperiencia > 60) {
                aviso.textContent = "Los años de experiencia deben estar entre 0 y 60.";
                return;
            }

            var boton = formulario.querySelector("button[type=submit]");
            boton.disabled = true;
            peticionApi("/api/profesional/perfil/cambio", { method: "POST", body: datos })
                .then(function (perfil) {
                    aplicarDatosPerfil(perfil);
                    aviso.textContent = "Cambio enviado. Cuando el administrador lo revise verás el resultado aquí.";
                })
                .catch(function (error) {
                    aviso.textContent = error.message || "No se ha podido enviar el cambio.";
                })
                .finally(function () { boton.disabled = false; });
        });

        if (retirar) {
            retirar.addEventListener("click", function () {
                retirar.disabled = true;
                peticionApi("/api/profesional/perfil/cambio", { method: "DELETE" })
                    .then(function (perfil) {
                        aplicarDatosPerfil(perfil);
                        aviso.textContent = "Solicitud retirada. Siguen tus datos de antes.";
                    })
                    .catch(function (error) {
                        aviso.textContent = error.message || "No se ha podido retirar la solicitud.";
                    })
                    .finally(function () { retirar.disabled = false; });
            });
        }
    }

    // Aviso bajo los datos profesionales: pendiente de revisar o rechazado
    function pintarEstadoCambio(perfil) {
        var estado = document.getElementById("estado-cambio");
        var retirar = document.getElementById("retirar-cambio");
        if (!estado) { return; }
        var cambio = perfil.cambioPendiente;
        estado.textContent = "";
        estado.className = "estado-cambio";

        if (cambio) {
            estado.classList.add("pendiente");
            estado.appendChild(crearElemento("strong", "", "Cambio pendiente de revisar" +
                (cambio.fechaSolicitud ? " (enviado el " + formatearFecha(cambio.fechaSolicitud) + ")" : "")));
            estado.appendChild(document.createTextNode(
                cambio.especialidad + " · " + cambio.titulacion +
                " · Colegiado: " + (cambio.numeroColegiado || "sin indicar") +
                " · " + cambio.anyosExperiencia + " años de experiencia"));
            estado.hidden = false;
        } else if (perfil.motivoRechazoCambio) {
            estado.classList.add("rechazado");
            estado.appendChild(crearElemento("strong", "", "El administrador rechazó tu último cambio"));
            estado.appendChild(document.createTextNode(perfil.motivoRechazoCambio));
            estado.hidden = false;
        } else {
            estado.hidden = true;
        }
        if (retirar) { retirar.hidden = !cambio; }
    }

    // Pagos (paciente) o cobros (profesional)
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

    // Formato de dinero: 50,00 €
    function formatearEuros(cantidad) {
        return Number(cantidad || 0).toLocaleString("es-ES", { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + " €";
    }

    // Valoraciones del profesional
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

    // Si el dato viene vacío se indica
    function ponerDato(id, valor) {
        var el = document.getElementById(id);
        if (!el) { return; }
        var texto = (valor === undefined || valor === null) ? "" : String(valor).trim();
        el.textContent = texto !== "" ? texto : "Sin indicar";
    }

    // Fecha en formato dd/mm/aaaa
    function formatearFecha(fecha) {
        if (!fecha) { return ""; }
        var partes = String(fecha).split("-");
        return partes.length === 3 ? partes[2] + "/" + partes[1] + "/" + partes[0] : String(fecha);
    }

    // Teléfono en grupos de 3
    function formatearTelefono(telefono) {
        var numeros = String(telefono || "").replace(/\s/g, "");
        return /^\d{9}$/.test(numeros) ? numeros.replace(/(\d{3})(\d{3})(\d{3})/, "$1 $2 $3") : numeros;
    }

    // Tarjeta sanitaria en grupos de 4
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

        // Nombre y primer apellido arriba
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
        ponerDato("dato-titulacion", perfil.titulacion);
        ponerDato("dato-experiencia", perfil.anyosExperiencia === undefined || perfil.anyosExperiencia === null
            ? "" : perfil.anyosExperiencia + (perfil.anyosExperiencia === 1 ? " año" : " años"));

        rellenarFormularios(perfil);
        if (rol === "profesional") { pintarEstadoCambio(perfil); }
    }

    document.addEventListener("DOMContentLoaded", function () {
        var inputFoto = document.getElementById("archivo-foto");
        if (inputFoto) {
            inputFoto.addEventListener("change", function () {
                if (this.files.length > 0) { cambiarFoto(this.files[0]); }
            });
        }

        // Notificaciones (activadas por defecto)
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
        prepararPanel("btn-datos-personales");
        prepararDatosPersonales();
        prepararPanel("btn-datos-profesionales");
        prepararDatosProfesionales();
        prepararPanel("btn-cambiar-contrasena");
        prepararContrasena();
        prepararPanel("btn-pagos", cargarPagos);

        // Cargar cuenta y datos personales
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