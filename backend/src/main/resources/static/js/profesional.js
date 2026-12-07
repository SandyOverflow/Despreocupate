// Uso de datos de prueba locales para poder probar la interfaz
// se tiene que conectar con los endpoints REST del backend.
(function () {

    // URL base vacía porque el frontend se sirve desde Spring Boot (static/)
    // y las rutas relativas apuntan directamente al mismo origen.
    var API_BASE = "";

    function peticionApi(ruta, opciones) {
        var config = opciones || {};
        var headers = Object.assign(
            { "Accept": "application/json" },
            config.headers || {}
        );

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

    // Datos de prueba para el panel de inicio del profesional
    var RESUMEN_INICIO_PRO = {
        nombreProfesional: "Dr. Alejandro Agud",
        citasHoy: 3,
        proximaCitaEn: "45 min",
        siguientePaciente: {
            id: "isabel",
            nombre: "Isabel Palacios",
            detalle: "11:30 h · Modalidad online"
        }
    };

    // Datos de prueba alineados con los pacientes que aparecen en pacientes.html
    var FICHAS_PACIENTES = {
        andres: {
            nombre: "Andrés Carmona",
            ultimaCita: "Ayer",
            modalidad: "Online",
            motivo: "Seguimiento de ansiedad y pautas de descanso",
            notas: "Buena adherencia a las rutinas semanales. Revisar evolución del sueño en la próxima sesión."
        },
        rodrigo: {
            nombre: "Rodrigo Pérez",
            ultimaCita: "05/02",
            modalidad: "Presencial",
            motivo: "Evaluación inicial y plan de acompañamiento",
            notas: "Primera sesión completada. Pendiente definir frecuencia quincenal o semanal."
        },
        manuela: {
            nombre: "Manuela Herrera",
            ultimaCita: "02/02",
            modalidad: "Online",
            motivo: "Control de estrés laboral y técnicas de regulación",
            notas: "Solicitó mover la cita del jueves a la semana siguiente por agenda."
        }
    };

    // Datos de prueba para la agenda de febrero de 2026
    var CITAS_FEBRERO_2026 = {
        11: {
            etiqueta: "Miércoles 11 de febrero",
            citas: [
                { hora: "9:00", paciente: "Marta S.", modalidad: "Presencial" },
                { hora: "11:30", paciente: "Jorge G.", modalidad: "Online" }
            ]
        },
        12: {
            etiqueta: "Jueves 12 de febrero",
            citas: [
                { hora: "10:00", paciente: "Isabel P.", modalidad: "Online" },
                { hora: "16:30", paciente: "Carlos R.", modalidad: "Presencial" }
            ]
        },
        18: {
            etiqueta: "Miércoles 18 de febrero",
            citas: [
                { hora: "12:00", paciente: "Lucía M.", modalidad: "Online" }
            ]
        }
    };

    // Datos de prueba para las valoraciones del profesional
    var RESENAS_PROFESIONAL = [
        {
            autor: "Andrés Carmona",
            fecha: "06/02",
            puntuacion: 4,
            comentario: "Trato excelente y profesional. Repetiré."
        },
        {
            autor: "Manuela Herrera",
            fecha: "28/01",
            puntuacion: 5,
            comentario: "Me ayuda mucho a mejorar. Lo recomiendo al 100%."
        }
    ];

    var CLAVE_DIAS_CERRADOS = "despreocupate_agenda_cerrada_2026_02";

    function normalizarTexto(texto) {
        return (texto || "")
            .toLowerCase()
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .trim();
    }

    function obtenerIniciales(nombre) {
        return (nombre || "")
            .trim()
            .split(/\s+/)
            .slice(0, 2)
            .map(function (parte) { return parte.charAt(0).toUpperCase(); })
            .join("");
    }

    function leerDiasCerrados() {
        try {
            var raw = localStorage.getItem(CLAVE_DIAS_CERRADOS);
            return raw ? JSON.parse(raw) : [];
        } catch (e) {
            return [];
        }
    }

    function guardarDiasCerrados(dias) {
        try {
            localStorage.setItem(CLAVE_DIAS_CERRADOS, JSON.stringify(dias));
        } catch (e) {
            /* sin almacenamiento */
        }
    }

    function formatearEstrellas(puntuacion) {
        var llena = Math.max(0, Math.min(5, Math.round(puntuacion)));
        var vacia = 5 - llena;
        var texto = "";
        for (var i = 0; i < llena; i++) {
            texto += "★";
        }
        for (var j = 0; j < vacia; j++) {
            texto += "☆";
        }
        return texto;
    }

    function iniciarInicio() {
        var saludoEl = document.getElementById("saludo-profesional");
        var countEl = document.getElementById("citas-hoy-count");
        var proximaEl = document.getElementById("proxima-cita-texto");
        var avatarEl = document.getElementById("siguiente-paciente-avatar");
        var nombrePacEl = document.getElementById("siguiente-paciente-nombre");
        var detallePacEl = document.getElementById("siguiente-paciente-detalle");
        var enlacePrepEl = document.getElementById("enlace-preparar-sesion");

        if (!saludoEl && !countEl && !nombrePacEl) {
            return;
        }

        function renderizarResumen(resumen) {
            var datos = resumen || RESUMEN_INICIO_PRO;

            if (saludoEl && datos.nombreProfesional) {
                saludoEl.textContent = "Hola, " + datos.nombreProfesional;
            }

            if (countEl && datos.citasHoy !== undefined) {
                countEl.textContent = String(datos.citasHoy);
            }

            if (proximaEl && datos.proximaCitaEn !== undefined) {
                proximaEl.textContent = "";
                proximaEl.appendChild(document.createTextNode("Próxima cita en: "));
                var strongTiempo = document.createElement("strong");
                strongTiempo.textContent = String(datos.proximaCitaEn);
                proximaEl.appendChild(strongTiempo);
            }

            var siguiente = datos.siguientePaciente;
            if (siguiente) {
                if (avatarEl && siguiente.nombre) {
                    avatarEl.textContent = obtenerIniciales(siguiente.nombre);
                }
                if (nombrePacEl && siguiente.nombre) {
                    nombrePacEl.textContent = siguiente.nombre;
                }
                if (detallePacEl && siguiente.detalle) {
                    detallePacEl.textContent = siguiente.detalle;
                }
                if (enlacePrepEl && siguiente.id) {
                    enlacePrepEl.href = "pacientes.html?paciente=" + encodeURIComponent(siguiente.id);
                }
            }
        }

        renderizarResumen(RESUMEN_INICIO_PRO);

        peticionApi("/api/profesional/inicio")
            .then(function (datosApi) {
                if (!datosApi || typeof datosApi !== "object") {
                    return;
                }
                var combinado = {
                    nombreProfesional: datosApi.nombreProfesional || RESUMEN_INICIO_PRO.nombreProfesional,
                    citasHoy: datosApi.citasHoy !== undefined ? datosApi.citasHoy : RESUMEN_INICIO_PRO.citasHoy,
                    proximaCitaEn: datosApi.proximaCitaEn !== undefined ? datosApi.proximaCitaEn : RESUMEN_INICIO_PRO.proximaCitaEn,
                    siguientePaciente: datosApi.siguientePaciente
                        ? Object.assign({}, RESUMEN_INICIO_PRO.siguientePaciente, datosApi.siguientePaciente)
                        : RESUMEN_INICIO_PRO.siguientePaciente
                };
                renderizarResumen(combinado);
            })
            .catch(function (err) {
                console.warn("Usando resumen de inicio de prueba; API no disponible:", err.message);
            });
    }

    function iniciarPacientes() {
        var inputBuscador = document.getElementById("buscar-paciente");
        var listaPacientesEl = document.getElementById("lista-pacientes");
        var mensajeVacio = document.getElementById("sin-resultados-pacientes");
        var panelFicha = document.getElementById("panel-ficha-paciente");
        var fichaNombre = document.getElementById("ficha-nombre");
        var fichaResumen = document.getElementById("ficha-resumen");
        var btnCerrarFicha = document.getElementById("cerrar-ficha-paciente");

        if (!inputBuscador) {
            return;
        }

        var fichasActivas = Object.assign({}, FICHAS_PACIENTES);

        function obtenerTarjetas() {
            return Array.prototype.slice.call(document.querySelectorAll(".tarjeta-paciente"));
        }

        function filtrarPacientes() {
            var termino = normalizarTexto(inputBuscador.value);
            var visibles = 0;
            var tarjetas = obtenerTarjetas();

            tarjetas.forEach(function (tarjeta) {
                var nombreTarjeta = tarjeta.getAttribute("data-nombre");
                if (!nombreTarjeta) {
                    var titulo = tarjeta.querySelector("h3");
                    nombreTarjeta = titulo ? titulo.textContent : "";
                }

                var coincide = termino === "" || normalizarTexto(nombreTarjeta).indexOf(termino) !== -1;
                tarjeta.hidden = !coincide;
                if (coincide) {
                    visibles++;
                }
            });

            if (mensajeVacio) {
                mensajeVacio.hidden = visibles > 0;
            }
        }

        function mostrarFicha(idPaciente) {
            if (!panelFicha || !fichaNombre || !fichaResumen) {
                return;
            }

            var ficha = fichasActivas[idPaciente];
            if (!ficha) {
                fichaNombre.textContent = "Ficha clínica";
                fichaResumen.textContent = "No hay notas clínicas registradas para este paciente todavía.";
            } else {
                fichaNombre.textContent = "Ficha clínica · " + ficha.nombre;
                fichaResumen.textContent =
                    "Última cita: " + ficha.ultimaCita + " (" + ficha.modalidad + "). " +
                    "Motivo: " + ficha.motivo + ". " +
                    "Notas: " + ficha.notas;
            }

            panelFicha.hidden = false;
            panelFicha.scrollIntoView({ behavior: "smooth", block: "nearest" });
        }

        function enlazarBotonesFicha() {
            document.querySelectorAll(".boton-ficha").forEach(function (boton) {
                boton.addEventListener("click", function () {
                    var idPaciente = boton.getAttribute("data-paciente-id");
                    mostrarFicha(idPaciente);
                });
            });
        }

        function renderizarListaPacientes(lista) {
            if (!listaPacientesEl || !Array.isArray(lista) || lista.length === 0) {
                return;
            }

            fichasActivas = {};
            listaPacientesEl.textContent = "";

            lista.forEach(function (item, idx) {
                var id = String(item.id || item.pacienteId || ("pac_" + idx));
                var nombre = item.nombre || "Paciente";
                var ultimaCita = item.ultimaCita || "Sin registro";
                var modalidad = item.modalidad || "Online";

                fichasActivas[id] = {
                    nombre: nombre,
                    ultimaCita: ultimaCita,
                    modalidad: modalidad,
                    motivo: item.motivo || "Seguimiento general",
                    notas: item.notas || "Sin notas clínicas adicionales."
                };

                var tarjeta = document.createElement("div");
                tarjeta.className = "tarjeta-blanca tarjeta-paciente";
                tarjeta.setAttribute("data-nombre", normalizarTexto(nombre));

                var datos = document.createElement("div");
                datos.className = "datos-paciente";

                var avatar = document.createElement("div");
                avatar.className = "avatar";
                avatar.setAttribute("aria-hidden", "true");
                avatar.textContent = obtenerIniciales(nombre);

                var info = document.createElement("div");
                var h3 = document.createElement("h3");
                h3.textContent = nombre;
                var p = document.createElement("p");
                p.textContent = "Última cita: " + ultimaCita;

                info.appendChild(h3);
                info.appendChild(p);
                datos.appendChild(avatar);
                datos.appendChild(info);

                var boton = document.createElement("button");
                boton.type = "button";
                boton.className = "boton-ficha";
                boton.setAttribute("data-paciente-id", id);
                boton.textContent = "Ver ficha clínica";

                tarjeta.appendChild(datos);
                tarjeta.appendChild(boton);
                listaPacientesEl.appendChild(tarjeta);
            });

            enlazarBotonesFicha();
            filtrarPacientes();
        }

        inputBuscador.addEventListener("input", filtrarPacientes);
        enlazarBotonesFicha();

        if (btnCerrarFicha && panelFicha) {
            btnCerrarFicha.addEventListener("click", function () {
                panelFicha.hidden = true;
            });
        }

        peticionApi("/api/profesional/pacientes")
            .then(function (datos) {
                var listaApi = Array.isArray(datos)
                    ? datos
                    : (datos && (Array.isArray(datos.pacientes) ? datos.pacientes : datos.contenido));
                if (Array.isArray(listaApi) && listaApi.length > 0) {
                    renderizarListaPacientes(listaApi);
                }
            })
            .catch(function (err) {
                console.warn("Usando pacientes de prueba; API no disponible:", err.message);
            });
    }

    function iniciarAgenda() {
        var cuerpoCalendario = document.getElementById("cuerpo-calendario");
        var fechaSeleccionadaEl = document.getElementById("fecha-seleccionada");
        var listaCitasEl = document.getElementById("lista-citas-dia");
        var btnCerrarAgenda = document.getElementById("btn-cerrar-agenda");

        if (!cuerpoCalendario || !fechaSeleccionadaEl || !listaCitasEl) {
            return;
        }

        var agendaPorDia = Object.assign({}, CITAS_FEBRERO_2026);
        var diaActual = 11;

        function formatearFechaDefecto(dia) {
            var nombresDia = ["Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"];
            var fecha = new Date(2026, 1, dia);
            return nombresDia[fecha.getDay()] + " " + dia + " de febrero";
        }

        function actualizarBotonCerrar(estaCerrado) {
            if (!btnCerrarAgenda) {
                return;
            }
            btnCerrarAgenda.textContent = estaCerrado ? "Reabrir agenda del día" : "+ Cerrar agenda";
        }

        function pintarDia(dia) {
            diaActual = dia;
            var cerrados = leerDiasCerrados();
            var estaCerrado = cerrados.indexOf(dia) !== -1;

            cuerpoCalendario.querySelectorAll("td").forEach(function (celda) {
                var numero = parseInt(celda.textContent.trim(), 10);
                if (Number.isNaN(numero)) {
                    return;
                }
                celda.textContent = "";
                if (numero === dia) {
                    var spanActivo = document.createElement("span");
                    spanActivo.className = "dia-activo";
                    spanActivo.textContent = String(numero);
                    celda.appendChild(spanActivo);
                } else {
                    celda.textContent = String(numero);
                }
            });

            var infoDia = agendaPorDia[dia];
            fechaSeleccionadaEl.textContent = infoDia && infoDia.etiqueta
                ? infoDia.etiqueta
                : formatearFechaDefecto(dia);

            listaCitasEl.textContent = "";

            if (estaCerrado) {
                var avisoCerrado = document.createElement("p");
                avisoCerrado.className = "texto-vacio";
                avisoCerrado.textContent = "Agenda cerrada para este día. No se admiten nuevas citas.";
                listaCitasEl.appendChild(avisoCerrado);
                actualizarBotonCerrar(true);
                return;
            }

            var citas = infoDia && Array.isArray(infoDia.citas) ? infoDia.citas : [];
            if (citas.length === 0) {
                var sinCitas = document.createElement("p");
                sinCitas.className = "texto-vacio";
                sinCitas.textContent = "No hay citas programadas para este día.";
                listaCitasEl.appendChild(sinCitas);
            } else {
                citas.forEach(function (cita) {
                    var fila = document.createElement("div");
                    fila.className = "cita-pro";

                    var izq = document.createElement("span");
                    var horaStrong = document.createElement("strong");
                    horaStrong.textContent = cita.hora;
                    izq.appendChild(horaStrong);
                    izq.appendChild(document.createTextNode(" - " + cita.paciente));

                    var mod = document.createElement("span");
                    mod.className = "modalidad";
                    mod.textContent = "(" + cita.modalidad + ")";

                    fila.appendChild(izq);
                    fila.appendChild(mod);
                    listaCitasEl.appendChild(fila);
                });
            }

            actualizarBotonCerrar(false);
        }

        cuerpoCalendario.addEventListener("click", function (evento) {
            var celda = evento.target.closest("td");
            if (!celda) {
                return;
            }
            var numero = parseInt(celda.textContent.trim(), 10);
            if (!Number.isNaN(numero)) {
                pintarDia(numero);
            }
        });

        if (btnCerrarAgenda) {
            btnCerrarAgenda.addEventListener("click", function () {
                var cerrados = leerDiasCerrados();
                var indice = cerrados.indexOf(diaActual);
                if (indice === -1) {
                    cerrados.push(diaActual);
                } else {
                    cerrados.splice(indice, 1);
                }
                guardarDiasCerrados(cerrados);
                pintarDia(diaActual);
            });
        }

        pintarDia(diaActual);

        peticionApi("/api/profesional/agenda/2026-02")
            .then(function (datos) {
                if (!datos || typeof datos !== "object") {
                    return;
                }
                var origen = datos.dias && typeof datos.dias === "object" ? datos.dias : datos;
                Object.keys(origen).forEach(function (claveDia) {
                    var diaNum = parseInt(claveDia, 10);
                    if (!Number.isNaN(diaNum) && origen[claveDia]) {
                        agendaPorDia[diaNum] = origen[claveDia];
                    }
                });
                pintarDia(diaActual);
            })
            .catch(function (err) {
                console.warn("Usando agenda de prueba; API no disponible:", err.message);
            });
    }

    function iniciarValoraciones() {
        var notaMediaEl = document.getElementById("nota-media-valor");
        var estrellasMediaEl = document.getElementById("estrellas-media");
        var totalResenasEl = document.getElementById("total-resenas-valor");
        var listaResenasEl = document.getElementById("lista-resenas");
        var sinResenasEl = document.getElementById("sin-resenas");

        if (!listaResenasEl || !notaMediaEl || !totalResenasEl) {
            return;
        }

        function renderizarResenas(listaDatos) {
            var resenas = Array.isArray(listaDatos) ? listaDatos : [];
            var total = resenas.length;

            totalResenasEl.textContent = String(total);

            if (total === 0) {
                notaMediaEl.textContent = "0,0";
                if (estrellasMediaEl) {
                    estrellasMediaEl.textContent = "☆☆☆☆☆";
                    estrellasMediaEl.setAttribute("aria-label", "Valoración media: 0 de 5");
                }
                listaResenasEl.textContent = "";
                if (sinResenasEl) {
                    sinResenasEl.hidden = false;
                }
                return;
            }

            if (sinResenasEl) {
                sinResenasEl.hidden = true;
            }

            var suma = resenas.reduce(function (acc, item) {
                return acc + Number(item.puntuacion || 0);
            }, 0);
            var media = (suma / total).toFixed(1).replace(".", ",");

            notaMediaEl.textContent = media;
            if (estrellasMediaEl) {
                estrellasMediaEl.textContent = formatearEstrellas(suma / total);
                estrellasMediaEl.setAttribute("aria-label", "Valoración media: " + media + " de 5");
            }

            listaResenasEl.textContent = "";

            resenas.forEach(function (item) {
                var puntuacion = Math.max(0, Math.min(5, Number(item.puntuacion || 0)));

                var articulo = document.createElement("article");
                articulo.className = "tarjeta-blanca resena";

                var cabecera = document.createElement("div");
                cabecera.className = "cabecera-resena";

                var autorStrong = document.createElement("strong");
                autorStrong.textContent = item.autor;

                var fechaSpan = document.createElement("span");
                fechaSpan.className = "fecha-resena";
                fechaSpan.textContent = item.fecha;

                cabecera.appendChild(autorStrong);
                cabecera.appendChild(fechaSpan);

                var estrellasDiv = document.createElement("div");
                estrellasDiv.className = "estrellas";
                estrellasDiv.setAttribute("aria-label", puntuacion + " de 5 estrellas");
                estrellasDiv.textContent = formatearEstrellas(puntuacion);

                var comentarioP = document.createElement("p");
                comentarioP.className = "comentario";
                comentarioP.textContent = item.comentario;

                articulo.appendChild(cabecera);
                articulo.appendChild(estrellasDiv);
                articulo.appendChild(comentarioP);

                listaResenasEl.appendChild(articulo);
            });
        }

        renderizarResenas(RESENAS_PROFESIONAL);

        peticionApi("/api/profesional/valoraciones")
            .then(function (datos) {
                var listaApi = Array.isArray(datos)
                    ? datos
                    : (datos && (Array.isArray(datos.valoraciones) ? datos.valoraciones : datos.contenido));
                if (Array.isArray(listaApi)) {
                    renderizarResenas(listaApi);
                }
            })
            .catch(function (err) {
                console.warn("Usando valoraciones de prueba; API no disponible:", err.message);
            });
    }

    document.addEventListener("DOMContentLoaded", function () {
        if (document.body.dataset.pagina === "inicio-pro" || document.getElementById("saludo-profesional")) {
            iniciarInicio();
        }
        if (document.body.dataset.pagina === "pacientes-pro" || document.getElementById("buscar-paciente")) {
            iniciarPacientes();
        }
        if (document.body.dataset.pagina === "agenda-pro" || document.getElementById("cuerpo-calendario")) {
            iniciarAgenda();
        }
        if (document.body.dataset.pagina === "valoraciones-pro" || document.getElementById("lista-resenas")) {
            iniciarValoraciones();
        }
    });

})();