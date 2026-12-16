// Cada página se identifica con data-pagina en el body

//  Datos de ejemplo  
// Solo se usan si no hay conexión con el servidor
var CATEGORIAS = {
    entrenadores: {
        especialidadApi: "Entrenamiento",
        titulo: "Entrenadores",
        especialidad: "Entrenamiento",
        servicio: "Sesión de entrenamiento",
        profesionales: [
            { idProfesional: 1, nombre: "Laura Márquez", detalle: "entrenamiento aeróbico", nota: "4.8", precio: 50 },
            { idProfesional: 1, nombre: "Pedro Pérez", detalle: "entrenamiento en fuerza", nota: "4.9", precio: 65 },
            { idProfesional: 1, nombre: "Ricardo Martín", detalle: "entrenamiento en resistencia", nota: "4.7", precio: 35 },
            { idProfesional: 1, nombre: "Paula Lomano", detalle: "ganancia de peso y fuerza", nota: "4.6", precio: 55 }
        ]
    },
    nutricionistas: {
        especialidadApi: "Nutrición",
        titulo: "Nutricionistas",
        especialidad: "Nutrición",
        servicio: "Consulta de nutrición",
        profesionales: [
            { idProfesional: 1, nombre: "Laura Márquez", detalle: "Especialista en Diabetes", nota: "4.8", precio: 50 },
            { idProfesional: 1, nombre: "Pedro Pérez", detalle: "Especialista en desórdenes alimenticios", nota: "4.9", precio: 65 },
            { idProfesional: 1, nombre: "Ricardo Martín", detalle: "Máster en Nutrición y salud", nota: "4.7", precio: 35 },
            { idProfesional: 1, nombre: "Paula Lomano", detalle: "Especialista en obesidad", nota: "4.6", precio: 55 }
        ]
    },
    psicologos: {
        especialidadApi: "Psicología",
        titulo: "Psicólogos",
        especialidad: "Psicoterapia",
        servicio: "Sesión psicoterapéutica",
        profesionales: [
            { idProfesional: 1, nombre: "Laura Márquez", detalle: "Ansiedad y estrés", nota: "4.8", precio: 50 },
            { idProfesional: 1, nombre: "Pedro Pérez", detalle: "Trauma", nota: "4.9", precio: 65 },
            { idProfesional: 1, nombre: "Ricardo Martín", detalle: "ERMD", nota: "4.7", precio: 35 },
            { idProfesional: 1, nombre: "Paula Lomano", detalle: "Ansiedad y estrés", nota: "4.6", precio: 55 }
        ]
    },
    fisioterapeutas: {
        especialidadApi: "Fisioterapia",
        titulo: "Fisioterapeutas",
        especialidad: "Fisioterapia",
        servicio: "Sesión de fisioterapia",
        profesionales: [
            { idProfesional: 1, nombre: "Laura Márquez", detalle: "fisioterapia deportiva", nota: "4.8", precio: 50 },
            { idProfesional: 1, nombre: "Pedro Pérez", detalle: "rehabilitación", nota: "4.9", precio: 65 },
            { idProfesional: 1, nombre: "Ricardo Martín", detalle: "fisioterapia ortopédica", nota: "4.7", precio: 35 },
            { idProfesional: 1, nombre: "Paula Lomano", detalle: "rehabilitación", nota: "4.6", precio: 55 }
        ]
    }
};

var NOMBRES_DIA = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];
var ABREV_DIA = ["Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"];
var NOMBRES_MES = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
    "agosto", "septiembre", "octubre", "noviembre", "diciembre"];

// Cita de ejemplo si todavía no ha reservado ninguna
var CITA_DEMO = {
    nombre: "Laura Márquez",
    detalle: "Ansiedad y estrés",
    nota: "4.8",
    precio: 50,
    servicio: "Sesión psicoterapéutica",
    especialidad: "Psicoterapia",
    tipo: "Online",
    anio: 2026, mes: 9, dia: 5,
    hora: "10:00 PM",
    estado: "Confirmada"
};

//  Utilidades 
function guardar(almacen, clave, valor) {
    try { almacen.setItem(clave, JSON.stringify(valor)); } catch (e) { /* sin almacenamiento */ }
}

function leer(almacen, clave) {
    try {
        var texto = almacen.getItem(clave);
        return texto ? JSON.parse(texto) : null;
    } catch (e) {
        return null;
    }
}

function borrar(almacen, clave) {
    try { almacen.removeItem(clave); } catch (e) { /* sin almacenamiento */ }
}

