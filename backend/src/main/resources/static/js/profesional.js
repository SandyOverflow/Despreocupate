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

    // Días cerrados de la agenda, guardados como "2027-01-15"
    var CLAVE_DIAS_CERRADOS = "despreocupate_agenda_cerrada";

    function normalizarTexto(texto) {
        return (texto || "")
            .toLowerCase()
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .trim();
    }

    function dosCifras(numero) {
        return (numero < 10 ? "0" : "") + numero;
    }

    // Fecha de hoy (u otra) en formato "2027-01-15", igual que la devuelve la API
    function fechaIso(fecha) {
        return fecha.getFullYear() + "-" + dosCifras(fecha.getMonth() + 1) + "-" + dosCifras(fecha.getDate());
    }

    // "2027-01-15" -> "15/01/2027"
    function fechaCorta(iso) {
        var partes = String(iso).split("-");
        return partes.length === 3 ? partes[2] + "/" + partes[1] + "/" + partes[0] : String(iso);
    }

    // "10:00:00" -> "10:00"
    function horaCorta(hora) {
        return String(hora || "").slice(0, 5);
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
                proximaEl.appendChild(document.createTextNode(datos.etiquetaProxima || "Próxima cita en: "));
                var strongTiempo = document.createElement("strong");
                strongTiempo.textContent = String(datos.proximaCitaEn);
                proximaEl.appendChild(strongTiempo);
            }

            var siguiente = datos.siguientePaciente;
            if (siguiente) {
                if (avatarEl && siguiente.nombre) {
                    avatarEl.textContent = obtenerIniciales(siguiente.nombre);
                    ponerFotoPersona(avatarEl, siguiente.nombre);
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

        // No hay una ruta de "resumen": lo calculamos con el perfil y la agenda del profesional
        Promise.all([peticionApi("/api/profesional/perfil"), peticionApi("/api/profesional/agenda")])
            .then(function (respuestas) {
                var perfil = respuestas[0] || {};
                var citas = Array.isArray(respuestas[1]) ? respuestas[1] : [];
                var hoy = fechaIso(new Date());
                var ahora = hoy + " " + dosCifras(new Date().getHours()) + ":" + dosCifras(new Date().getMinutes());

                var activas = citas.filter(function (cita) {
                    return cita.estado !== "cancelada" && cita.estado !== "finalizada";
                });
                var citasHoy = activas.filter(function (cita) {
                    return String(cita.fecha) === hoy;
                }).length;
                // La API las devuelve ordenadas, así que la primera que no ha pasado es la siguiente
                var siguiente = activas.filter(function (cita) {
                    return String(cita.fecha) + " " + horaCorta(cita.hora) >= ahora;
                })[0];

                var nombre = ((perfil.nombre || "") + " " + (perfil.apellidos || "")).trim();
                renderizarResumen({
                    nombreProfesional: nombre || RESUMEN_INICIO_PRO.nombreProfesional,
                    citasHoy: citasHoy,
                    etiquetaProxima: "Próxima cita: ",
                    proximaCitaEn: siguiente
                        ? fechaCorta(siguiente.fecha) + " a las " + horaCorta(siguiente.hora)
                        : "no hay citas pendientes",
                    siguientePaciente: siguiente
                        ? {
                            id: siguiente.idPaciente,
                            nombre: siguiente.pacienteNombre,
                            detalle: fechaCorta(siguiente.fecha) + " · " + horaCorta(siguiente.hora) +
                                " h · Modalidad " + (siguiente.tipo || "online")
                        }
                        : { id: "", nombre: "Sin pacientes pendientes", detalle: "No tienes citas próximas." }
                });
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
            if (ficha && ficha.idPaciente) {
                fichaNombre.textContent = "Ficha clínica · " + ficha.nombre;
                fichaResumen.textContent = "Cargando historial...";
                panelFicha.hidden = false;
                peticionApi("/api/profesional/pacientes/" + ficha.idPaciente + "/historial")
                    .then(function (historial) {
                        // Quita el punto final para no repetirlo al juntar los textos
                        function frase(texto) {
                            return (texto || "sin datos").trim().replace(/\.+$/, "") + ". ";
                        }
                        fichaResumen.textContent =
                            "Antecedentes: " + frase(historial.antecedentes) +
                            "Objetivos: " + frase(historial.objetivos) +
                            "Observaciones: " + frase(historial.observacionesGenerales).trim();
                    })
                    .catch(function (err) {
                        fichaResumen.textContent = "No se ha podido cargar el historial: " + err.message;
                    });
                panelFicha.scrollIntoView({ behavior: "smooth", block: "nearest" });
                return;
            }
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
                // La API devuelve idPaciente, nombre y apellidos por separado
                var id = String(item.idPaciente || item.id || item.pacienteId || ("pac_" + idx));
                var nombre = [item.nombre, item.apellidos].filter(Boolean).join(" ") || "Paciente";
                var ultimaCita = item.ultimaCita || "Sin registro";
                var modalidad = item.modalidad || "Online";

                fichasActivas[id] = {
                    nombre: nombre,
                    ultimaCita: ultimaCita,
                    modalidad: modalidad,
                    motivo: item.motivo || "Seguimiento general",
                    notas: item.notas || "Sin notas clínicas adicionales.",
                    // Si viene de la API, la ficha se carga con su historial real
                    idPaciente: item.idPaciente || null,
                    objetivos: item.objetivosBienestar || ""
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
                ponerFotoPersona(avatar, nombre, item);

                var info = document.createElement("div");
                var h3 = document.createElement("h3");
                h3.textContent = nombre;
                var p = document.createElement("p");
                p.textContent = item.objetivosBienestar
                    ? "Objetivo: " + item.objetivosBienestar
                    : "Última cita: " + ultimaCita;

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

    // Agenda: calendario del mes con las citas del profesional.
    // Las citas se piden a /api/profesional/agenda. Si no hay sesión o el servidor no
    // responde, se enseñan las citas de prueba de febrero de 2026.
    // Abre la sala de Jitsi Meet de la cita en otra pestaña
    function abrirVideollamada(idCita) {
        // La ventana se abre ya, al pulsar, para que el navegador no la bloquee
        var ventana = window.open("", "_blank");
        peticionApi("/api/videollamada/cita/" + encodeURIComponent(idCita))
            .then(function (sala) {
                if (ventana) { ventana.location.href = sala.url; } else { window.location.href = sala.url; }
            })
            .catch(function (err) {
                if (ventana) { ventana.close(); }
                alert(err.message || "No se ha podido abrir la videollamada.");
            });
    }

    function iniciarAgenda() {
        var cuerpoCalendario = document.getElementById("cuerpo-calendario");
        var fechaSeleccionadaEl = document.getElementById("fecha-seleccionada");
        var listaCitasEl = document.getElementById("lista-citas-dia");
        var btnCerrarAgenda = document.getElementById("btn-cerrar-agenda");
        var mesAgendaEl = document.getElementById("mes-agenda");
        var btnMesAnterior = document.getElementById("mes-anterior");
        var btnMesSiguiente = document.getElementById("mes-siguiente");

        if (!cuerpoCalendario || !fechaSeleccionadaEl || !listaCitasEl) {
            return;
        }

        var MESES = ["Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio",
            "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"];
        var DIAS = ["Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"];

        var citasPorFecha = {};   // "2027-01-15": [{ hora, paciente, modalidad }]
        var anio, mes, fechaActual;

        function claveFecha(a, m, d) {
            return a + "-" + dosCifras(m + 1) + "-" + dosCifras(d);
        }

        function etiquetaFecha(clave) {
            var partes = clave.split("-");
            var fecha = new Date(Number(partes[0]), Number(partes[1]) - 1, Number(partes[2]));
            return DIAS[fecha.getDay()] + " " + fecha.getDate() + " de " + MESES[fecha.getMonth()].toLowerCase();
        }

        function cargarCitasDePrueba() {
            citasPorFecha = {};
            Object.keys(CITAS_FEBRERO_2026).forEach(function (dia) {
                citasPorFecha["2026-02-" + dosCifras(Number(dia))] = CITAS_FEBRERO_2026[dia].citas;
            });
        }

        function actualizarBotonCerrar(estaCerrado) {
            if (btnCerrarAgenda) {
                btnCerrarAgenda.textContent = estaCerrado ? "Reabrir agenda del día" : "+ Cerrar agenda";
            }
        }

        // Dibuja las semanas del mes (empezando en lunes)
        function pintarMes() {
            if (mesAgendaEl) {
                mesAgendaEl.textContent = MESES[mes] + " " + anio;
            }
            cuerpoCalendario.textContent = "";

            var huecosAntes = (new Date(anio, mes, 1).getDay() + 6) % 7;
            var diasDelMes = new Date(anio, mes + 1, 0).getDate();
            var fila = document.createElement("tr");

            for (var i = 0; i < huecosAntes; i++) {
                fila.appendChild(document.createElement("td"));
            }
            for (var dia = 1; dia <= diasDelMes; dia++) {
                if (fila.children.length === 7) {
                    cuerpoCalendario.appendChild(fila);
                    fila = document.createElement("tr");
                }
                var clave = claveFecha(anio, mes, dia);
                var celda = document.createElement("td");
                celda.setAttribute("data-fecha", clave);
                if (citasPorFecha[clave]) {
                    celda.className = "con-citas";
                }
                var numero = document.createElement("span");
                numero.textContent = String(dia);
                if (clave === fechaActual) {
                    numero.className = "dia-activo";
                }
                celda.appendChild(numero);
                fila.appendChild(celda);
            }
            while (fila.children.length < 7) {
                fila.appendChild(document.createElement("td"));
            }
            cuerpoCalendario.appendChild(fila);
        }

        function pintarDia(clave) {
            fechaActual = clave;
            pintarMes();

            var estaCerrado = leerDiasCerrados().indexOf(clave) !== -1;
            fechaSeleccionadaEl.textContent = etiquetaFecha(clave);
            listaCitasEl.textContent = "";

            if (estaCerrado) {
                var avisoCerrado = document.createElement("p");
                avisoCerrado.className = "texto-vacio";
                avisoCerrado.textContent = "Agenda cerrada para este día. No se admiten nuevas citas.";
                listaCitasEl.appendChild(avisoCerrado);
                actualizarBotonCerrar(true);
                return;
            }

            var citas = citasPorFecha[clave] || [];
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
                    if (cita.conVideo && cita.idCita) {
                        var botonVideo = document.createElement("button");
                        botonVideo.type = "button";
                        botonVideo.className = "boton-video-cita";
                        botonVideo.textContent = "Videollamada";
                        botonVideo.setAttribute("aria-label", "Abrir la videollamada con " + cita.paciente);
                        botonVideo.addEventListener("click", function () {
                            abrirVideollamada(cita.idCita);
                        });
                        fila.appendChild(botonVideo);
                    }
                    listaCitasEl.appendChild(fila);
                });
            }
            actualizarBotonCerrar(false);
        }

        // Cambia al mes de esa fecha y la deja seleccionada
        function irA(clave) {
            var partes = clave.split("-");
            anio = Number(partes[0]);
            mes = Number(partes[1]) - 1;
            pintarDia(clave);
        }

        cuerpoCalendario.addEventListener("click", function (evento) {
            var celda = evento.target.closest("td");
            if (celda && celda.getAttribute("data-fecha")) {
                pintarDia(celda.getAttribute("data-fecha"));
            }
        });

        if (btnMesAnterior) {
            btnMesAnterior.addEventListener("click", function () {
                mes--;
                if (mes < 0) {
                    mes = 11;
                    anio--;
                }
                pintarMes();
            });
        }
        if (btnMesSiguiente) {
            btnMesSiguiente.addEventListener("click", function () {
                mes++;
                if (mes > 11) {
                    mes = 0;
                    anio++;
                }
                pintarMes();
            });
        }

        if (btnCerrarAgenda) {
            btnCerrarAgenda.addEventListener("click", function () {
                var cerrados = leerDiasCerrados();
                var indice = cerrados.indexOf(fechaActual);
                if (indice === -1) {
                    cerrados.push(fechaActual);
                } else {
                    cerrados.splice(indice, 1);
                }
                guardarDiasCerrados(cerrados);
                pintarDia(fechaActual);
            });
        }

        cargarCitasDePrueba();
        irA("2026-02-11");

        peticionApi("/api/profesional/agenda")
            .then(function (citas) {
                if (!Array.isArray(citas)) {
                    return;
                }
                citasPorFecha = {};
                var hoy = fechaIso(new Date());
                var proxima = null;
                // La API las devuelve ordenadas por fecha y hora
                citas.forEach(function (cita) {
                    if (cita.estado === "cancelada") {
                        return;
                    }
                    var clave = String(cita.fecha);
                    if (!citasPorFecha[clave]) {
                        citasPorFecha[clave] = [];
                    }
                    citasPorFecha[clave].push({
                        idCita: cita.idCita,
                        hora: horaCorta(cita.hora),
                        paciente: cita.pacienteNombre || "Paciente",
                        modalidad: cita.tipo === "presencial" ? "Presencial" : "Online",
                        // La videollamada solo se puede abrir en citas online confirmadas de hoy en adelante
                        conVideo: cita.tipo !== "presencial" && cita.estado === "confirmada" && clave >= hoy
                    });
                    if (!proxima && clave >= hoy) {
                        proxima = clave;
                    }
                });
                // Se abre en el día de la próxima cita (o en hoy si no hay ninguna)
                irA(proxima || hoy);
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

        function renderizarResenas(datos) {
            var resenas = datos.valoraciones || [];
            totalResenasEl.textContent = String(datos.total || 0);
            listaResenasEl.textContent = "";

            if (resenas.length === 0) {
                notaMediaEl.textContent = "0,0";
                if (estrellasMediaEl) { estrellasMediaEl.textContent = "☆☆☆☆☆"; }
                if (sinResenasEl) { sinResenasEl.hidden = false; }
                return;
            }
            if (sinResenasEl) { sinResenasEl.hidden = true; }

            // La media ya viene calculada del servidor con un decimal
            notaMediaEl.textContent = Number(datos.media).toFixed(1).replace(".", ",");
            if (estrellasMediaEl) { estrellasMediaEl.textContent = formatearEstrellas(Number(datos.media)); }

            resenas.forEach(function (item) {
                var puntuacion = Math.max(0, Math.min(5, Number(item.puntuacion || 0)));

                var articulo = document.createElement("article");
                articulo.className = "tarjeta-blanca resena";

                var cabecera = document.createElement("div");
                cabecera.className = "cabecera-resena";

                var autorStrong = document.createElement("strong");
                autorStrong.textContent = item.paciente;

                var fechaSpan = document.createElement("span");
                fechaSpan.className = "fecha-resena";
                fechaSpan.textContent = item.fecha ? fechaCorta(item.fecha) : "";

                cabecera.appendChild(autorStrong);
                cabecera.appendChild(fechaSpan);

                var estrellasDiv = document.createElement("div");
                estrellasDiv.className = "estrellas";
                estrellasDiv.setAttribute("aria-label", puntuacion + " de 5 estrellas");
                estrellasDiv.textContent = formatearEstrellas(puntuacion);

                articulo.appendChild(cabecera);
                articulo.appendChild(estrellasDiv);

                if (item.comentario) {
                    var comentarioP = document.createElement("p");
                    comentarioP.className = "comentario";
                    comentarioP.textContent = item.comentario;
                    articulo.appendChild(comentarioP);
                }

                listaResenasEl.appendChild(articulo);
            });
        }

        peticionApi("/api/valoraciones/recibidas")
            .then(renderizarResenas)
            .catch(function (err) {
                listaResenasEl.textContent = "";
                var aviso = document.createElement("p");
                aviso.className = "texto-vacio";
                aviso.textContent = err.status === 401
                    ? "Inicia sesión para ver tus valoraciones."
                    : "No se han podido cargar las valoraciones. Inténtalo de nuevo más tarde.";
                listaResenasEl.appendChild(aviso);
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