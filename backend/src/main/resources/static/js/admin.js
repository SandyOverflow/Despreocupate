// Panel de administración: verificar, cancelar y revisar cambios de profesionales
// Usa exigirRol, apiFetch y cerrarSesion de sesion.js

(function () {
    var aviso, listaCambios, listaPendientes, listaVerificados, listaCancelados;
    var MAXIMO_MOTIVO = 1000; // igual que en AdminService

    function texto(valor, porDefecto) {
        return (valor === null || valor === undefined || valor === "") ? porDefecto : String(valor);
    }

    // Línea "Etiqueta: valor" de la tarjeta
    function anadirDato(lista, etiqueta, valor) {
        var termino = document.createElement("dt");
        termino.textContent = etiqueta;
        var definicion = document.createElement("dd");
        definicion.textContent = valor;
        lista.appendChild(termino);
        lista.appendChild(definicion);
    }

    function crearTarjeta(profesional) {
        var tarjeta = document.createElement("article");
        tarjeta.className = "tarjeta-blanca tarjeta-admin";

        var cabecera = document.createElement("div");
        cabecera.className = "cabecera-tarjeta-admin";
        var nombre = document.createElement("h3");
        nombre.textContent = texto(profesional.nombre, "") + " " + texto(profesional.apellidos, "");
        var estado = document.createElement("span");
        if (profesional.cancelado) {
            estado.className = "estado-admin cancelado";
            estado.textContent = "Cancelado";
        } else {
            estado.className = "estado-admin " + (profesional.verificado ? "verificado" : "pendiente");
            estado.textContent = profesional.verificado ? "Verificado" : "Pendiente";
        }
        var persona = document.createElement("div");
        persona.className = "persona-admin";
        var foto = document.createElement("div");
        foto.className = "foto-admin";
        foto.setAttribute("aria-hidden", "true");
        ponerFotoPersona(foto, texto(profesional.nombre, "") + " " + texto(profesional.apellidos, ""), profesional);
        persona.appendChild(foto);
        persona.appendChild(nombre);
        cabecera.appendChild(persona);
        cabecera.appendChild(estado);
        tarjeta.appendChild(cabecera);

        var datos = document.createElement("dl");
        anadirDato(datos, "Especialidad", texto(profesional.especialidad, "Sin indicar"));
        anadirDato(datos, "Colegiado", texto(profesional.numeroColegiado, "Sin indicar"));
        anadirDato(datos, "Titulación", texto(profesional.titulacion, "Sin indicar"));
        anadirDato(datos, "Experiencia", texto(profesional.anyosExperiencia, "0") + " años");
        anadirDato(datos, "Ciudad", texto(profesional.ciudad, "Sin indicar"));
        anadirDato(datos, "Documento", texto(profesional.documentoAcreditativo, "No adjuntado"));
        anadirDato(datos, "Correo", texto(profesional.email, ""));
        tarjeta.appendChild(datos);

        // Abrir el documento en otra pestaña
        if (profesional.tieneDocumento) {
            var verDocumento = document.createElement("button");
            verDocumento.type = "button";
            verDocumento.className = "boton-documento-admin";
            verDocumento.textContent = "Ver documento";
            verDocumento.addEventListener("click", function () {
                abrirDocumento(profesional);
            });
            tarjeta.appendChild(verDocumento);
        }

        if (profesional.cancelado) {
            anadirZonaCancelado(tarjeta, profesional);
        } else {
            anadirBotones(tarjeta, profesional);
        }

        return tarjeta;
    }

    function crearBoton(clase, textoBoton, alPulsar) {
        var boton = document.createElement("button");
        boton.type = "button";
        boton.className = clase;
        boton.textContent = textoBoton;
        boton.addEventListener("click", function () { alPulsar(boton); });
        return boton;
    }

    // Pendientes y verificados
    function anadirBotones(tarjeta, profesional) {
        var botones = document.createElement("div");
        botones.className = "botones-admin";
        if (profesional.verificado) {
            botones.appendChild(crearBoton("boton-secundario-admin", "Quitar verificación", function (boton) {
                cambiarVerificacion(profesional, false, boton);
            }));
        } else {
            botones.appendChild(crearBoton("boton-verificar", "Verificar profesional", function (boton) {
                cambiarVerificacion(profesional, true, boton);
            }));
        }

        var formulario = crearFormularioCancelar(profesional, botones);
        botones.appendChild(crearBoton("boton-cancelar-admin", "Cancelar cuenta", function () {
            botones.hidden = true;
            formulario.hidden = false;
            formulario.querySelector("textarea").focus();
        }));

        tarjeta.appendChild(botones);
        tarjeta.appendChild(formulario);
    }

    // Caja del motivo, oculta hasta pulsar "Cancelar cuenta"
    function crearFormularioCancelar(profesional, botones) {
        return crearFormularioMotivo({
            idCampo: "motivo-" + profesional.idProfesional,
            etiqueta: "Motivo de la cancelación",
            ejemplo: "Por ejemplo: el número de colegiado no coincide con el del colegio profesional…",
            ayuda: "El profesional verá este motivo al intentar iniciar sesión.",
            vacio: "Escribe el motivo de la cancelación.",
            textoConfirmar: "Confirmar cancelación",
            botones: botones,
            alConfirmar: function (motivo, boton, error) {
                cancelarCuenta(profesional, motivo, boton, error);
            }
        });
    }

    // Caja de motivo para cancelar una cuenta o rechazar un cambio
    function crearFormularioMotivo(opciones) {
        var idCampo = opciones.idCampo;
        var botones = opciones.botones;

        var formulario = document.createElement("form");
        formulario.className = "formulario-cancelar";
        formulario.noValidate = true;
        formulario.hidden = true;

        var etiqueta = document.createElement("label");
        etiqueta.htmlFor = idCampo;
        etiqueta.textContent = opciones.etiqueta;

        var campo = document.createElement("textarea");
        campo.id = idCampo;
        campo.name = "motivo";
        campo.maxLength = MAXIMO_MOTIVO;
        campo.required = true;
        campo.placeholder = opciones.ejemplo;

        var ayuda = document.createElement("p");
        ayuda.className = "ayuda-cancelar";
        ayuda.textContent = opciones.ayuda;

        var error = document.createElement("p");
        error.className = "error-cancelar";
        error.setAttribute("role", "alert");

        var acciones = document.createElement("div");
        acciones.className = "botones-admin";
        acciones.appendChild(crearBoton("boton-secundario-admin", "Volver", function () {
            formulario.hidden = true;
            error.textContent = "";
            botones.hidden = false;
        }));
        var confirmar = document.createElement("button");
        confirmar.type = "submit";
        confirmar.className = "boton-cancelar-admin confirmar";
        confirmar.textContent = opciones.textoConfirmar;
        acciones.appendChild(confirmar);

        formulario.addEventListener("submit", function (evento) {
            evento.preventDefault();
            var motivo = campo.value.trim();
            if (!motivo) {
                error.textContent = opciones.vacio;
                campo.focus();
                return;
            }
            error.textContent = "";
            opciones.alConfirmar(motivo, confirmar, error);
        });

        formulario.appendChild(etiqueta);
        formulario.appendChild(campo);
        formulario.appendChild(ayuda);
        formulario.appendChild(error);
        formulario.appendChild(acciones);
        return formulario;
    }

    // Cambio de datos profesionales: lo de ahora y lo que pide
    function crearTarjetaCambio(profesional) {
        var cambio = profesional.cambioPendiente;
        var tarjeta = document.createElement("article");
        tarjeta.className = "tarjeta-blanca tarjeta-admin";

        var cabecera = document.createElement("div");
        cabecera.className = "cabecera-tarjeta-admin";
        var persona = document.createElement("div");
        persona.className = "persona-admin";
        var foto = document.createElement("div");
        foto.className = "foto-admin";
        foto.setAttribute("aria-hidden", "true");
        ponerFotoPersona(foto, nombreCompleto(profesional), profesional);
        var nombre = document.createElement("h3");
        nombre.textContent = nombreCompleto(profesional);
        persona.appendChild(foto);
        persona.appendChild(nombre);
        var estado = document.createElement("span");
        estado.className = "estado-admin pendiente";
        estado.textContent = "Cambio";
        cabecera.appendChild(persona);
        cabecera.appendChild(estado);
        tarjeta.appendChild(cabecera);

        if (cambio.fechaSolicitud) {
            var fecha = document.createElement("p");
            fecha.className = "fecha-cambio";
            fecha.textContent = "Enviado el " + formatearFecha(cambio.fechaSolicitud);
            tarjeta.appendChild(fecha);
        }

        // Solo las filas que cambian
        var datos = document.createElement("dl");
        datos.className = "datos-cambio";
        var campos = [
            ["Especialidad", profesional.especialidad, cambio.especialidad, ""],
            ["Titulación", profesional.titulacion, cambio.titulacion, ""],
            ["Colegiado", profesional.numeroColegiado, cambio.numeroColegiado, ""],
            ["Experiencia", profesional.anyosExperiencia, cambio.anyosExperiencia, " años"]
        ];
        campos.forEach(function (c) {
            var antes = texto(c[1], "Sin indicar");
            var despues = texto(c[2], "Sin indicar");
            if (antes === despues) { return; }
            anadirDato(datos, c[0], antes + c[3] + "  →  " + despues + c[3]);
        });
        tarjeta.appendChild(datos);

        if (profesional.tieneDocumento) {
            tarjeta.appendChild(crearBoton("boton-documento-admin", "Ver documento", function () {
                abrirDocumento(profesional);
            }));
        }

        var botones = document.createElement("div");
        botones.className = "botones-admin";
        botones.appendChild(crearBoton("boton-verificar", "Aprobar cambio", function (boton) {
            aprobarCambio(profesional, boton);
        }));
        var formulario = crearFormularioMotivo({
            idCampo: "rechazo-" + profesional.idProfesional,
            etiqueta: "Motivo del rechazo",
            ejemplo: "Por ejemplo: la titulación nueva no aparece en el documento que subiste…",
            ayuda: "El profesional verá este motivo en su perfil. Se quedan sus datos de antes.",
            vacio: "Escribe el motivo del rechazo.",
            textoConfirmar: "Confirmar rechazo",
            botones: botones,
            alConfirmar: function (motivo, boton, error) {
                rechazarCambio(profesional, motivo, boton, error);
            }
        });
        botones.appendChild(crearBoton("boton-cancelar-admin", "Rechazar", function () {
            botones.hidden = true;
            formulario.hidden = false;
            formulario.querySelector("textarea").focus();
        }));
        tarjeta.appendChild(botones);
        tarjeta.appendChild(formulario);
        return tarjeta;
    }

    // Cancelados
    function anadirZonaCancelado(tarjeta, profesional) {
        var nota = document.createElement("p");
        nota.className = "motivo-cancelacion";
        var titulo = document.createElement("strong");
        titulo.textContent = "Cancelada" + (profesional.fechaCancelacion ? " el " + formatearFecha(profesional.fechaCancelacion) : "");
        nota.appendChild(titulo);
        nota.appendChild(document.createTextNode(texto(profesional.motivoCancelacion, "Sin motivo indicado.")));
        tarjeta.appendChild(nota);

        tarjeta.appendChild(crearBoton("boton-secundario-admin", "Reactivar cuenta", function (boton) {
            reactivarCuenta(profesional, boton);
        }));
    }

    // Fecha en formato dd/mm/aaaa
    function formatearFecha(fecha) {
        var partes = String(fecha).split("-");
        return partes.length === 3 ? partes[2] + "/" + partes[1] + "/" + partes[0] : String(fecha);
    }

    function nombreCompleto(profesional) {
        return texto(profesional.nombre, "") + " " + texto(profesional.apellidos, "");
    }

    function abrirDocumento(profesional) {
        var ventana = window.open("", "_blank");
        fetch("/api/admin/profesionales/" + profesional.idProfesional + "/documento", {
            headers: { "Authorization": "Bearer " + obtenerToken() }
        })
            .then(function (respuesta) {
                if (!respuesta.ok) {
                    throw new Error(respuesta.status === 404 ? "Este profesional no ha subido ningún documento." : "No se ha podido abrir el documento.");
                }
                return respuesta.blob();
            })
            .then(function (archivo) {
                var url = URL.createObjectURL(archivo);
                if (ventana) { ventana.location.href = url; } else { window.location.href = url; }
                // Liberar la memoria cuando ya se ha abierto
                setTimeout(function () { URL.revokeObjectURL(url); }, 60000);
            })
            .catch(function (error) {
                if (ventana) { ventana.close(); }
                aviso.textContent = error.message;
            });
    }

    function pintar(profesionales) {
        listaCambios.innerHTML = "";
        listaPendientes.innerHTML = "";
        listaVerificados.innerHTML = "";
        listaCancelados.innerHTML = "";
        var cambios = 0;
        var pendientes = 0;
        var verificados = 0;
        var cancelados = 0;

        profesionales.forEach(function (profesional) {
            if (profesional.cambioPendiente && !profesional.cancelado) {
                listaCambios.appendChild(crearTarjetaCambio(profesional));
                cambios++;
            }
            if (profesional.cancelado) {
                listaCancelados.appendChild(crearTarjeta(profesional));
                cancelados++;
            } else if (profesional.verificado) {
                listaVerificados.appendChild(crearTarjeta(profesional));
                verificados++;
            } else {
                listaPendientes.appendChild(crearTarjeta(profesional));
                pendientes++;
            }
        });

        document.getElementById("contador-cambios").textContent = cambios;
        document.getElementById("contador-pendientes").textContent = pendientes;
        document.getElementById("contador-verificados").textContent = verificados;
        document.getElementById("contador-cancelados").textContent = cancelados;

        if (cambios === 0) {
            listaCambios.innerHTML = '<p class="vacio-admin">No hay cambios de datos por revisar.</p>';
        }
        if (pendientes === 0) {
            listaPendientes.innerHTML = '<p class="vacio-admin">No hay profesionales pendientes.</p>';
        }
        if (verificados === 0) {
            listaVerificados.innerHTML = '<p class="vacio-admin">Todavía no hay profesionales verificados.</p>';
        }
        if (cancelados === 0) {
            listaCancelados.innerHTML = '<p class="vacio-admin">No hay cuentas canceladas.</p>';
        }
    }

    function cargar() {
        apiFetch("/api/admin/profesionales", { method: "GET" })
            .then(pintar)
            .catch(function (error) {
                aviso.textContent = "No se han podido cargar los profesionales: " + error.message;
            });
    }

    function cambiarVerificacion(profesional, verificado, boton) {
        boton.disabled = true;
        apiFetch("/api/admin/profesionales/" + profesional.idProfesional + "/verificacion", {
            method: "PATCH",
            body: JSON.stringify({ verificado: verificado })
        })
            .then(function () {
                var nombre = nombreCompleto(profesional);
                aviso.textContent = verificado
                    ? nombre + " ya está verificado."
                    : nombre + " ha vuelto a pendiente de verificar.";
                cargar();
            })
            .catch(function (error) {
                aviso.textContent = "No se ha podido guardar el cambio: " + error.message;
                boton.disabled = false;
            });
    }

    function cancelarCuenta(profesional, motivo, boton, error) {
        boton.disabled = true;
        apiFetch("/api/admin/profesionales/" + profesional.idProfesional + "/cancelacion", {
            method: "POST",
            body: JSON.stringify({ motivo: motivo })
        })
            .then(function () {
                aviso.textContent = "Se ha cancelado la cuenta de " + nombreCompleto(profesional) + ".";
                cargar();
            })
            .catch(function (fallo) {
                error.textContent = "No se ha podido cancelar la cuenta: " + fallo.message;
                boton.disabled = false;
            });
    }

    function aprobarCambio(profesional, boton) {
        boton.disabled = true;
        apiFetch("/api/admin/profesionales/" + profesional.idProfesional + "/cambio/aprobar", { method: "POST" })
            .then(function () {
                aviso.textContent = "Se han actualizado los datos profesionales de " + nombreCompleto(profesional) + ".";
                cargar();
            })
            .catch(function (fallo) {
                aviso.textContent = "No se ha podido aprobar el cambio: " + fallo.message;
                boton.disabled = false;
            });
    }

    function rechazarCambio(profesional, motivo, boton, error) {
        boton.disabled = true;
        apiFetch("/api/admin/profesionales/" + profesional.idProfesional + "/cambio/rechazar", {
            method: "POST",
            body: JSON.stringify({ motivo: motivo })
        })
            .then(function () {
                aviso.textContent = "Se ha rechazado el cambio de " + nombreCompleto(profesional) + ".";
                cargar();
            })
            .catch(function (fallo) {
                error.textContent = "No se ha podido rechazar el cambio: " + fallo.message;
                boton.disabled = false;
            });
    }

    function reactivarCuenta(profesional, boton) {
        boton.disabled = true;
        apiFetch("/api/admin/profesionales/" + profesional.idProfesional + "/cancelacion", { method: "DELETE" })
            .then(function () {
                aviso.textContent = "Se ha reactivado la cuenta de " + nombreCompleto(profesional) + ". Ha vuelto a pendiente de verificar.";
                cargar();
            })
            .catch(function (fallo) {
                aviso.textContent = "No se ha podido reactivar la cuenta: " + fallo.message;
                boton.disabled = false;
            });
    }

    document.addEventListener("DOMContentLoaded", function () {
        // exigirRol redirige al login si no es administrador
        var usuario = exigirRol("admin");
        if (!usuario) {
            return;
        }

        aviso = document.getElementById("aviso-admin");
        listaCambios = document.getElementById("lista-cambios");
        listaPendientes = document.getElementById("lista-pendientes");
        listaVerificados = document.getElementById("lista-verificados");
        listaCancelados = document.getElementById("lista-cancelados");

        document.getElementById("nombre-admin").textContent = usuario.nombre || "administrador";
        document.getElementById("cerrar-sesion-admin").addEventListener("click", function () {
            // Cerrar sesión en el servidor y en el navegador
            apiFetch("/api/auth/logout", { method: "POST" })
                .catch(function () { /* aunque falle, se cierra igual */ })
                .finally(function () { cerrarSesion(); });
        });

        cargar();
    });
})();