function obtenerCita() {
    return leer(localStorage, "despreocupate_cita") || CITA_DEMO;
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

function fechaLarga(anio, mes, dia) {
    var d = new Date(anio, mes, dia);
    return NOMBRES_DIA[d.getDay()] + " " + dia + " de " + NOMBRES_MES[mes];
}

function fechaAFormatoISO(anio, mes, dia) {
    return String(anio) + "-" +
        String(mes + 1).padStart(2, "0") + "-" +
        String(dia).padStart(2, "0");
}

function horaAFormatoSQL(horaTexto) {
    if (!horaTexto) { return "09:00:00"; }
    var limpia = horaTexto.trim();
    if (/^\d{2}:\d{2}:\d{2}$/.test(limpia)) { return limpia; }
    if (/^\d{2}:\d{2}$/.test(limpia)) { return limpia + ":00"; }

    var partes = limpia.match(/^(\d{1,2}):(\d{2})\s*(AM|PM)$/i);
    if (!partes) { return "09:00:00"; }

    var horas = parseInt(partes[1], 10);
    var minutos = partes[2];
    var periodo = partes[3].toUpperCase();

    if (periodo === "PM" && horas < 12) { horas += 12; }
    if (periodo === "AM" && horas === 12) { horas = 0; }

    return String(horas).padStart(2, "0") + ":" + minutos + ":00";
}

function parsearFechaSQL(fechaStr) {
    if (!fechaStr || typeof fechaStr !== "string") {
        return { anio: 2026, mes: 9, dia: 5 };
    }
    var partes = fechaStr.split("-");
    if (partes.length !== 3) {
        return { anio: 2026, mes: 9, dia: 5 };
    }
    return {
        anio: parseInt(partes[0], 10),
        mes: parseInt(partes[1], 10) - 1,
        dia: parseInt(partes[2], 10)
    };
}

function formatearHoraCorta(horaStr) {
    if (!horaStr) { return "10:00"; }
    return horaStr.length >= 5 ? horaStr.slice(0, 5) : horaStr;
}

function normalizarCitaBackend(c) {
    var f = parsearFechaSQL(c.fecha);
    var nombreProf = c.profesionalNombre || c.nombre || "Profesional";
    var esp = c.especialidad || "Bienestar";
    return {
        idCita: c.idCita,
        idProfesional: c.idProfesional,
        nombre: nombreProf,
        detalle: c.observaciones || esp,
        nota: c.nota || null,
        precio: c.precio || 50,
        servicio: c.servicio || ("Consulta de " + esp),
        especialidad: esp,
        tipo: c.tipo ? conMayuscula(c.tipo) : "Online",
        anio: f.anio,
        mes: f.mes,
        dia: f.dia,
        hora: formatearHoraCorta(c.hora),
        estado: c.estado ? conMayuscula(c.estado) : "Pendiente"
    };
}

function conMayuscula(texto) {
    return texto.charAt(0).toUpperCase() + texto.slice(1);
}

function tarjetaProfesional(p, esBoton) {
    var tarjeta = crear(esBoton ? "button" : "div", "profesional");
    if (esBoton) { tarjeta.type = "button"; }

    var foto = crear("div", "foto", iniciales(p.nombre));
    ponerFotoPersona(foto, p.nombre, p);
    tarjeta.appendChild(foto);

    var info = crear("div", "info");
    info.appendChild(crear("b", "", p.nombre));
    info.appendChild(crear("small", "", p.detalle));

    var puntos = crear("div", "puntos");
    var nota = crear("span");
    if (p.notaMedia) {
        // Nota media con coma decimal
        nota.appendChild(crear("span", "estrella", "★ "));
        nota.appendChild(document.createTextNode(String(p.notaMedia).replace(".", ",") + " (" + p.totalValoraciones + ")"));
    } else if (p.nota) {
        nota.appendChild(crear("span", "estrella", "★ "));
        nota.appendChild(document.createTextNode(p.nota));
    } else if (p.anyosExperiencia !== undefined && p.anyosExperiencia !== null) {
        nota.textContent = p.anyosExperiencia + " años de exp.";
    }
    puntos.appendChild(nota);
    puntos.appendChild(crear("span", "", p.precio + " €/h"));
    info.appendChild(puntos);

    tarjeta.appendChild(info);
    return tarjeta;
}

function ponerTexto(id, texto) {
    var el = document.getElementById(id);
    if (el) { el.textContent = texto; }
}

//  Inicio 
function paginaInicio() {
    function pintarProximaCita(cita) {
        ponerTexto("cita-titulo", cita.especialidad + " con " + cita.nombre);
        ponerTexto("cita-fecha", ABREV_DIA[new Date(cita.anio, cita.mes, cita.dia).getDay()] + ", " +
            cita.dia + " " + NOMBRES_MES[cita.mes].slice(0, 3) + ". | " + cita.hora);
    }

    pintarProximaCita(obtenerCita());

    // Con sesión: saludo y próxima cita
    var usuario = typeof obtenerUsuarioSesion === "function" ? obtenerUsuarioSesion() : null;
    var saludo = document.querySelector(".saludo");
    if (usuario && usuario.nombre && saludo && saludo.firstChild) {
        saludo.firstChild.textContent = "¡Hola, " + usuario.nombre + "!";
    }

    var tieneToken = typeof obtenerToken === "function" && obtenerToken();
    if (!tieneToken || typeof apiFetch !== "function") {
        return;
    }
    apiFetch("/api/paciente/citas", { method: "GET" })
        .then(function (lista) {
            if (!Array.isArray(lista) || lista.length === 0) {
                ponerTexto("cita-titulo", "Todavía no tienes citas");
                ponerTexto("cita-fecha", "Reserva una en Profesionales");
                return;
            }
            var hoy = new Date();
            hoy.setHours(0, 0, 0, 0);
            var citas = lista.map(normalizarCitaBackend).filter(function (c) {
                return c.estado.toLowerCase() !== "cancelada";
            });
            // Vienen ordenadas, la primera que no ha pasado es la próxima
            var proxima = citas.find(function (c) {
                return new Date(c.anio, c.mes, c.dia) >= hoy;
            }) || citas[citas.length - 1];
            if (proxima) {
                pintarProximaCita(proxima);
                guardar(localStorage, "despreocupate_cita", proxima);
            }
        })
        .catch(function () {
            // Si falla, se queda la cita guardada
        });
}

//  Reserva (profesional, día y hora) 
// Horas de consulta de cada día
var HORAS_CONSULTA = ["09:00", "10:00", "11:30", "13:00", "16:00", "17:30", "19:00"];

// "Psicología" -> "psicologos" (clave de CATEGORIAS)
function categoriaDeEspecialidad(especialidad) {
    var texto = String(especialidad || "").toLowerCase();
    for (var clave in CATEGORIAS) {
        if (CATEGORIAS[clave].especialidadApi.toLowerCase() === texto
                || CATEGORIAS[clave].especialidad.toLowerCase() === texto) {
            return clave;
        }
    }
    return null;
}

function paginaReserva() {
    var clave = new URLSearchParams(window.location.search).get("categoria");
    var categoria = CATEGORIAS[clave];
    if (!categoria) {
        window.location.href = "buscador.html";
        return;
    }

    // Reagendar: se viene desde el detalle de una cita (?reagendar=idCita)
    var idReagendar = new URLSearchParams(window.location.search).get("reagendar");
    var citaGuardada = leer(localStorage, "despreocupate_cita");
    var citaOriginal = (idReagendar && citaGuardada && String(citaGuardada.idCita) === idReagendar) ? citaGuardada : null;
    var reagendando = citaOriginal !== null;

    var titulo = reagendando ? "Reagendar cita" : categoria.titulo;
    document.title = titulo;
    ponerTexto("titulo-pagina", titulo);

    var elegido = { profesional: null, fecha: null, hora: null, tipo: "online" };
    var modoReal = false;   // true si vienen de la base de datos
    var aviso = document.getElementById("aviso");

    if (reagendando) {
        var nota = crear("p", "nota-reagendar");
        nota.appendChild(document.createTextNode("Tu cita actual es el "
            + fechaLarga(citaOriginal.anio, citaOriginal.mes, citaOriginal.dia)
            + " a las " + citaOriginal.hora + " (" + String(citaOriginal.tipo).toLowerCase() + "). "
            + "Elige el nuevo día y la nueva hora: no se te volverá a cobrar."));
        var primerTitulo = document.querySelector(".contenido-panel .titulo-seccion");
        primerTitulo.parentNode.insertBefore(nota, primerTitulo);
        primerTitulo.textContent = "1. Profesional";
    }

    // 1. Profesionales
    var rejilla = document.getElementById("lista-profesionales");

    function elegirProfesional(tarjeta, p) {
        rejilla.querySelectorAll(".profesional").forEach(function (t) { t.classList.remove("seleccionado"); });
        tarjeta.classList.add("seleccionado");
        elegido.profesional = p;
        cargarHorasOcupadas();
    }

    function pintarProfesionales(lista) {
        rejilla.textContent = "";
        // Al reagendar solo sale el profesional de la cita, ya elegido
        if (reagendando) {
            var mismo = lista.filter(function (p) { return String(p.idProfesional) === String(citaOriginal.idProfesional); });
            lista = mismo.length > 0 ? mismo : [{
                idProfesional: citaOriginal.idProfesional,
                idUsuario: citaOriginal.idUsuario,
                conFoto: citaOriginal.conFoto,
                nombre: citaOriginal.nombre,
                detalle: citaOriginal.especialidad,
                precio: citaOriginal.precio
            }];
        }
        lista.forEach(function (p) {
            var tarjeta = tarjetaProfesional(p, true);
            tarjeta.addEventListener("click", function () { elegirProfesional(tarjeta, p); });
            rejilla.appendChild(tarjeta);
            if (reagendando) { elegirProfesional(tarjeta, p); }
        });
    }

    fetch("/api/profesionales?especialidad=" + encodeURIComponent(categoria.especialidadApi))
        .then(function (respuesta) {
            if (!respuesta.ok) { throw new Error("Error " + respuesta.status); }
            return respuesta.json();
        })
        .then(function (lista) {
            modoReal = true;
            if (lista.length === 0 && !reagendando) {
                rejilla.appendChild(crear("p", "texto-vacio",
                    "Todavía no hay profesionales verificados en esta especialidad."));
                return;
            }
            pintarProfesionales(lista.map(function (p) {
                return {
                    idProfesional: p.idProfesional,
                    idUsuario: p.idUsuario,
                    conFoto: p.conFoto,
                    nombre: p.nombre,
                    detalle: p.descripcion || p.titulacion || p.especialidad,
                    anyosExperiencia: p.anyosExperiencia,
                    notaMedia: p.notaMedia,
                    totalValoraciones: p.totalValoraciones,
                    precio: Number(p.precioHora)
                };
            }));
        })
        .catch(function () {
            // Sin servidor: se enseñan los profesionales de ejemplo
            pintarProfesionales(categoria.profesionales);
        });

    // 2. Días: próximas dos semanas, sin domingos
    var listaDias = document.getElementById("lista-dias");
    var hoy = new Date();
    for (var n = 1; n <= 14; n++) {
        (function (fecha) {
            var boton = crear("button", "dia");
            boton.type = "button";
            boton.appendChild(document.createTextNode(ABREV_DIA[fecha.getDay()]));
            boton.appendChild(document.createElement("br"));
            boton.appendChild(document.createTextNode(String(fecha.getDate())));
            boton.appendChild(document.createElement("br"));
            boton.appendChild(document.createTextNode(NOMBRES_MES[fecha.getMonth()].slice(0, 3)));
            if (fecha.getDay() === 0) { boton.disabled = true; }
            boton.addEventListener("click", function () {
                listaDias.querySelectorAll(".dia").forEach(function (d) { d.classList.remove("seleccionado"); });
                boton.classList.add("seleccionado");
                elegido.fecha = fecha;
                cargarHorasOcupadas();
            });
            listaDias.appendChild(boton);
        })(new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() + n));
    }

    document.getElementById("dias-izq").addEventListener("click", function () { listaDias.scrollLeft -= 120; });
    document.getElementById("dias-der").addEventListener("click", function () { listaDias.scrollLeft += 120; });

    // 3. Horas (se marcan las ocupadas)
    var listaHoras = document.getElementById("lista-horas");

    function pintarHoras(ocupadas) {
        listaHoras.textContent = "";
        HORAS_CONSULTA.forEach(function (hora) {
            var ocupada = ocupadas.indexOf(hora) !== -1;
            var boton = crear("button", "hora", ocupada ? hora + " ocupado" : hora);
            boton.type = "button";
            boton.disabled = ocupada;
            if (hora === elegido.hora && !ocupada) { boton.classList.add("seleccionado"); }
            boton.addEventListener("click", function () {
                listaHoras.querySelectorAll(".hora").forEach(function (x) { x.classList.remove("seleccionado"); });
                boton.classList.add("seleccionado");
                elegido.hora = hora;
            });
            listaHoras.appendChild(boton);
        });
        if (ocupadas.indexOf(elegido.hora) !== -1) { elegido.hora = null; }
    }

    function cargarHorasOcupadas() {
        if (!modoReal || !elegido.profesional || !elegido.fecha) {
            pintarHoras([]);
            return;
        }
        var fechaISO = fechaAFormatoISO(elegido.fecha.getFullYear(), elegido.fecha.getMonth(), elegido.fecha.getDate());
        fetch("/api/profesionales/" + elegido.profesional.idProfesional + "/horas-ocupadas?fecha=" + fechaISO)
            .then(function (respuesta) { return respuesta.ok ? respuesta.json() : []; })
            .then(function (ocupadas) {
                // La hora de la propia cita que se está cambiando no cuenta como ocupada
                if (reagendando && fechaISO === fechaAFormatoISO(citaOriginal.anio, citaOriginal.mes, citaOriginal.dia)) {
                    ocupadas = ocupadas.filter(function (h) { return h !== citaOriginal.hora; });
                }
                pintarHoras(ocupadas);
            })
            .catch(function () { pintarHoras([]); });
    }

    pintarHoras([]);

    // 4. Modalidad
    var listaModalidad = document.getElementById("lista-modalidad");
    if (listaModalidad) {
        listaModalidad.querySelectorAll(".hora").forEach(function (boton) {
            boton.addEventListener("click", function () {
                listaModalidad.querySelectorAll(".hora").forEach(function (x) { x.classList.remove("seleccionado"); });
                boton.classList.add("seleccionado");
                elegido.tipo = boton.getAttribute("data-tipo");
            });
        });
        // Al reagendar se parte de la modalidad que ya tenía la cita
        if (reagendando) {
            elegido.tipo = String(citaOriginal.tipo || "online").toLowerCase();
            listaModalidad.querySelectorAll(".hora").forEach(function (boton) {
                boton.classList.toggle("seleccionado", boton.getAttribute("data-tipo") === elegido.tipo);
            });
        }
    }

    var botonContinuar = document.getElementById("continuar");
    if (reagendando) {
        botonContinuar.textContent = "Confirmar nuevo horario";
    }

    // Continuar
    botonContinuar.addEventListener("click", function () {
        if (!elegido.profesional || !elegido.fecha || !elegido.hora) {
            aviso.textContent = reagendando ? "Selecciona el nuevo día y la nueva hora." : "Selecciona un profesional, un día y una hora.";
            return;
        }
        aviso.textContent = "";

        // Reagendar: se cambia la cita que ya existe, sin pasar otra vez por el pago
        if (reagendando) {
            var nuevaFecha = elegido.fecha;
            botonContinuar.disabled = true;
            apiFetch("/api/paciente/citas/" + encodeURIComponent(citaOriginal.idCita) + "/reagendar", {
                method: "PATCH",
                body: JSON.stringify({
                    fecha: fechaAFormatoISO(nuevaFecha.getFullYear(), nuevaFecha.getMonth(), nuevaFecha.getDate()),
                    hora: elegido.hora + ":00",
                    tipo: elegido.tipo
                })
            }).then(function (respuesta) {
                var cambiada = normalizarCitaBackend(respuesta);
                citaOriginal.anio = cambiada.anio;
                citaOriginal.mes = cambiada.mes;
                citaOriginal.dia = cambiada.dia;
                citaOriginal.hora = cambiada.hora;
                citaOriginal.tipo = cambiada.tipo;
                citaOriginal.estado = cambiada.estado;
                guardar(localStorage, "despreocupate_cita", citaOriginal);
                window.location.href = "detalles-cita.html";
            }).catch(function (error) {
                botonContinuar.disabled = false;
                aviso.textContent = error.message || "No se ha podido cambiar la cita.";
                cargarHorasOcupadas();
            });
            return;
        }
        var f = elegido.fecha;
        guardar(sessionStorage, "despreocupate_reserva", {
            modoReal: modoReal,
            idProfesional: elegido.profesional.idProfesional,
            nombre: elegido.profesional.nombre,
            detalle: elegido.profesional.detalle,
            nota: elegido.profesional.nota,
            anyosExperiencia: elegido.profesional.anyosExperiencia,
            precio: elegido.profesional.precio,
            servicio: categoria.servicio,
            especialidad: categoria.especialidad,
            tipo: elegido.tipo,
            anio: f.getFullYear(), mes: f.getMonth(), dia: f.getDate(),
            fechaISO: fechaAFormatoISO(f.getFullYear(), f.getMonth(), f.getDate()),
            hora: elegido.hora,
            horaSQL: elegido.hora + ":00",
            estado: "Pendiente"
        });
        window.location.href = "pago.html";
    });
}

