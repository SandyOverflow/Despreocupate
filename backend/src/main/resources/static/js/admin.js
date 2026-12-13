// Panel de administración: lista los profesionales y permite verificarlos o cancelar su cuenta.
// Usa las funciones de sesion.js (exigirRol, apiFetch, cerrarSesion).

(function () {
    var aviso, listaPendientes, listaVerificados, listaCancelados;
    var MAXIMO_MOTIVO = 1000; // igual que en AdminService

    function texto(valor, porDefecto) {
        return (valor === null || valor === undefined || valor === "") ? porDefecto : String(valor);
    }

    // Una línea "Etiqueta: valor" dentro de la tarjeta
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

        // El documento se pide con el token y se abre en otra pestaña para revisarlo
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

    // Pendientes y verificados: verificar (o quitar la verificación) y cancelar la cuenta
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

    // Caja para escribir el motivo. Está oculta hasta que se pulsa "Cancelar cuenta".
    function crearFormularioCancelar(profesional, botones) {
        var idCampo = "motivo-" + profesional.idProfesional;

        var formulario = document.createElement("form");
        formulario.className = "formulario-cancelar";
        formulario.noValidate = true;
        formulario.hidden = true;

        var etiqueta = document.createElement("label");
        etiqueta.htmlFor = idCampo;
        etiqueta.textContent = "Motivo de la cancelación";

        var campo = document.createElement("textarea");
        campo.id = idCampo;
        campo.name = "motivo";
        campo.maxLength = MAXIMO_MOTIVO;
        campo.required = true;
        campo.placeholder = "Por ejemplo: el número de colegiado no coincide con el del colegio profesional…";

        var ayuda = document.createElement("p");
        ayuda.className = "ayuda-cancelar";
        ayuda.textContent = "El profesional verá este motivo al intentar iniciar sesión.";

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
        confirmar.textContent = "Confirmar cancelación";
        acciones.appendChild(confirmar);

        formulario.addEventListener("submit", function (evento) {
            evento.preventDefault();
            var motivo = campo.value.trim();
            if (!motivo) {
                error.textContent = "Escribe el motivo de la cancelación.";
                campo.focus();
                return;
            }
            error.textContent = "";
            cancelarCuenta(profesional, motivo, confirmar, error);
        });

        formulario.appendChild(etiqueta);
        formulario.appendChild(campo);
        formulario.appendChild(ayuda);
        formulario.appendChild(error);
        formulario.appendChild(acciones);
        return formulario;
    }

    // Cancelados: el motivo, la fecha y la opción de reactivar la cuenta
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

    // "2026-12-13" -> "13/12/2026"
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
                // Se libera la memoria pasado un rato, cuando ya se ha abierto
                setTimeout(function () { URL.revokeObjectURL(url); }, 60000);
            })
            .catch(function (error) {
                if (ventana) { ventana.close(); }
                aviso.textContent = error.message;
            });
    }

    function pintar(profesionales) {
        listaPendientes.innerHTML = "";
        listaVerificados.innerHTML = "";
        listaCancelados.innerHTML = "";
        var pendientes = 0;
        var verificados = 0;
        var cancelados = 0;

        profesionales.forEach(function (profesional) {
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

        document.getElementById("contador-pendientes").textContent = pendientes;
        document.getElementById("contador-verificados").textContent = verificados;
        document.getElementById("contador-cancelados").textContent = cancelados;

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
        // Si no hay sesión o no es administrador, exigirRol lo manda al inicio de sesión
        var usuario = exigirRol("admin");
        if (!usuario) {
            return;
        }

        aviso = document.getElementById("aviso-admin");
        listaPendientes = document.getElementById("lista-pendientes");
        listaVerificados = document.getElementById("lista-verificados");
        listaCancelados = document.getElementById("lista-cancelados");

        document.getElementById("nombre-admin").textContent = usuario.nombre || "administrador";
        document.getElementById("cerrar-sesion-admin").addEventListener("click", function () {
            // Avisamos al servidor para que borre la sesión y luego limpiamos el navegador
            apiFetch("/api/auth/logout", { method: "POST" })
                .catch(function () { /* aunque falle, cerramos la sesión en el navegador */ })
                .finally(function () { cerrarSesion(); });
        });

        cargar();
    });
})();
