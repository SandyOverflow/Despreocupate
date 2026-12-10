// Panel de administración: lista los profesionales y permite verificarlos.
// Usa las funciones de sesion.js (exigirRol, apiFetch, cerrarSesion).

(function () {
    var aviso, listaPendientes, listaVerificados;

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
        estado.className = "estado-admin " + (profesional.verificado ? "verificado" : "pendiente");
        estado.textContent = profesional.verificado ? "Verificado" : "Pendiente";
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

        var boton = document.createElement("button");
        boton.type = "button";
        if (profesional.verificado) {
            boton.className = "boton-secundario-admin";
            boton.textContent = "Quitar verificación";
        } else {
            boton.className = "boton-verificar";
            boton.textContent = "Verificar profesional";
        }
        boton.addEventListener("click", function () {
            cambiarVerificacion(profesional, !profesional.verificado, boton);
        });
        tarjeta.appendChild(boton);

        return tarjeta;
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
        var pendientes = 0;
        var verificados = 0;

        profesionales.forEach(function (profesional) {
            if (profesional.verificado) {
                listaVerificados.appendChild(crearTarjeta(profesional));
                verificados++;
            } else {
                listaPendientes.appendChild(crearTarjeta(profesional));
                pendientes++;
            }
        });

        document.getElementById("contador-pendientes").textContent = pendientes;
        document.getElementById("contador-verificados").textContent = verificados;

        if (pendientes === 0) {
            listaPendientes.innerHTML = '<p class="vacio-admin">No hay profesionales pendientes.</p>';
        }
        if (verificados === 0) {
            listaVerificados.innerHTML = '<p class="vacio-admin">Todavía no hay profesionales verificados.</p>';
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
                var nombre = texto(profesional.nombre, "") + " " + texto(profesional.apellidos, "");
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

    document.addEventListener("DOMContentLoaded", function () {
        // Si no hay sesión o no es administrador, exigirRol lo manda al inicio de sesión
        var usuario = exigirRol("admin");
        if (!usuario) {
            return;
        }

        aviso = document.getElementById("aviso-admin");
        listaPendientes = document.getElementById("lista-pendientes");
        listaVerificados = document.getElementById("lista-verificados");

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