//  Pago con Stripe
// Se paga en la página de Stripe, aquí solo se prepara el pago y se redirige
function paginaPago() {
    var reserva = leer(sessionStorage, "despreocupate_reserva");
    if (!reserva) {
        window.location.href = "buscador.html";
        return;
    }

    ponerTexto("pago-servicio", "Servicio: " + reserva.servicio);
    ponerTexto("pago-fecha", "Fecha: " + fechaLarga(reserva.anio, reserva.mes, reserva.dia));
    ponerTexto("pago-hora", "Hora: " + reserva.hora + " · " + conMayuscula(reserva.tipo || "online"));
    ponerTexto("pago-total", reserva.precio + " €");
    document.getElementById("pago-profesional").appendChild(tarjetaProfesional(reserva, false));

    var aviso = document.getElementById("aviso");
    var boton = document.getElementById("boton-pagar");

    // Si vuelve de Stripe sin pagar, se anula el intento para liberar la hora
    var cancelado = new URLSearchParams(window.location.search).get("cancelado");
    if (cancelado && typeof obtenerToken === "function" && obtenerToken()) {
        apiFetch("/api/pagos/" + encodeURIComponent(cancelado) + "/cancelar", { method: "POST" })
            .catch(function () { /* si falla, el pago caduca solo a los 30 minutos */ });
        aviso.textContent = "Has cancelado el pago, así que la cita no se ha reservado. Puedes volver a intentarlo.";
    }

    boton.addEventListener("click", function () {
        aviso.textContent = "";

        // Sin servidor: la reserva se guarda solo en el navegador
        if (!reserva.modoReal) {
            guardar(localStorage, "despreocupate_cita", reserva);
            borrar(sessionStorage, "despreocupate_reserva");
            window.location.href = "pago-exitoso.html";
            return;
        }

        if (!(typeof obtenerToken === "function" && obtenerToken())) {
            aviso.textContent = "Inicia sesión para poder reservar la cita.";
            return;
        }

        boton.disabled = true;
        boton.textContent = "Abriendo la página de pago…";

        apiFetch("/api/pagos/checkout", {
            method: "POST",
            body: JSON.stringify({
                idProfesional: reserva.idProfesional,
                fecha: reserva.fechaISO,
                hora: reserva.horaSQL,
                tipo: reserva.tipo
            })
        })
            .then(function (respuesta) {
                window.location.href = respuesta.url;
            })
            .catch(function (error) {
                boton.disabled = false;
                boton.textContent = "Pagar con tarjeta";
                aviso.textContent = error.message || "No se ha podido abrir la página de pago.";
            });
    });
}

//  Pago exitoso
function mostrarCitaPagada(cita) {
    ponerTexto("exito-texto", "Tu cita con " + cita.nombre + " para " + cita.servicio + " ha sido confirmada");
    var contenedor = document.getElementById("exito-profesional");
    contenedor.innerHTML = "";
    contenedor.appendChild(tarjetaProfesional(cita, false));
    ponerTexto("exito-fecha", fechaLarga(cita.anio, cita.mes, cita.dia) + ", " + cita.hora);
}

function paginaPagoExitoso() {
    var idSesion = new URLSearchParams(window.location.search).get("session_id");

    // Reserva guardada solo en el navegador
    if (!idSesion) {
        mostrarCitaPagada(obtenerCita());
        return;
    }

    var reserva = leer(sessionStorage, "despreocupate_reserva");
    var intentos = 0;
    ponerTexto("exito-titulo", "Comprobando el pago…");

    // Stripe puede tardar en confirmar, así que se pregunta varias veces
    function comprobar() {
        intentos++;
        apiFetch("/api/pagos/confirmar?session_id=" + encodeURIComponent(idSesion))
            .then(function (pago) {
                if (pago.estadoPago === "pagado") {
                    var partes = String(pago.fecha).split("-");
                    var cita = Object.assign({}, reserva || {}, {
                        idCita: pago.idCita,
                        nombre: (reserva && reserva.nombre) || pago.profesionalNombre,
                        servicio: (reserva && reserva.servicio) || pago.especialidad,
                        precio: (reserva && reserva.precio) || pago.importe,
                        anio: parseInt(partes[0], 10),
                        mes: parseInt(partes[1], 10) - 1,
                        dia: parseInt(partes[2], 10),
                        hora: String(pago.hora).slice(0, 5),
                        tipo: conMayuscula(pago.tipo || "online"),
                        estado: "Confirmada"
                    });
                    guardar(localStorage, "despreocupate_cita", cita);
                    borrar(sessionStorage, "despreocupate_reserva");
                    ponerTexto("exito-titulo", "¡Pago exitoso!");
                    mostrarCitaPagada(cita);
                } else if (pago.estadoPago === "reembolsado") {
                    ponerTexto("exito-titulo", "Hora no disponible");
                    ponerTexto("exito-texto", "Mientras pagabas, otro paciente reservó esa hora. Te hemos devuelto el dinero; elige otra hora, por favor.");
                } else if (pago.estadoPago === "pendiente" && intentos < 5) {
                    setTimeout(comprobar, 2000);
                } else {
                    ponerTexto("exito-titulo", "Pago no completado");
                    ponerTexto("exito-texto", "No hemos podido confirmar el pago. Si se ha cobrado, la cita aparecerá en tu agenda en unos minutos.");
                }
            })
            .catch(function (error) {
                ponerTexto("exito-titulo", "Pago no completado");
                ponerTexto("exito-texto", error.message || "No se ha podido comprobar el pago.");
            });
    }
    comprobar();
}

//  Agenda 
function paginaAgenda() {
    var citaInicial = obtenerCita();
    var citasCargadas = [citaInicial];
    var citaActiva = citaInicial;
    var anio = citaInicial.anio;
    var mes = citaInicial.mes;

    function abrirDetallesCita(citaObj) {
        guardar(localStorage, "despreocupate_cita", citaObj);
        window.location.href = "detalles-cita.html";
    }

    function pintarResumenCita(citaObj) {
        citaActiva = citaObj;
        ponerTexto("agenda-nombre", citaObj.nombre);
        ponerTexto("agenda-detalle", citaObj.detalle);
        ponerTexto("agenda-fecha", fechaLarga(citaObj.anio, citaObj.mes, citaObj.dia) + ", " + citaObj.hora);
        ponerTexto("agenda-estado", citaObj.estado);
        var fotoEl = document.getElementById("agenda-foto");
        if (fotoEl) {
            fotoEl.textContent = iniciales(citaObj.nombre);
            ponerFotoPersona(fotoEl, citaObj.nombre);
        }
    }

    function dibujarCalendario() {
        ponerTexto("mes-actual", conMayuscula(NOMBRES_MES[mes]) + " " + anio);
        var cuerpo = document.getElementById("cuerpo-calendario");
        cuerpo.textContent = "";

        var primero = new Date(anio, mes, 1).getDay();      // 0 = domingo
        var huecos = (primero + 6) % 7;                       // la semana empieza en lunes
        var totalDias = new Date(anio, mes + 1, 0).getDate();
        var dia = 1 - huecos;

        while (dia <= totalDias) {
            var fila = document.createElement("tr");
            for (var c = 0; c < 7; c++, dia++) {
                var celda = document.createElement("td");
                if (dia >= 1 && dia <= totalDias) {
                    var marca = crear("span", "marca-dia", String(dia));
                    var citaDelDia = citasCargadas.find(function (item) {
                        return item.anio === anio && item.mes === mes && item.dia === dia;
                    });
                    if (citaDelDia) {
                        marca.classList.add("con-cita");
                        marca.style.cursor = "pointer";
                        (function (citaSeleccionada) {
                            marca.addEventListener("click", function () {
                                pintarResumenCita(citaSeleccionada);
                                guardar(localStorage, "despreocupate_cita", citaSeleccionada);
                            });
                        })(citaDelDia);
                    }
                    celda.appendChild(marca);
                }
                fila.appendChild(celda);
            }
            cuerpo.appendChild(fila);
        }
    }

    document.getElementById("mes-anterior").addEventListener("click", function () {
        mes--;
        if (mes < 0) { mes = 11; anio--; }
        dibujarCalendario();
    });
    document.getElementById("mes-siguiente").addEventListener("click", function () {
        mes++;
        if (mes > 11) { mes = 0; anio++; }
        dibujarCalendario();
    });

    ["agenda-nombre", "agenda-detalle", "agenda-fecha", "agenda-estado", "agenda-foto"].forEach(function (id) {
        var el = document.getElementById(id);
        if (el) {
            el.style.cursor = "pointer";
            el.addEventListener("click", function () {
                abrirDetallesCita(citaActiva);
            });
        }
    });

    var enlaceDetalle = document.querySelector("a[href='detalles-cita.html'], a[href='./detalles-cita.html'], #ver-detalles");
    if (enlaceDetalle) {
        enlaceDetalle.addEventListener("click", function (evento) {
            evento.preventDefault();
            abrirDetallesCita(citaActiva);
        });
    }

    pintarResumenCita(citaActiva);
    dibujarCalendario();

    var tieneToken = typeof obtenerToken === "function" && obtenerToken();
    if (tieneToken && typeof apiFetch === "function") {
        apiFetch("/api/paciente/citas", { method: "GET" })
            .then(function (lista) {
                // Sin citas canceladas ni pagos sin completar
                var activas = Array.isArray(lista) ? lista.filter(function (item) {
                    return String(item.estado || "").toLowerCase() !== "cancelada";
                }) : [];
                if (activas.length > 0) {
                    citasCargadas = activas.map(normalizarCitaBackend);
                    // Abrir en la próxima cita o en la última
                    var hoy = new Date();
                    hoy.setHours(0, 0, 0, 0);
                    var primeraActiva = citasCargadas.find(function (item) {
                        return new Date(item.anio, item.mes, item.dia) >= hoy;
                    }) || citasCargadas[citasCargadas.length - 1];

                    anio = primeraActiva.anio;
                    mes = primeraActiva.mes;
                    pintarResumenCita(primeraActiva);
                    guardar(localStorage, "despreocupate_cita", primeraActiva);
                    dibujarCalendario();
                }
            })
            .catch(function () {
                // Si no hay citas o falla, se queda la cita local
            });
    }
}

//  Detalles de la cita 
function paginaDetalles() {
    var cita = obtenerCita();
    var hayToken = typeof obtenerToken === "function" && obtenerToken();

    ponerFotoPersona(document.getElementById("detalle-foto"), cita.nombre, cita);
    ponerTexto("detalle-nombre", cita.nombre);
    ponerTexto("detalle-especialidad-titulo", cita.especialidad);
    ponerTexto("detalle-fecha", conMayuscula(fechaLarga(cita.anio, cita.mes, cita.dia)));
    ponerTexto("detalle-hora", cita.hora);
    ponerTexto("detalle-especialidad", cita.especialidad);
    ponerTexto("detalle-tipo", cita.tipo);
    ponerTexto("detalle-estado", cita.estado);

    // Escribir al profesional
    if (cita.idProfesional) {
        document.getElementById("detalle-escribir").href = "chat.html?con=" + encodeURIComponent(cita.idProfesional);
    }

    var hoy = new Date();
    hoy.setHours(0, 0, 0, 0);
    var diaCita = new Date(cita.anio, cita.mes, cita.dia);
    var yaPasada = diaCita < hoy;
    var confirmada = String(cita.estado).toLowerCase() === "confirmada";

    // Una cita pasada no se puede cancelar ni reagendar
    if (yaPasada) {
        document.getElementById("cancelar").hidden = true;
        document.getElementById("reagendar").hidden = true;
    }

    // Reagendar: misma especialidad y mismo profesional, solo cambia el día y la hora
    var claveCategoria = categoriaDeEspecialidad(cita.especialidad);
    if (cita.idCita && claveCategoria) {
        document.getElementById("reagendar").href = "reserva.html?categoria=" + encodeURIComponent(claveCategoria)
            + "&reagendar=" + encodeURIComponent(cita.idCita);
    }

    // Videollamada (solo citas online confirmadas y futuras)
    var botonVideo = document.getElementById("boton-videollamada");
    if (String(cita.tipo).toLowerCase() === "online" && cita.idCita && !yaPasada) {
        botonVideo.hidden = false;
        if (confirmada) {
            ponerTexto("texto-videollamada", "Se abre en Jitsi Meet · " + fechaCorta(cita) + " a las " + cita.hora);
        } else {
            botonVideo.disabled = true;
            ponerTexto("texto-videollamada", "Disponible cuando la cita esté confirmada");
        }
        botonVideo.addEventListener("click", function () {
            // Abrir ya la ventana para que no la bloquee el navegador
            var ventana = window.open("", "_blank");
            apiFetch("/api/videollamada/cita/" + encodeURIComponent(cita.idCita))
                .then(function (sala) {
                    if (ventana) { ventana.location.href = sala.url; } else { window.location.href = sala.url; }
                })
                .catch(function (error) {
                    if (ventana) { ventana.close(); }
                    alert(error.message || "No se ha podido abrir la videollamada.");
                });
        });
    }

    // Valoración del profesional
    if (cita.idProfesional && hayToken && confirmada && yaPasadaOHoy(cita)) {
        prepararValoracion(cita);
    }

    // Cancelar
    var btnCancelar = document.getElementById("cancelar");
    btnCancelar.addEventListener("click", function () {
        if (!confirm("¿Seguro que quieres cancelar esta cita?")) {
            return;
        }

        var finalizarCancelacionLocal = function () {
            borrar(localStorage, "despreocupate_cita");
            window.location.href = "agenda.html";
        };

        if (cita && cita.idCita && typeof apiFetch === "function") {
            btnCancelar.disabled = true;
            apiFetch("/api/paciente/citas/" + cita.idCita + "/cancelar", {
                method: "PATCH"
            }).then(function () {
                finalizarCancelacionLocal();
            }).catch(function (err) {
                btnCancelar.disabled = false;
                alert(err.message || "No se pudo cancelar la cita en el servidor.");
            });
        } else {
            finalizarCancelacionLocal();
        }
    });
}

// "lunes 8 dic."
function fechaCorta(cita) {
    return new Date(cita.anio, cita.mes, cita.dia)
        .toLocaleDateString("es-ES", { weekday: "short", day: "numeric", month: "short" });
}

function yaPasadaOHoy(cita) {
    var manana = new Date();
    manana.setHours(0, 0, 0, 0);
    manana.setDate(manana.getDate() + 1);
    return new Date(cita.anio, cita.mes, cita.dia) < manana;
}

// Valoración: estrellas y comentario (se rellena si ya había valorado)
function prepararValoracion(cita) {
    var seccion = document.getElementById("seccion-valorar");
    var contenedor = document.getElementById("estrellas-valorar");
    var comentario = document.getElementById("comentario-valoracion");
    var boton = document.getElementById("enviar-valoracion");
    var aviso = document.getElementById("aviso-valoracion");
    var puntuacion = 0;

    function pintarEstrellas() {
        contenedor.querySelectorAll("button").forEach(function (b) {
            var valor = Number(b.dataset.valor);
            b.classList.toggle("marcada", valor <= puntuacion);
            b.setAttribute("aria-checked", valor === puntuacion ? "true" : "false");
        });
    }

    for (var i = 1; i <= 5; i++) {
        var estrella = crear("button", "estrella-valorar", "★");
        estrella.type = "button";
        estrella.dataset.valor = String(i);
        estrella.setAttribute("role", "radio");
        estrella.setAttribute("aria-label", i + (i === 1 ? " estrella" : " estrellas"));
        estrella.addEventListener("click", function () {
            puntuacion = Number(this.dataset.valor);
            pintarEstrellas();
        });
        contenedor.appendChild(estrella);
    }

    apiFetch("/api/valoraciones/mia?idProfesional=" + encodeURIComponent(cita.idProfesional))
        .then(function (datos) {
            if (!datos.puedeValorar) { return; }
            seccion.hidden = false;
            ponerTexto("titulo-valorar", "¿Qué tal fue la sesión con " + cita.nombre + "?");
            if (datos.valoracion) {
                puntuacion = datos.valoracion.puntuacion;
                comentario.value = datos.valoracion.comentario || "";
                boton.textContent = "Actualizar valoración";
                aviso.textContent = "Ya valoraste a este profesional. Puedes cambiar tu valoración.";
            }
            pintarEstrellas();
        })
        .catch(function () { /* si falla, simplemente no se enseña */ });

    boton.addEventListener("click", function () {
        if (puntuacion === 0) {
            aviso.textContent = "Elige de 1 a 5 estrellas.";
            return;
        }
        boton.disabled = true;
        apiFetch("/api/valoraciones", {
            method: "POST",
            body: JSON.stringify({ idProfesional: cita.idProfesional, puntuacion: puntuacion, comentario: comentario.value })
        })
            .then(function () {
                aviso.textContent = "¡Gracias! Tu valoración se ha guardado.";
                boton.textContent = "Actualizar valoración";
            })
            .catch(function (error) {
                aviso.textContent = error.message || "No se ha podido guardar la valoración.";
            })
            .then(function () { boton.disabled = false; });
    });
}

//  Historial 
function paginaHistorial() {
    var formHistorial = document.getElementById("form-historial") || document.getElementById("formHistorial");
    var inputAntecedentes = document.getElementById("antecedentes");
    var inputObjetivos = document.getElementById("objetivos");
    var inputObservaciones = document.getElementById("observacionesGenerales") || document.getElementById("observaciones");
    var avisoHistorial = document.getElementById("aviso") || document.getElementById("mensaje-historial");
    var fechaHistEl = document.getElementById("fecha-actualizacion") || document.getElementById("fechaActualizacion");

    function mostrarAvisoHistorial(texto) {
        if (avisoHistorial) {
            avisoHistorial.textContent = texto || "";
        }
    }

    if (typeof apiFetch === "function") {
        apiFetch("/api/paciente/historial", { method: "GET" })
            .then(function (hist) {
                if (!hist) { return; }
                if (inputAntecedentes) { inputAntecedentes.value = hist.antecedentes || ""; }
                if (inputObjetivos) { inputObjetivos.value = hist.objetivos || ""; }
                if (inputObservaciones) { inputObservaciones.value = hist.observacionesGenerales || ""; }
                if (fechaHistEl && hist.fechaActualizacion) {
                    fechaHistEl.textContent = "Última actualización: " + hist.fechaActualizacion;
                }
            })
            .catch(function (err) {
                mostrarAvisoHistorial(err.message || "No se pudo cargar el historial.");
            });
    }

    if (formHistorial) {
        formHistorial.addEventListener("submit", function (evento) {
            evento.preventDefault();
            mostrarAvisoHistorial("");

            var payload = {
                antecedentes: inputAntecedentes ? inputAntecedentes.value.trim() : "",
                objetivos: inputObjetivos ? inputObjetivos.value.trim() : "",
                observacionesGenerales: inputObservaciones ? inputObservaciones.value.trim() : ""
            };

            if (typeof apiFetch !== "function") {
                mostrarAvisoHistorial("No está disponible la conexión con la API.");
                return;
            }

            apiFetch("/api/paciente/historial", {
                method: "PUT",
                body: JSON.stringify(payload)
            })
                .then(function (actualizado) {
                    if (fechaHistEl && actualizado && actualizado.fechaActualizacion) {
                        fechaHistEl.textContent = "Última actualización: " + actualizado.fechaActualizacion;
                    }
                    mostrarAvisoHistorial("Historial guardado correctamente.");
                })
                .catch(function (err) {
                    mostrarAvisoHistorial(err.message || "Error al guardar el historial.");
                });
        });
    }
}

function descargarHistorial(evento) {
    evento.preventDefault();
    alert("La descarga del PDF estará disponible cuando esté conectado el backend.");
}

//  Arranque 
document.addEventListener("DOMContentLoaded", function () {
    var pagina = document.body.dataset.pagina;
    var paginas = {
        inicio: paginaInicio,
        reserva: paginaReserva,
        pago: paginaPago,
        "pago-exitoso": paginaPagoExitoso,
        agenda: paginaAgenda,
        detalles: paginaDetalles,
        historial: paginaHistorial
    };
    if (paginas[pagina]) { paginas[pagina](); }
});